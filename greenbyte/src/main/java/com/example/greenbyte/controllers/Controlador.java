package com.example.greenbyte.controllers;

import com.example.greenbyte.models.Campania;
import com.example.greenbyte.models.Categoria;
import com.example.greenbyte.models.Producto;
import com.example.greenbyte.models.User;
import com.example.greenbyte.repositorio.CampaniaRepository;
import com.example.greenbyte.repositorio.CategoriaRepository;
import com.example.greenbyte.repositorio.FichaPlantaRepository;
import com.example.greenbyte.repositorio.ProductoRepository;
import com.example.greenbyte.repositorio.UserRepository;
import jakarta.servlet.http.HttpSession;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.server.ResponseStatusException;
import jakarta.validation.Valid;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.servlet.HandlerMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Objects;
import java.util.UUID;

@Controller
public class Controlador {

    private final UserRepository userRepository;
    private final ProductoRepository productoRepository;
    private final CategoriaRepository categoriaRepository;
    private final PasswordEncoder passwordEncoder;
    private final CampaniaRepository campaniaRepository;
    private final FichaPlantaRepository fichaPlantaRepository;

    public Controlador(UserRepository userRepository,
            ProductoRepository productoRepository,
            CategoriaRepository categoriaRepository,
            PasswordEncoder passwordEncoder,
            CampaniaRepository campaniaRepository, FichaPlantaRepository fichaPlantaRepository) {
        this.userRepository = userRepository;
        this.productoRepository = productoRepository;
        this.categoriaRepository = categoriaRepository;
        this.passwordEncoder = passwordEncoder;
        this.campaniaRepository = campaniaRepository;
        this.fichaPlantaRepository = fichaPlantaRepository;
    }

    @ModelAttribute
    public void protegerRutasPorRol(HttpServletRequest request, HttpSession session) {
        String ruta = String.valueOf(request.getAttribute(HandlerMapping.BEST_MATCHING_PATTERN_ATTRIBUTE));
        Object rol = session.getAttribute("rol");

        if ((ruta.equals("/administrador") || ruta.startsWith("/administrador/")) && !"ADMIN".equals(rol)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Se requiere el rol de administrador");
        }
        if ((ruta.equals("/gestor") || ruta.startsWith("/gestor/"))
                && !"GESTOR".equals(rol)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Se requiere el rol de gestor");
        }
    }

    // ================= Vistas Principales =================

    @GetMapping("/")
    public String inicio(Model model) {
        model.addAttribute("categorias", categoriaRepository.findAll());
        model.addAttribute("fotosCategorias", Map.of(
                "Plantas de Interior", "/plantas/interior/planta-int-4.webp",
                "Plantas de Exterior", "/plantas/exterior/planta-ext-4.webp",
                "Macetas", "/img-carousel/maceta-2.jpg",
                "Accesorios", "/img-carousel/accesorios-2.png",
                "Principiantes", "/plantas/interior/planta-int-3.webp"));
        model.addAttribute("destacados", productoRepository.findFirst4ByStockGreaterThanOrderByIdAsc(0));
        LocalDate hoy = LocalDate.now(ZoneId.of("America/Lima"));
        for (Campania campania : campaniaRepository.findAllByOrderByInicioDescIdDesc()) {
            if (campania.isActiva()
                    && !campania.getInicio().isAfter(hoy)
                    && !campania.getFin().isBefore(hoy)) {
                model.addAttribute("campaniaVigente", campania);
                break;
            }
        }
        return "index";
    }

    @GetMapping("/sobre-nosotros")
    public String sobreNosotros() {
        return "sobre-nosotros";
    }

    @GetMapping("/productos")
    public String productos(Model model, HttpServletResponse response) {
        response.setHeader("Cache-Control", "no-store");
        model.addAttribute("productos", productoRepository.findAll());
        model.addAttribute("categorias", categoriaRepository.findAll());
        return "productos";
    }

