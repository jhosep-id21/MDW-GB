package com.example.greenbyte.controllers;

import com.example.greenbyte.config.AutenticacionSesion;
import com.example.greenbyte.models.User;
import com.example.greenbyte.repositorio.UserRepository;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

@Controller
public class CuentaController {
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final AutenticacionSesion autenticacionSesion;

    public CuentaController(UserRepository userRepository,
            PasswordEncoder passwordEncoder,
            AutenticacionSesion autenticacionSesion) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.autenticacionSesion = autenticacionSesion;
    }

    // ================= Registro con Spring Validator =================

    @GetMapping("/registro")
    public String mostrarRegistro(Model model) {
        if (!model.containsAttribute("usuario")) {
            model.addAttribute("usuario", new User());
        }
        return "registro";
    }

    @PostMapping("/registro")
    public String registrarUsuario(@Valid @ModelAttribute("usuario") User usuario,
            BindingResult result,
            RedirectAttributes redireccion) {
        // 1. Si hay errores de validación (@NotEmpty, @Email, etc.), volvemos al
        // formulario
        if (result.hasErrors()) {
            return "registro";
        }

        if (usuario.getClave().getBytes(StandardCharsets.UTF_8).length > 72) {
            result.rejectValue("clave", "usuario.clave.larga", "La contraseña supera el tamaño permitido.");
            return "registro";
        }

        // 2. Normalizamos el correo antes de comprobar su unicidad.
        usuario.setCorreo(usuario.getCorreo().trim().toLowerCase());
        if (userRepository.findByCorreo(usuario.getCorreo()).isPresent()) {
            result.rejectValue("correo", "usuario.duplicado", "El correo ya está registrado");
            return "registro";
        }

        // 3. Guardar en base de datos
        // El rol nunca debe venir del formulario público.
        usuario.setId(null);
        usuario.setAcceso('U');
        usuario.setClave(passwordEncoder.encode(usuario.getClave()));
        userRepository.save(usuario);
        redireccion.addFlashAttribute("success", "¡Cuenta creada correctamente! Ya puedes iniciar sesión.");
        return "redirect:/";
    }

    public record RegistroModal(
            @NotBlank(message = "Escribe tu nombre") @Size(max = 255) String nombre,
            @NotBlank(message = "Escribe tu correo") @Email(message = "Escribe un correo válido")
            @Size(max = 255) String correo,
            @NotBlank(message = "Escribe tu teléfono") @Size(max = 255) String telefono,
            @NotBlank(message = "Escribe tu contraseña")
            @Size(min = 8, max = 72, message = "La contraseña debe tener entre 8 y 72 caracteres") String clave,
            @NotBlank(message = "Repite tu contraseña") String repetirClave) {
        @AssertTrue(message = "Las contraseñas no coinciden.")
        public boolean isConfirmacionValida() {
            return clave == null || repetirClave == null || Objects.equals(clave, repetirClave);
        }
    }

    @PostMapping("/crear")
    @ResponseBody
    public ResponseEntity<Map<String, Object>> registrarUsuarioDesdeModal(
            @Valid @RequestBody RegistroModal formulario, BindingResult errores) {
        if (errores.hasErrors()) {
            return ResponseEntity.badRequest().body(Map.of(
                    "mensaje", errores.getAllErrors().getFirst().getDefaultMessage(),
                    "campos", mensajesPorCampo(errores)));
        }
        if (formulario.clave().getBytes(StandardCharsets.UTF_8).length > 72) {
            return ResponseEntity.badRequest().body(Map.of("mensaje", "La contraseña supera el tamaño permitido.",
                    "campos", Map.of("clave", "La contraseña supera el tamaño permitido.")));
        }

        String correo = formulario.correo().strip().toLowerCase(java.util.Locale.ROOT);
        if (userRepository.findByCorreo(correo).isPresent()) {
            return ResponseEntity.status(HttpStatus.CONFLICT).body(Map.of("mensaje", "Este correo ya está registrado.",
                    "campos", Map.of("correo", "Este correo ya está registrado.")));
        }
        User usuario = new User();
        usuario.setNombre(formulario.nombre().strip());
        usuario.setCorreo(correo);
        usuario.setTelefono(formulario.telefono().strip());
        usuario.setClave(passwordEncoder.encode(formulario.clave()));
        try {
            userRepository.save(usuario);
        } catch (DataIntegrityViolationException e) {
            return ResponseEntity.status(HttpStatus.CONFLICT).body(Map.of("mensaje", "No se pudo registrar ese correo.",
                    "campos", Map.of("correo", "No se pudo registrar ese correo.")));
        }
        return ResponseEntity.ok(Map.of("mensaje", "Cuenta creada. Ya puedes iniciar sesión."));
    }

    // ================= Login (sesión) =================

    private Map<String, String> mensajesPorCampo(BindingResult errores) {
        Map<String, String> mensajes = new LinkedHashMap<>();
        errores.getFieldErrors().forEach(error -> {
            String campo = "confirmacionValida".equals(error.getField()) ? "repetirClave" : error.getField();
            mensajes.merge(campo, error.getDefaultMessage(), (primero, otro) -> primero + " " + otro);
        });
        return mensajes;
    }

    public record Credenciales(
            @NotBlank(message = "Escribe tu correo") @Email(message = "Escribe un correo válido") String correo,
            @NotBlank(message = "Escribe tu contraseña") String clave) {}

    @PostMapping("/iniciar-sesion")
    public String iniciarSesion(HttpServletRequest request, HttpServletResponse response,
            @Valid @ModelAttribute Credenciales credenciales, BindingResult errores,
            HttpSession session,
            RedirectAttributes redireccion) {
        if (errores.hasErrors()) {
            redireccion.addFlashAttribute("erroresAcceso", mensajesPorCampo(errores));
            redireccion.addFlashAttribute("correoAcceso", credenciales.correo());
            return "redirect:/";
        }

        String correoLimpio = credenciales.correo().trim().toLowerCase();
        String clave = credenciales.clave();
        Optional<User> usuarioOpt = userRepository.findByCorreo(correoLimpio);

        if (usuarioOpt.isPresent()) {
            User u = usuarioOpt.get();
            boolean claveValida = u.getClave() != null
                    && (u.getClave().startsWith("$2a$")
                            ? passwordEncoder.matches(clave, u.getClave())
                            : u.getClave().equals(clave));

            if (claveValida) {
                request.changeSessionId();
                // Migra contraseñas antiguas en texto plano al primer inicio de sesión.
                if (!u.getClave().startsWith("$2a$")) {
                    u.setClave(passwordEncoder.encode(clave));
                    userRepository.save(u);
                }
                session.setAttribute("usuario", u.getCorreo());
                session.setAttribute("nombre", u.getNombre());
                char accesoCuenta = u.getAcceso() == null ? 'U' : u.getAcceso();
                session.setAttribute("accesoCuenta", accesoCuenta);
                List<String> roles = switch (accesoCuenta) {
                    case 'A' -> List.of("ADMIN", "GESTOR", "CLIENTE");
                    case 'G' -> List.of("GESTOR", "CLIENTE");
                    default -> List.of("CLIENTE");
                };
                session.setAttribute("rolesPermitidos", roles);
                session.setAttribute("tokenCambioRol", UUID.randomUUID().toString());
                session.setAttribute("logueado", true);
                redireccion.addFlashAttribute("success", "¡Bienvenido " + u.getNombre() + "!");
                if (roles.size() > 1) {
                    session.removeAttribute("rol");
                    autenticacionSesion.guardar(u.getCorreo(), null, request, response);
                    return "redirect:/elegir-rol";
                }
                session.setAttribute("rol", "CLIENTE");
                autenticacionSesion.guardar(u.getCorreo(), "CLIENTE", request, response);
                return "redirect:/";
            } else {
                redireccion.addFlashAttribute("erroresAcceso", Map.of("clave", "Contraseña incorrecta"));
                redireccion.addFlashAttribute("correoAcceso", correoLimpio);
                return "redirect:/";
            }
        } else {
            redireccion.addFlashAttribute("erroresAcceso", Map.of("correo", "El correo no está registrado"));
            redireccion.addFlashAttribute("correoAcceso", correoLimpio);
            return "redirect:/";
        }
    }

    @GetMapping("/elegir-rol")
    public String elegirRol(@RequestParam(defaultValue = "false") boolean compra, HttpSession session, Model model) {
        if (!(session.getAttribute("rolesPermitidos") instanceof List<?> roles) || roles.size() < 2) {
            return "redirect:/";
        }
        model.addAttribute("compra", compra);
        return "elegir-rol";
    }

    @PostMapping("/elegir-rol")
    public String cambiarRol(@RequestParam String rol, @RequestParam String token,
            @RequestParam(defaultValue = "false") boolean compra, HttpSession session,
            HttpServletRequest request, HttpServletResponse response) {
        if (!token.equals(session.getAttribute("tokenCambioRol"))
                || !(session.getAttribute("rolesPermitidos") instanceof List<?> roles)
                || roles.size() < 2 || !roles.contains(rol)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "El rol solicitado no está disponible");
        }
        if (compra && !"CLIENTE".equals(rol)) {
            return "redirect:/elegir-rol?compra=true";
        }
        session.setAttribute("rol", rol);
        autenticacionSesion.guardar((String) session.getAttribute("usuario"), rol, request, response);
        return "redirect:/";
    }
}
