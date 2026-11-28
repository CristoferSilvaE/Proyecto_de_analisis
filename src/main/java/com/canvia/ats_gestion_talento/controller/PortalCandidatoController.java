package com.canvia.ats_gestion_talento.controller;

import com.canvia.ats_gestion_talento.dto.PostulacionRequestDto;
import com.canvia.ats_gestion_talento.service.PostulacionService;
import com.canvia.ats_gestion_talento.service.VacanteService;
import jakarta.validation.Valid;
import java.io.IOException;
import java.security.Principal;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;

@Slf4j
@Controller
@RequestMapping("/candidato")
@RequiredArgsConstructor
public class PortalCandidatoController {

    private final VacanteService vacanteService;
    private final PostulacionService postulacionService;

    @GetMapping("/mis-postulaciones")
    public String verMisPostulaciones(Model model, Principal principal) {
        if (principal == null) {
            return "redirect:/login";
        }
        model.addAttribute("postulaciones", postulacionService.listarPorCandidato(principal.getName()));
        return "candidato/mis-postulaciones";
    }

    @GetMapping("/vacantes")
    public String listarVacantesPublicas(Model model) {
        model.addAttribute("vacantes", vacanteService.listarPublicadas());
        model.addAttribute("postulacionDto", new PostulacionRequestDto());
        return "candidato/vacantes";
    }

    @PostMapping("/postular")
    public String procesarPostulacion(
            @Valid @ModelAttribute("postulacionDto") PostulacionRequestDto dto,
            BindingResult result,
            Principal principal) {
        if (principal == null) {
            return "redirect:/login";
        }
        if (result.hasErrors()) {
            return "redirect:/candidato/vacantes?error=datosInvalidos";
        }
        try {
            postulacionService.registrarPostulacion(dto, principal.getName());
            return "redirect:/candidato/vacantes?exito=postulacionRegistrada";
        } catch (IOException e) {
            log.error("Error al guardar el CV del candidato autenticado", e);
            return "redirect:/candidato/vacantes?error=errorArchivo";
        } catch (IllegalArgumentException e) {
            log.warn("Postulación rechazada para {}: {}", principal.getName(), e.getMessage());
            String codigo = switch (e.getMessage()) {
                case "formatoInvalido" -> "formatoInvalido";
                case "postulacionDuplicada" -> "postulacionDuplicada";
                case "vacanteNoDisponible" -> "vacanteNoDisponible";
                default -> "datosInvalidos";
            };
            return "redirect:/candidato/vacantes?error=" + codigo;
        }
    }
}
