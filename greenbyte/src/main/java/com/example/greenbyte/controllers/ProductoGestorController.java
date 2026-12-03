package com.example.greenbyte.controllers;

import com.example.greenbyte.models.Producto;
import com.example.greenbyte.repositorio.CategoriaRepository;
import com.example.greenbyte.repositorio.ProductoRepository;

import jakarta.validation.Valid;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.Optional;

@Controller
@RequestMapping("/gestor")
public class ProductoGestorController {
    private final ProductoRepository productoRepository;
    private final CategoriaRepository categoriaRepository;

    public ProductoGestorController(ProductoRepository productoRepository,
            CategoriaRepository categoriaRepository) {
        this.productoRepository = productoRepository;
        this.categoriaRepository = categoriaRepository;
    }

    @GetMapping
    public String mostrarGestor(Model model) {
        cargarCatalogoGestor(model);
        model.addAttribute("nuevoProducto", new Producto());
        model.addAttribute("productoAEditar", new Producto());
        model.addAttribute("editando", false);
        return "gestor";
    }

    @PostMapping("/productos/guardar")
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

    @PostMapping("/productos/eliminar/{id}")
    public String eliminarProducto(@PathVariable Long id, RedirectAttributes redireccion) {
        if (productoRepository.existsById(id)) {
            productoRepository.deleteById(id);
            redireccion.addFlashAttribute("success", "Producto eliminado correctamente");
        } else {
            redireccion.addFlashAttribute("error", "El producto no existe");
        }
        return "redirect:/gestor";
    }

    @GetMapping("/productos/editar/{id}")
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

    @PostMapping("/productos/editar/{id}")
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

    private void cargarCatalogoGestor(Model model) {
        model.addAttribute("productos", productoRepository.findAll());
        model.addAttribute("categorias", categoriaRepository.findAll());
    }
}
