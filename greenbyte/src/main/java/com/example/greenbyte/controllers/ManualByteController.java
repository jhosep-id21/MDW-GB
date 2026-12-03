package com.example.greenbyte.controllers;

import com.example.greenbyte.repositorio.FichaPlantaRepository;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

@Controller
public class ManualByteController {
    private final FichaPlantaRepository fichaPlantaRepository;

    public ManualByteController(FichaPlantaRepository fichaPlantaRepository) {
        this.fichaPlantaRepository = fichaPlantaRepository;
    }

    @GetMapping("/manual-byte")
    public String manualByte(Model model) {
        model.addAttribute("fichas", fichaPlantaRepository.findByActivaTrueOrderByNombreAsc());
        return "manual-byte";
    }

    @GetMapping("/{herramienta:fichas|calculadora-riego|tips-luz}")
    public String redirigirManual(@PathVariable String herramienta) {
        return "redirect:/manual-byte#" + herramienta;
    }
}
