package com.canvia.ats_gestion_talento.controller;

import com.canvia.ats_gestion_talento.dto.VacanteDto;
import com.canvia.ats_gestion_talento.entity.Vacante;
import com.canvia.ats_gestion_talento.service.PostulacionService;
import com.canvia.ats_gestion_talento.service.PreseleccionService;
import com.canvia.ats_gestion_talento.service.UsuarioService;
import com.canvia.ats_gestion_talento.service.VacanteService;
import jakarta.validation.Valid;
import java.security.Principal;
import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Slf4j
@Controller
@RequestMapping("/reclutador")
@RequiredArgsConstructor
public class PanelReclutadorController {

  private final VacanteService vacanteService;
  private final PostulacionService postulacionService;
  private final PreseleccionService preseleccionService;
  private final UsuarioService usuarioService;

  @GetMapping("/dashboard")
  public String verDashboard(Model model) {

    List<Vacante> vacantesActivas = vacanteService.listarPublicadas();

    long totalPostulaciones = postulacionService.contarTodas();

    model.addAttribute("vacantes", vacantesActivas);
    model.addAttribute("totalVacantes", vacantesActivas.size());
    model.addAttribute("totalPostulaciones", totalPostulaciones);
    model.addAttribute("procesadosATS", (int) (totalPostulaciones * 0.9));

    return "reclutador/dashboard";
  }

  @GetMapping("/escaner")
  public String verEscanerAtsGlobal(Model model) {

    model.addAttribute("postulaciones", postulacionService.listarPendientesAts());

    return "reclutador/escaner";
  }

  @PostMapping("/evaluar/{idPostulacion}")
  public String ejecutarATS(@PathVariable Integer idPostulacion, Principal principal) {

    if (principal == null) {
      return "redirect:/login";
    }

    try {
      preseleccionService.evaluarCandidatoAutomatizado(idPostulacion, principal.getName());
      return "redirect:/reclutador/escaner?exito=evaluacionCompletada";
    } catch (IllegalArgumentException e) {
      log.warn("Evaluación ATS rechazada: {}", e.getMessage());
      return "redirect:/reclutador/escaner?error=" + e.getMessage();
    } catch (Exception e) {
      log.error("Fallo ATS", e);
      return "redirect:/reclutador/escaner?error=falloATS";
    }
  }

  @GetMapping("/vacantes")
  public String gestionarVacantes(Model model) {

    model.addAttribute("vacantes", vacanteService.listarTodas());
    model.addAttribute("vacanteDto", new VacanteDto());

    return "reclutador/vacantes";
  }

  @PostMapping("/vacantes")
  public String crearVacante(
      @Valid @ModelAttribute("vacanteDto") VacanteDto dto,
      BindingResult result,
      Principal principal,
      Model model,
      RedirectAttributes redirect) {

    if (result.hasErrors()) {

      model.addAttribute("vacantes", vacanteService.listarTodas());

      return "reclutador/vacantes";
    }

    try {

      if (principal == null) {
        return "redirect:/login";
      }

      vacanteService.crearPublicada(dto, principal.getName());

      redirect.addFlashAttribute("exito", "La vacante se publicó correctamente.");

      return "redirect:/reclutador/vacantes";

    } catch (IllegalArgumentException e) {

      model.addAttribute("errorGeneral", e.getMessage());

    } catch (Exception e) {

      log.error("Error al registrar vacante", e);

      model.addAttribute("errorGeneral", "No se pudo registrar la vacante. Inténtalo nuevamente.");
    }

    model.addAttribute("vacantes", vacanteService.listarTodas());

    return "reclutador/vacantes";
  }

  @GetMapping("/candidatos")
  public String verBaseCandidatos(Model model) {

    model.addAttribute("candidatos", usuarioService.listarPorRol("CANDIDATO"));

    return "reclutador/candidatos";
  }
}
