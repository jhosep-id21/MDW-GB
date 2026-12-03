package com.example.greenbyte.controllers;

import com.example.greenbyte.models.Campania;
import com.example.greenbyte.repositorio.CampaniaRepository;
import com.example.greenbyte.repositorio.CategoriaRepository;
import com.example.greenbyte.repositorio.ProductoRepository;

import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Map;
import java.util.Objects;

@Controller
public class TiendaController {
    private final CategoriaRepository categoriaRepository;
    private final ProductoRepository productoRepository;
    private final CampaniaRepository campaniaRepository;

    public TiendaController(CategoriaRepository categoriaRepository, ProductoRepository productoRepository,
            CampaniaRepository campaniaRepository) {
        this.categoriaRepository = categoriaRepository;
        this.productoRepository = productoRepository;
        this.campaniaRepository = campaniaRepository;
    }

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

    @GetMapping("/contactanos")
    public String mostrarContactanos(Model model) {
        model.addAttribute("contacto", new Contacto(null, null, null, null, null, null, false));
        return "contactanos";
    }

    public record Contacto(
            @NotBlank(message = "Escribe tus nombres") @Size(max = 100) @Pattern(regexp = "^(?=.{1,100}$)(?!.*\\s{2})[a-zA-ZÀ-ÿ'\\s-]+$", message = "Los nombres solo pueden contener letras, espacios simples, guiones y apóstrofes") String nombres,
            @NotBlank(message = "Escribe tus apellidos") @Size(max = 100) @Pattern(regexp = "^(?=.{1,100}$)(?!.*\\s{2})[a-zA-ZÀ-ÿ'\\s-]+$", message = "Los apellidos solo pueden contener letras, espacios simples, guiones y apóstrofes") String apellidos,
            @NotBlank(message = "Escribe tu correo") @Email(message = "Escribe un correo válido")
            @Size(max = 255) String correo,
            @Size(max = 50) @Pattern(regexp = "^\\+?[0-9]+(?:\\s[0-9]+)*$", message = "El teléfono solo puede contener números, + y -, sin espacios dobles") String telefono,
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
}
