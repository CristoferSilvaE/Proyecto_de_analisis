package com.canvia.ats_gestion_talento.controller;

import com.canvia.ats_gestion_talento.dto.VacanteDto;
import com.canvia.ats_gestion_talento.dto.VacanteEdicionDto;
import com.canvia.ats_gestion_talento.entity.CurriculumVitae;
import com.canvia.ats_gestion_talento.entity.EvaluacionPreseleccion;
import com.canvia.ats_gestion_talento.entity.Vacante;
import com.canvia.ats_gestion_talento.service.EntrevistaService;
import com.canvia.ats_gestion_talento.service.PostulacionService;
import com.canvia.ats_gestion_talento.service.PreseleccionService;
import com.canvia.ats_gestion_talento.service.UsuarioService;
import com.canvia.ats_gestion_talento.service.VacanteService;
import com.canvia.ats_gestion_talento.service.ReporteVacantesExcelService;
import jakarta.validation.Valid;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.Principal;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.io.InputStreamResource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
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
    private final ReporteVacantesExcelService reporteVacantesExcelService;
  private final VacanteService vacanteService;
  private final PostulacionService postulacionService;
  private final PreseleccionService preseleccionService;
  private final UsuarioService usuarioService;
  private final EntrevistaService entrevistaService;

  @GetMapping("/dashboard")
  public String verDashboard(Model model) {
    List<Vacante> vacantes = vacanteService.listarPublicadas();
    long total = postulacionService.contarTodas();
    model.addAttribute("vacantes", vacantes);
    model.addAttribute("totalVacantes", vacantes.size());
    model.addAttribute("totalPostulaciones", total);
    model.addAttribute("procesadosATS", preseleccionService.contarEvaluaciones());
    model.addAttribute("pendientesATS", postulacionService.contarPorEstado("RECIBIDA"));
    model.addAttribute("entrevistasActivas", entrevistaService.contarActivas());
    model.addAttribute("topMatches", preseleccionService.listarTopMatches(5));
    return "reclutador/dashboard";
  }

  @GetMapping("/escaner")
  public String verEscanerAtsGlobal(Principal principal, Model model) {
    String correoReclutador = principal.getName();
    model.addAttribute("postulaciones",
        postulacionService.listarPendientesAts(correoReclutador));
    model.addAttribute("idsEvaluados",
        preseleccionService.idsPostulacionesEvaluadas(correoReclutador));
    return "reclutador/escaner";
  }

  @GetMapping("/escaner/{idPostulacion}")
  public String verDetalleEvaluacion(
      @PathVariable Integer idPostulacion, Principal principal,
      Model model, RedirectAttributes redirect) {
    Optional<EvaluacionPreseleccion> evaluacion =
        preseleccionService.buscarPorPostulacionYReclutador(idPostulacion, principal.getName());
    if (evaluacion.isEmpty()) {
      redirect.addFlashAttribute("error", "La postulación todavía no tiene evaluación ATS.");
      return "redirect:/reclutador/escaner";
    }
    model.addAttribute("evaluacion", evaluacion.get());
    model.addAttribute(
        "detalles", preseleccionService.listarDetalles(evaluacion.get().getIdEvaluacion()));
    return "reclutador/detalle-evaluacion";
  }

  @PostMapping("/escaner/{idPostulacion}/decision-manual")
  public String resolverDecisionManual(
      @PathVariable Integer idPostulacion,
      @RequestParam("decision") String decision,
      Principal principal,
      RedirectAttributes redirect) {
    try {
      preseleccionService.resolverDecisionManual(idPostulacion, decision, principal.getName());
      redirect.addFlashAttribute("exito", "La decision manual se registro correctamente.");
    } catch (IllegalArgumentException | IllegalStateException e) {
      redirect.addFlashAttribute("error", e.getMessage());
    } catch (Exception e) {
      log.error("No se pudo registrar la decision manual para la postulacion {}", idPostulacion, e);
      redirect.addFlashAttribute("error", "No se pudo registrar la decision manual. Intentalo nuevamente.");
    }
    return "redirect:/reclutador/escaner/" + idPostulacion;
  }

  @PostMapping("/evaluar/{idPostulacion}")
  public String ejecutarATS(@PathVariable Integer idPostulacion, Principal principal) {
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

    @GetMapping("/vacantes/exportar")
    public ResponseEntity<byte[]> exportarVacantes() throws IOException {
        byte[] contenido = reporteVacantesExcelService.exportar();
        return ResponseEntity.ok()
            .contentType(MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"))
            .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=canvia-vacantes.xlsx")
            .header(HttpHeaders.CACHE_CONTROL, "no-store")
            .contentLength(contenido.length)
            .body(contenido);
    }

  private String csvCell(Object value) {

    String texto = value == null ? "" : value.toString();

    // Evitar ejecución de fórmulas en Excel.
    if (!texto.isEmpty() && "=+-@".indexOf(texto.charAt(0)) >= 0) {
      texto = "'" + texto;
    }

    return "\"" + texto.replace("\"", "\"\"") + "\"";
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

  @PostMapping("/vacantes/{id}/editar")
  public String editarVacante(
      @PathVariable Integer id,
      @Valid @ModelAttribute("edicionDto") VacanteEdicionDto dto,
      BindingResult result,
      Principal principal,
      RedirectAttributes redirect) {
    if (result.hasErrors()) {
      redirect.addFlashAttribute("error", "Revisa los campos obligatorios del formulario.");
      return "redirect:/reclutador/vacantes";
    }
    try {
      vacanteService.actualizar(id, dto, principal.getName());
      redirect.addFlashAttribute("exito", "Vacante actualizada.");
    } catch (IllegalArgumentException e) {
      redirect.addFlashAttribute("error", e.getMessage());
    }
    return "redirect:/reclutador/vacantes";
  }

  @PostMapping("/vacantes/{id}/estado")
  public String cambiarEstadoVacante(
      @PathVariable("id") Integer id,
      @RequestParam(name = "estado") String estado,
      Principal principal,
      RedirectAttributes redirect) {
    try {
      vacanteService.cambiarEstado(id, estado, principal.getName());
      redirect.addFlashAttribute("exito", "Estado de la vacante actualizado.");
    } catch (IllegalArgumentException e) {
      redirect.addFlashAttribute("error", e.getMessage());
    } catch (Exception e) {
      log.error("No se pudo cambiar el estado de la vacante id={}", id, e);
      redirect.addFlashAttribute(
          "error", "No se pudo actualizar el estado de la vacante. Inténtalo nuevamente.");
    }
    return "redirect:/reclutador/vacantes";
  }

  @GetMapping("/postulaciones/{idVacante}")
  public String verPostulacionesVacante(
      @PathVariable Integer idVacante,
      Principal principal,
      Model model,
      RedirectAttributes redirect) {
    try {
      Vacante vacante = vacanteService.buscarPropia(idVacante, principal.getName());
      model.addAttribute("vacante", vacante);
      model.addAttribute("postulaciones", postulacionService.listarPorVacante(idVacante));
      return "reclutador/postulaciones";
    } catch (IllegalArgumentException e) {
      redirect.addFlashAttribute("error", e.getMessage());
      return "redirect:/reclutador/vacantes";
    }
  }

  @GetMapping("/candidatos")
  public String verBaseCandidatos(Model model) {
    List<com.canvia.ats_gestion_talento.entity.Usuario> candidatos =
        usuarioService.listarPorRol("CANDIDATO");
    Map<Integer, CurriculumVitae> cvPorCandidato = new java.util.HashMap<>();
    for (var candidato : candidatos) {
      postulacionService.listarCvCandidato(candidato.getIdUsuario()).stream()
          .findFirst()
          .ifPresent(cv -> cvPorCandidato.put(candidato.getIdUsuario(), cv));
    }
    model.addAttribute("candidatos", candidatos);
    model.addAttribute("cvPorCandidato", cvPorCandidato);
    return "reclutador/candidatos";
  }

  @GetMapping("/cv/{id}")
  public ResponseEntity<byte[]> descargarCv(
      @PathVariable Integer id, Principal principal) throws IOException {
    CurriculumVitae cv = postulacionService.obtenerCvParaReclutador(id, principal.getName());
    byte[] contenido = cv.getContenidoPdf();
    if (contenido == null || contenido.length == 0) {
      Path archivo = Path.of(cv.getArchivoUrl()).toAbsolutePath().normalize();
      if (!Files.isRegularFile(archivo)) return ResponseEntity.notFound().build();
      contenido = Files.readAllBytes(archivo);
    }
    return ResponseEntity.ok()
        .contentType(MediaType.APPLICATION_PDF)
        .header(HttpHeaders.CONTENT_DISPOSITION,
            "inline; filename=\"" + cv.getNombreArchivo().replace("\"", "") + "\"")
        .contentLength(contenido.length).body(contenido);
  }
}