    @GetMapping("/{categoria:interior|exterior|macetas|accesorios|principiantes}")
    public String redirigirCategoria(@PathVariable String categoria) {
        return "redirect:/productos?categoria=" + categoria;
    }

    @GetMapping("/administrador")
    public String redirigirPanelAnterior(@RequestParam(required = false) Long editar,
                                          RedirectAttributes redireccion) {
        if (editar != null) {
            redireccion.addAttribute("editar", editar);
        }
        return "redirect:/administrador/usuarios";
    }

    @GetMapping("/administrador/usuarios")
    public String mostrarAdministrador(@RequestParam(required = false) Long editar, Model model) {
        model.addAttribute("usuarios", userRepository.findAll());
        if (editar != null) {
            model.addAttribute("usuarioEditado", buscarUsuario(editar));
        }
        return "administrador";
    }

    public record EdicionUsuario(
            @NotBlank(message = "Escribe el nombre") @Size(max = 255) String nombre,
            @NotBlank(message = "Escribe el teléfono") @Size(max = 255) String telefono,
            @NotBlank(message = "Selecciona el rol")
            @Pattern(regexp = "[UGA]", message = "Selecciona un rol válido") String acceso) {}

    @PostMapping("/administrador/usuarios/{id}")
    public String actualizarUsuario(@PathVariable Long id, @Valid @ModelAttribute EdicionUsuario formulario,
            BindingResult errores, @RequestParam String token,
            HttpSession session, RedirectAttributes redireccion) {
        if (!token.equals(session.getAttribute("tokenCambioRol"))) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Formulario inválido");
        }
        User usuario = buscarUsuario(id);
        if (errores.hasErrors()) {
            redireccion.addFlashAttribute("error", errores.getAllErrors().getFirst().getDefaultMessage());
            redireccion.addAttribute("editar", id);
            return "redirect:/administrador/usuarios";
        }
        String nombreLimpio = formulario.nombre().strip();
        String telefonoLimpio = formulario.telefono().strip();
        String acceso = formulario.acceso();
        boolean cuentaPropia = usuario.getCorreo().equals(session.getAttribute("usuario"));
        if (cuentaPropia && !"A".equals(acceso)) {
            redireccion.addFlashAttribute("error", "Tu cuenta debe conservar el rol de administrador.");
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

    @GetMapping("/gestor")
    public String mostrarGestor(Model model) {
        cargarCatalogoGestor(model);
        model.addAttribute("nuevoProducto", new Producto());
        model.addAttribute("productoAEditar", new Producto());
        model.addAttribute("editando", false);
        return "gestor";
    }

    @GetMapping("/contactanos")
    public String mostrarContactanos(Model model) {
        model.addAttribute("contacto", new Contacto(null, null, null, null, null, null, false));
        return "contactanos";
    }

    public record Contacto(
            @NotBlank(message = "Escribe tus nombres") @Size(max = 100) String nombres,
            @NotBlank(message = "Escribe tus apellidos") @Size(max = 100) String apellidos,
            @NotBlank(message = "Escribe tu correo") @Email(message = "Escribe un correo válido")
            @Size(max = 255) String correo,
            @Size(max = 50) String telefono,
            @NotBlank(message = "Selecciona un asunto") @Size(max = 100) String asunto,
            @NotBlank(message = "Escribe tu mensaje") @Size(max = 1500) String mensaje,
            boolean acepto) {}

    @PostMapping("/contactanos")
    public String prepararContacto(@Valid @ModelAttribute("contacto") Contacto contacto,
                                   BindingResult errores, Model model) {
        if (errores.hasErrors()) {
            return "contactanos";
        }
        String cuerpo = contacto.mensaje().strip() + "\n\nNombre: " + contacto.nombres().strip()
                + " " + contacto.apellidos().strip() + "\nCorreo: " + contacto.correo().strip()
                + "\nTeléfono: " + Objects.toString(contacto.telefono(), "").strip()
                + "\nAcepto que me contacten por correo: " + (contacto.acepto() ? "Sí" : "No");
        String asunto = URLEncoder.encode(contacto.asunto(), StandardCharsets.UTF_8).replace("+", "%20");
        String cuerpoCodificado = URLEncoder.encode(cuerpo, StandardCharsets.UTF_8).replace("+", "%20");
        model.addAttribute("borradorCorreo", "mailto:ventas@greenbyte.pe?subject=" + asunto + "&body=" + cuerpoCodificado);
        return "contactanos";
    }

    @GetMapping("/manual-byte")
    public String manualByte(HttpSession session, Model model,
            RedirectAttributes redireccion) {
        if (!Boolean.TRUE.equals(session.getAttribute("logueado"))) {
            redireccion.addFlashAttribute("error", "Inicia sesión para acceder a Manual Byte.");
            return "redirect:/";
        }
        if (!"CLIENTE".equals(session.getAttribute("rol"))) {
            return "redirect:/elegir-rol";
        }
        model.addAttribute("fichas", fichaPlantaRepository.findByActivaTrueOrderByNombreAsc());
        return "manual-byte";
    }

    @GetMapping("/{herramienta:fichas|calculadora-riego|tips-luz}")
    public String redirigirManual(@PathVariable String herramienta) {
        return "redirect:/manual-byte#" + herramienta;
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
    public ResponseEntity<Map<String, String>> registrarUsuarioDesdeModal(
            @Valid @RequestBody RegistroModal formulario, BindingResult errores) {
        if (errores.hasErrors()) {
            return ResponseEntity.badRequest().body(Map.of("mensaje", errores.getAllErrors().getFirst().getDefaultMessage()));
        }
        if (formulario.clave().getBytes(StandardCharsets.UTF_8).length > 72) {
            return ResponseEntity.badRequest().body(Map.of("mensaje", "La contraseña supera el tamaño permitido."));
        }

        String correo = formulario.correo().strip().toLowerCase(java.util.Locale.ROOT);
        if (userRepository.findByCorreo(correo).isPresent()) {
            return ResponseEntity.status(HttpStatus.CONFLICT).body(Map.of("mensaje", "Este correo ya está registrado."));
        }
        User usuario = new User();
        usuario.setNombre(formulario.nombre().strip());
        usuario.setCorreo(correo);
        usuario.setTelefono(formulario.telefono().strip());
        usuario.setClave(passwordEncoder.encode(formulario.clave()));
        try {
            userRepository.save(usuario);
        } catch (DataIntegrityViolationException e) {
            return ResponseEntity.status(HttpStatus.CONFLICT).body(Map.of("mensaje", "No se pudo registrar ese correo."));
        }
        return ResponseEntity.ok(Map.of("mensaje", "Cuenta creada. Ya puedes iniciar sesión."));
    }

    // ================= Login (sesión) =================

    public record Credenciales(@NotBlank String correo, @NotBlank String clave) {}

    @PostMapping("/iniciar-sesion")
    public String iniciarSesion(HttpServletRequest request,
            @Valid @ModelAttribute Credenciales credenciales, BindingResult errores,
            HttpSession session,
            RedirectAttributes redireccion) {
        if (errores.hasErrors()) {
            redireccion.addFlashAttribute("error", "Ingresa correo y contraseña");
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
                    return "redirect:/elegir-rol";
                }
                session.setAttribute("rol", "CLIENTE");
                return "redirect:/";
            } else {
                redireccion.addFlashAttribute("error", "Contraseña incorrecta");
                return "redirect:/";
            }
        } else {
            redireccion.addFlashAttribute("error", "El correo no está registrado");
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
            @RequestParam(defaultValue = "false") boolean compra, HttpSession session) {
        if (!token.equals(session.getAttribute("tokenCambioRol"))
                || !(session.getAttribute("rolesPermitidos") instanceof List<?> roles)
                || roles.size() < 2 || !roles.contains(rol)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "El rol solicitado no está disponible");
        }
        if (compra && !"CLIENTE".equals(rol)) {
            return "redirect:/elegir-rol?compra=true";
        }
        session.setAttribute("rol", rol);
        return "redirect:/";
    }

