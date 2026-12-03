package com.example.greenbyte.controllers;

import com.example.greenbyte.models.User;
import com.example.greenbyte.repositorio.UserRepository;

import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/administrador")
public class UsuarioAdminController {
    private final UserRepository userRepository;

    public UsuarioAdminController(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    @GetMapping
    public String redirigirPanelAnterior(@RequestParam(required = false) Long editar,
                                          RedirectAttributes redireccion) {
        if (editar != null) {
            redireccion.addAttribute("editar", editar);
        }
        return "redirect:/administrador/usuarios";
    }

    @GetMapping("/usuarios")
    public String mostrarAdministrador(@RequestParam(required = false) Long editar, Model model) {
        model.addAttribute("usuarios", userRepository.findAll());
        if (editar != null) {
            User usuario = buscarUsuario(editar);
            model.addAttribute("usuarioEditado", usuario);
            if (!model.containsAttribute("edicionUsuario")) {
                String acceso = usuario.getAcceso() == null ? "U" : usuario.getAcceso().toString();
                model.addAttribute("edicionUsuario", new EdicionUsuario(usuario.getNombre(), usuario.getTelefono(), acceso));
            }
        }
        return "administrador";
    }

    public record EdicionUsuario(
            @NotBlank(message = "Escribe el nombre") @Size(max = 255) @Pattern(regexp = "^(?=.{1,255}$)(?!.*\\s{2})[a-zA-ZÀ-ÿ]+(?:\\s+[a-zA-ZÀ-ÿ]+)*$", message = "El nombre solo debe contener letras y espacios simples") String nombre,
            @NotBlank(message = "Escribe el teléfono") @Size(max = 255) @Pattern(regexp = "^\\+?[0-9]+(?:\\s[0-9]+)*$", message = "El teléfono solo puede contener números, + y -, sin espacios dobles") String telefono,
            @NotBlank(message = "Selecciona el rol")
            @Pattern(regexp = "[UGA]", message = "Selecciona un rol válido") String acceso) {}

    @PostMapping("/usuarios/{id}")
    public String actualizarUsuario(@PathVariable Long id, @Valid @ModelAttribute EdicionUsuario formulario,
            BindingResult errores, @RequestParam String token,
            HttpSession session, RedirectAttributes redireccion) {
        if (!token.equals(session.getAttribute("tokenCambioRol"))) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Formulario inválido");
        }
        User usuario = buscarUsuario(id);
        if (errores.hasErrors()) {
            errores.getModel().forEach(redireccion::addFlashAttribute);
            redireccion.addAttribute("editar", id);
            return "redirect:/administrador/usuarios";
        }
        String nombreLimpio = formulario.nombre().strip();
        String telefonoLimpio = formulario.telefono().strip();
        String acceso = formulario.acceso();
        boolean cuentaPropia = usuario.getCorreo().equals(session.getAttribute("usuario"));
        if (cuentaPropia && !"A".equals(acceso)) {
            errores.rejectValue("acceso", "usuario.rol.propio", "Tu cuenta debe conservar el rol de administrador.");
            errores.getModel().forEach(redireccion::addFlashAttribute);
            redireccion.addAttribute("editar", id);
            return "redirect:/administrador/usuarios";
        }

        try {
            int actualizados = userRepository.actualizarDatos(id, nombreLimpio, telefonoLimpio, acceso.charAt(0));
            if (actualizados == 0) {
                redireccion.addFlashAttribute("error", "El usuario ya no está disponible.");
                return "redirect:/administrador/usuarios";
            }
        } catch (DataIntegrityViolationException e) {
            redireccion.addFlashAttribute("error", "La base de datos rechazó los cambios del usuario.");
            redireccion.addAttribute("editar", id);
            return "redirect:/administrador/usuarios";
        }
        if (cuentaPropia) {
            session.setAttribute("nombre", nombreLimpio);
        }
        redireccion.addFlashAttribute("success", "Usuario actualizado correctamente.");
        return "redirect:/administrador/usuarios";
    }

    private User buscarUsuario(Long id) {
        return userRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Usuario no encontrado"));
    }
}
