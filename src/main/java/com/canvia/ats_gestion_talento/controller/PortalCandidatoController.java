package com.canvia.ats_gestion_talento.controller;

import com.canvia.ats_gestion_talento.dto.PostulacionRequestDto;
import com.canvia.ats_gestion_talento.entity.CurriculumVitae;
import com.canvia.ats_gestion_talento.service.EntrevistaService;
import com.canvia.ats_gestion_talento.service.UsuarioService;
import com.canvia.ats_gestion_talento.service.PostulacionService;
import com.canvia.ats_gestion_talento.service.VacanteService;
import jakarta.validation.Valid;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.Principal;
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
import org.springframework.web.multipart.MultipartFile;

@Slf4j
@Controller
@RequestMapping("/candidato")
@RequiredArgsConstructor
public class PortalCandidatoController {
    private final VacanteService vacanteService;
    private final PostulacionService postulacionService;
    private final EntrevistaService entrevistaService;
    private final UsuarioService usuarioService;

    @GetMapping("/vacantes")
    public String listarVacantesPublicas(@RequestParam(required = false) String q,
                                         @RequestParam(required = false) String area,
                                         @RequestParam(required = false) String modalidad,
                                         @RequestParam(required = false) String filtro,
                                         @RequestParam(required = false, defaultValue = "recientes") String orden,
                                         Principal principal, Model model) {
        if ("remoto".equalsIgnoreCase(filtro)) modalidad = "Remoto";
        java.util.List<com.canvia.ats_gestion_talento.entity.Vacante> vacantes =
            new java.util.ArrayList<>(vacanteService.buscarPublicadas(q, area, modalidad));
        if ("urgentes".equalsIgnoreCase(filtro)) {
            java.time.LocalDate limite = java.time.LocalDate.now().plusDays(7);
            vacantes.removeIf(v -> v.getFechaCierre() == null || v.getFechaCierre().isBefore(java.time.LocalDate.now())
                    || v.getFechaCierre().isAfter(limite));
        }
        if ("cierre".equalsIgnoreCase(orden)) {
            vacantes.sort(java.util.Comparator.comparing(
                com.canvia.ats_gestion_talento.entity.Vacante::getFechaCierre,
                java.util.Comparator.nullsLast(java.util.Comparator.naturalOrder())));
        } else {
            vacantes.sort(java.util.Comparator.comparing(
                com.canvia.ats_gestion_talento.entity.Vacante::getFechaPublicacion,
                java.util.Comparator.nullsLast(java.util.Comparator.reverseOrder())));
        }
        model.addAttribute("vacantes", vacantes);
        model.addAttribute("filtroRapido", filtro == null ? "todas" : filtro);
        model.addAttribute("orden", orden);
        model.addAttribute("postulacionDto", new PostulacionRequestDto());
        model.addAttribute("q", q);
        model.addAttribute("areaFiltro", area);
        model.addAttribute("modalidadFiltro", modalidad);
        model.addAttribute("vacantesPostuladas", postulacionService.idsVacantesPostuladas(principal.getName()));
        return "candidato/vacantes";
    }

    @GetMapping("/mis-postulaciones")
    public String verMisPostulaciones(Model model, Principal principal) {
        model.addAttribute("postulaciones", postulacionService.listarPorCandidato(principal.getName()));
        model.addAttribute("idsPostulacionesConEvaluacion",
            postulacionService.idsPostulacionesConEvaluacion(principal.getName()));
        model.addAttribute("entrevistas", usuarioService.buscarPorCorreo(principal.getName())
            .map(u -> entrevistaService.listarPorCandidato(u.getIdUsuario())).orElseGet(java.util.List::of));
        return "candidato/mis-postulaciones";
    }

    @GetMapping("/notificaciones")
    public String verNotificaciones() {
        return "redirect:/candidato/vacantes";
    }