    @GetMapping("/cerrar-sesion")
    public String cerrarSesion(HttpSession session) {
        session.invalidate();
        return "redirect:/";
    }

    // ================= Gestión de catálogo =================

    private void cargarCatalogoGestor(Model model) {
        model.addAttribute("productos", productoRepository.findAll());
        model.addAttribute("categorias", categoriaRepository.findAll());
    }

    @GetMapping("/gestor/categorias")
    public String mostrarCategorias(@RequestParam(required = false) Long editar, Model model) {
        model.addAttribute("categorias", categoriaRepository.findAll());
        if (editar != null) {
            model.addAttribute("categoriaEditada", buscarCategoria(editar));
        }
        return "categorias";
    }

    public record NombreCategoria(
            @NotBlank(message = "Escribe el nombre de la categoría")
            @Size(max = 50, message = "El nombre puede tener hasta 50 caracteres") String nombre) {}

    @PostMapping("/gestor/categorias")
    public String guardarCategoria(@RequestParam(required = false) Long id,
            @Valid @ModelAttribute NombreCategoria formulario, BindingResult errores, @RequestParam String token,
            HttpSession session, RedirectAttributes redireccion) {
        verificarTokenCategoria(token, session);
        Categoria categoria = id == null ? new Categoria() : buscarCategoria(id);
        if (errores.hasErrors()) {
            redireccion.addFlashAttribute("error", errores.getAllErrors().getFirst().getDefaultMessage());
        } else {
            String nombreLimpio = formulario.nombre().strip();
            boolean duplicada = id == null ? categoriaRepository.existsByNombreIgnoreCase(nombreLimpio)
                    : categoriaRepository.existsByNombreIgnoreCaseAndIdNot(nombreLimpio, id);
            if (duplicada) {
                redireccion.addFlashAttribute("error", "Ya existe una categoría con ese nombre.");
            } else {
                categoria.setNombre(nombreLimpio);
                categoriaRepository.save(categoria);
                redireccion.addFlashAttribute("success", id == null
                        ? "Categoría creada correctamente."
                        : "Categoría actualizada correctamente.");
                return "redirect:/gestor/categorias";
            }
        }

        if (id != null) {
            redireccion.addAttribute("editar", id);
        }
        return "redirect:/gestor/categorias";
    }

