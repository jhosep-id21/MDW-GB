package com.example.greenbyte.controllers;

import com.example.greenbyte.models.Categoria;
import com.example.greenbyte.repositorio.CategoriaRepository;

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
@RequestMapping("/gestor/categorias")
public class CategoriaController {
    private final CategoriaRepository categoriaRepository;

    public CategoriaController(CategoriaRepository categoriaRepository) {
        this.categoriaRepository = categoriaRepository;
    }

    @GetMapping
    public String mostrarCategorias(@RequestParam(required = false) Long editar, Model model) {
        model.addAttribute("categorias", categoriaRepository.findAll());
        Categoria categoria = editar == null ? null : buscarCategoria(editar);
        model.addAttribute("categoriaEditada", categoria);
        if (!model.containsAttribute("nombreCategoria")) {
            model.addAttribute("nombreCategoria", new NombreCategoria(categoria == null ? "" : categoria.getNombre()));
        }
        return "categorias";
    }

    public record NombreCategoria(
            @NotBlank(message = "Escribe el nombre de la categoría")
            @Size(max = 50, message = "El nombre puede tener hasta 50 caracteres")
            @Pattern(regexp = "^[a-zA-ZÀ-ÿ]+(?:\\s+[a-zA-ZÀ-ÿ]+)*$", message = "El nombre solo debe contener letras y espacios simples") String nombre) {}

    @PostMapping
    public String guardarCategoria(@RequestParam(required = false) Long id,
            @Valid @ModelAttribute NombreCategoria formulario, BindingResult errores, @RequestParam String token,
            HttpSession session, RedirectAttributes redireccion) {
        verificarTokenCategoria(token, session);
        Categoria categoria = id == null ? new Categoria() : buscarCategoria(id);
        if (!errores.hasErrors()) {
            String nombreLimpio = formulario.nombre().strip();
            boolean duplicada = id == null ? categoriaRepository.existsByNombreIgnoreCase(nombreLimpio)
                    : categoriaRepository.existsByNombreIgnoreCaseAndIdNot(nombreLimpio, id);
            if (duplicada) {
                errores.rejectValue("nombre", "categoria.duplicada", "Ya existe una categoría con ese nombre.");
            } else {
                categoria.setNombre(nombreLimpio);
                categoriaRepository.save(categoria);
                redireccion.addFlashAttribute("success", id == null
                        ? "Categoría creada correctamente."
                        : "Categoría actualizada correctamente.");
                return "redirect:/gestor/categorias";
            }
        }

        errores.getModel().forEach(redireccion::addFlashAttribute);
        if (id != null) {
            redireccion.addAttribute("editar", id);
        }
        return "redirect:/gestor/categorias";
    }

    @PostMapping("/{id}/eliminar")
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
}