    @PostMapping("/postular")
    public String procesarPostulacion(@Valid @ModelAttribute("postulacionDto") PostulacionRequestDto dto,
                                      BindingResult result, Principal principal) {
        if (result.hasErrors()) return "redirect:/candidato/vacantes?error=datosInvalidos";
        try {
            postulacionService.registrarPostulacion(dto, principal.getName());
            return "redirect:/candidato/mis-postulaciones?exito=postulacionRegistrada";
        } catch (IOException e) {
            log.error("Error al guardar CV", e);
            return "redirect:/candidato/vacantes?error=errorArchivo";
        } catch (IllegalArgumentException e) {
            String codigo = switch (e.getMessage()) {
                case "formatoInvalido" -> "formatoInvalido";
                case "postulacionDuplicada" -> "postulacionDuplicada";
                case "vacanteNoDisponible" -> "vacanteNoDisponible";
                default -> "datosInvalidos";
            };
            return "redirect:/candidato/vacantes?error=" + codigo;
        } catch (Exception e) {
            log.error("Error inesperado al registrar la postulación del candidato {}", principal.getName(), e);
            return "redirect:/candidato/vacantes?error=errorPostulacion";
        }
    }

    @PostMapping("/talent-pool")
    public String registrarTalentPool(@RequestParam("archivoCv") MultipartFile archivo,
                                      Principal principal, RedirectAttributes redirect) {
        try {
            postulacionService.registrarCvEnTalentPool(archivo, principal.getName());
            redirect.addFlashAttribute("exito", "Tu CV se agregó a la base de talento.");
        } catch (IOException | IllegalArgumentException e) {
            redirect.addFlashAttribute("error", "No se pudo registrar el CV. Verifica que sea PDF y no supere 5 MB.");
        }
        return "redirect:/candidato/vacantes";
    }

    @PostMapping("/postulaciones/{idPostulacion}/actualizar-cv")
    public String actualizarCvDePostulacion(
            @PathVariable Integer idPostulacion,
            @RequestParam("archivoCv") MultipartFile archivoCv,
            Principal principal, RedirectAttributes redirect) {
        try {
            postulacionService.actualizarCvPostulacion(idPostulacion, archivoCv, principal.getName());
            redirect.addFlashAttribute("exito", "Tu CV se actualizó correctamente.");
        } catch (IllegalArgumentException | IllegalStateException e) {
            redirect.addFlashAttribute("error", e.getMessage());
        } catch (IOException e) {
            log.error("Error al actualizar CV de la postulación {}", idPostulacion, e);
            redirect.addFlashAttribute("error", "No se pudo guardar el archivo. Inténtalo de nuevo.");
        } catch (Exception e) {
            log.error("Error inesperado al actualizar CV de la postulación {}", idPostulacion, e);
            redirect.addFlashAttribute("error", "No se pudo actualizar el CV. Inténtalo de nuevo.");
        }
        return "redirect:/candidato/mis-postulaciones";
    }

    @GetMapping("/cv/{id}")
    public ResponseEntity<byte[]> descargarCv(@PathVariable Integer id, Principal principal) throws IOException {
        CurriculumVitae cv = postulacionService.obtenerCvParaCandidato(id, principal.getName());
        byte[] contenido = cv.getContenidoPdf();
        if (contenido == null || contenido.length == 0) {
            // Compatibilidad con los archivos locales previos a esta migracion.
            Path archivo = Path.of(cv.getArchivoUrl()).toAbsolutePath().normalize();
            if (!Files.isRegularFile(archivo)) return ResponseEntity.notFound().build();
            contenido = Files.readAllBytes(archivo);
        }
        return ResponseEntity.ok().contentType(MediaType.APPLICATION_PDF)
            .header(HttpHeaders.CONTENT_DISPOSITION, "inline; filename=\"" + cv.getNombreArchivo().replace("\"", "") + "\"")
            .contentLength(contenido.length)
            .body(contenido);
    }
}