    @PostMapping("/gestor/categorias/{id}/eliminar")
    public String eliminarCategoria(@PathVariable Long id, @RequestParam String token,
            HttpSession session, RedirectAttributes redireccion) {
        verificarTokenCategoria(token, session);
        Categoria categoria = buscarCategoria(id);
        try {
            categoriaRepository.delete(categoria);
            redireccion.addFlashAttribute("success", "Categoría eliminada correctamente.");
        } catch (DataIntegrityViolationException e) {
            redireccion.addFlashAttribute("error",
                    "La categoría está en uso. Cambia la categoría de sus productos o campañas antes de eliminarla.");
        }
        return "redirect:/gestor/categorias";
    }

    private Categoria buscarCategoria(Long id) {
        return categoriaRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Categoría no encontrada"));
    }

    private void verificarTokenCategoria(String token, HttpSession session) {
        if (!token.equals(session.getAttribute("tokenCambioRol"))) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Formulario inválido");
        }
    }

    @PostMapping("/gestor/productos/guardar")
    public String guardarProducto(@Valid @ModelAttribute("nuevoProducto") Producto producto,
            BindingResult result,
            @RequestParam(value = "categoriaId", required = false) Long categoriaId,
            RedirectAttributes redireccion,
            Model model) {
        validarFormularioProducto(producto, categoriaId, result);

        if (result.hasErrors()) {
            model.addAttribute("error", "No se pudo agregar el producto. Revisa los campos señalados.");
            cargarCatalogoGestor(model);
            model.addAttribute("productoAEditar", new Producto());
            model.addAttribute("editando", false);
            model.addAttribute("abrirModalCrear", true);

            return "gestor";
        }

        try {
            productoRepository.save(producto);
            redireccion.addFlashAttribute("success", "Producto agregado correctamente");
            return "redirect:/gestor";
        } catch (Exception e) {
            e.printStackTrace();
            model.addAttribute("error", "Error al guardar en la base de datos: " + e.getMessage());
            cargarCatalogoGestor(model);
            model.addAttribute("productoAEditar", new Producto());
            model.addAttribute("editando", false);
            model.addAttribute("abrirModalCrear", true);
            return "gestor";
        }
    }

    @PostMapping("/gestor/productos/eliminar/{id}")
    public String eliminarProducto(@PathVariable Long id, RedirectAttributes redireccion) {
        if (productoRepository.existsById(id)) {
            productoRepository.deleteById(id);
            redireccion.addFlashAttribute("success", "Producto eliminado correctamente");
        } else {
            redireccion.addFlashAttribute("error", "El producto no existe");
        }
        return "redirect:/gestor";
    }

    @GetMapping("/gestor/productos/editar/{id}")
    public String editarProducto(@PathVariable Long id, Model model, RedirectAttributes redireccion) {
        Optional<Producto> opt = productoRepository.findById(id);
        if (opt.isEmpty()) {
            redireccion.addFlashAttribute("error", "Producto no encontrado");
            return "redirect:/gestor";
        }
        cargarCatalogoGestor(model);
        model.addAttribute("nuevoProducto", new Producto());
        model.addAttribute("productoAEditar", opt.get());
        model.addAttribute("editando", true);
        model.addAttribute("productoId", id);
        return "gestor";
    }

    @PostMapping("/gestor/productos/editar/{id}")
    public String actualizarProducto(@PathVariable Long id,
            @Valid @ModelAttribute("productoAEditar") Producto producto,
            BindingResult result,
            @RequestParam(value = "categoriaId", required = false) Long categoriaId,
            RedirectAttributes redireccion,
            Model model) {

        validarFormularioProducto(producto, categoriaId, result);

        if (result.hasErrors()) {
            model.addAttribute("error", "No se pudo actualizar el producto. Revisa los campos señalados.");
            cargarCatalogoGestor(model);
            model.addAttribute("nuevoProducto", new Producto());
            model.addAttribute("editando", true);
            model.addAttribute("productoId", id);
            return "gestor";
        }

        Optional<Producto> opt = productoRepository.findById(id);
        if (opt.isEmpty()) {
            redireccion.addFlashAttribute("error", "Producto no encontrado");
            return "redirect:/gestor";
        }

        Producto existente = opt.get();
        existente.setNombre(producto.getNombre());
        existente.setDescripcion(producto.getDescripcion());
        existente.setPrecio(producto.getPrecio());
        existente.setStock(producto.getStock());
        existente.setImagen(producto.getImagen());
        existente.setCategoria(producto.getCategoria());

        try {
            productoRepository.save(existente);
            redireccion.addFlashAttribute("success", "Producto actualizado correctamente");
            return "redirect:/gestor";
        } catch (Exception e) {
            e.printStackTrace();
            model.addAttribute("error", "Error al actualizar en la base de datos: " + e.getMessage());
            cargarCatalogoGestor(model);
            model.addAttribute("nuevoProducto", new Producto());
            model.addAttribute("editando", true);
            model.addAttribute("productoId", id);
            return "gestor";
        }
    }

    private void validarFormularioProducto(Producto producto, Long categoriaId, BindingResult result) {
        if (categoriaId == null) {
            result.rejectValue("categoria", "error.categoria", "Debe seleccionar una categoría");
        } else {
            categoriaRepository.findById(categoriaId).ifPresentOrElse(
                    producto::setCategoria,
                    () -> result.rejectValue("categoria", "error.categoria", "La categoría seleccionada no es válida"));
        }

        if (producto.getImagen() != null && producto.getImagen().isBlank()) {
            producto.setImagen(null);
        }
    }

}
