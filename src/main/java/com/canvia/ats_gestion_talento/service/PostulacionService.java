package com.canvia.ats_gestion_talento.service;

import com.canvia.ats_gestion_talento.dao.CurriculumVitaeDAO;
import com.canvia.ats_gestion_talento.dao.EstadoPostulacionDAO;
import com.canvia.ats_gestion_talento.dao.EvaluacionPreseleccionDAO;
import com.canvia.ats_gestion_talento.dao.PostulacionDAO;
import com.canvia.ats_gestion_talento.dao.UsuarioDAO;
import com.canvia.ats_gestion_talento.dao.VacanteDAO;
import com.canvia.ats_gestion_talento.dto.PostulacionRequestDto;
import com.canvia.ats_gestion_talento.entity.CurriculumVitae;
import com.canvia.ats_gestion_talento.entity.EstadoPostulacion;
import com.canvia.ats_gestion_talento.entity.Postulacion;
import com.canvia.ats_gestion_talento.entity.Usuario;
import com.canvia.ats_gestion_talento.entity.Vacante;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardOpenOption;
import java.time.LocalDate;
import java.util.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class PostulacionService {
    private static final long MAX_CV_SIZE = 5L * 1024 * 1024;
    private static final byte[] PDF_SIGNATURE = "%PDF-".getBytes(StandardCharsets.US_ASCII);

    private final PostulacionDAO postulacionDAO;
    private final UsuarioDAO usuarioDAO;
    private final VacanteDAO vacanteDAO;
    private final EstadoPostulacionDAO estadoDAO;
    private final CurriculumVitaeDAO curriculumDAO;
    private final EvaluacionPreseleccionDAO evaluacionDAO;
    private final NotificacionService notificacionService;

    public List<Postulacion> listarPorCandidato(String correoCandidato) {
        Usuario candidato = buscarCandidato(correoCandidato);
        return postulacionDAO.findByCandidatoIdUsuario(candidato.getIdUsuario());
    }

    public List<Postulacion> listarPorVacante(Integer idVacante) {
        return postulacionDAO.findByVacanteIdVacante(idVacante);
    }

    public List<Postulacion> listarTodas() {
        return postulacionDAO.findAllConDetalle();
    }

    public List<Postulacion> listarPendientesAts(String correoReclutador) {
        return postulacionDAO.findByReclutadorCorreoAndEstadoNombreIn(
            correoReclutador,
            List.of("RECIBIDA", "PRESELECCIONADO", "DESCARTADO",
                "EN_ENTREVISTA", "SELECCIONADO", "NO_SELECCIONADO"));
    }

    public Set<Integer> idsVacantesPostuladas(String correoCandidato) {
        return listarPorCandidato(correoCandidato).stream()
            .map(p -> p.getVacante().getIdVacante()).collect(java.util.stream.Collectors.toSet());
    }

    public Set<Integer> idsPostulacionesConEvaluacion(String correoCandidato) {
        Usuario candidato = buscarCandidato(correoCandidato);
        return new HashSet<>(
            evaluacionDAO.findPostulacionIdsEvaluadasByCandidato(candidato.getIdUsuario()));
    }

    /**
     * Reemplaza el CV asociado a una postulación solo si sigue RECIBIDA
     * y no existe ninguna evaluación ATS (incluida la verificación manual).
     * Crea un registro nuevo para no modificar documentos compartidos.
     */
    @Transactional(rollbackFor = IOException.class)
    public void actualizarCvPostulacion(
            Integer idPostulacion, MultipartFile archivoCv, String correoCandidato) throws IOException {
        Usuario candidato = buscarCandidato(correoCandidato);
        Postulacion postulacion = postulacionDAO.findById(idPostulacion)
            .orElseThrow(() -> new IllegalArgumentException("La postulación no existe."));

        if (!postulacion.getCandidato().getIdUsuario().equals(candidato.getIdUsuario())) {
            throw new IllegalArgumentException("No tienes permiso para modificar esta postulación.");
        }
        if (!"RECIBIDA".equalsIgnoreCase(postulacion.getEstado().getNombre())
                || evaluacionDAO.findByPostulacionIdPostulacion(idPostulacion).isPresent()) {
            throw new IllegalStateException(
                "No puedes cambiar el CV porque la postulación ya fue evaluada o avanzó de etapa.");
        }

        CurriculumVitae cvActualizado = guardarArchivo(archivoCv, candidato);
        postulacion.setCurriculum(cvActualizado);
        postulacionDAO.save(postulacion);
        log.info("CV actualizado para la postulación {} por el candidato {}",
            idPostulacion, candidato.getIdUsuario());
    }

    public long contarTodas() {
        return postulacionDAO.count();
    }

    public long contarPorEstado(String estado) {
        return postulacionDAO.countByEstadoNombre(estado);
    }

    public long contarPorVacante(Integer idVacante) {
        return postulacionDAO.countByVacanteId(idVacante);
    }

    @Transactional(rollbackFor = IOException.class)
    public void registrarPostulacion(PostulacionRequestDto dto, String correoCandidato) throws IOException {
        Usuario candidato = buscarCandidato(correoCandidato);
        Vacante vacante = vacanteDAO.buscarPorId(dto.getIdVacante())
            .orElseThrow(() -> new IllegalArgumentException("vacanteNoDisponible"));
        if (!"PUBLICADA".equalsIgnoreCase(vacante.getEstado())
                || (vacante.getFechaCierre() != null && vacante.getFechaCierre().isBefore(LocalDate.now()))) {
            throw new IllegalArgumentException("vacanteNoDisponible");
        }
        if (postulacionDAO.findByCandidatoIdUsuarioAndVacanteIdVacante(candidato.getIdUsuario(), vacante.getIdVacante()).isPresent()) {
            throw new IllegalArgumentException("postulacionDuplicada");
        }
        CurriculumVitae cv = guardarArchivo(archivoDesde(dto), candidato);
        EstadoPostulacion estadoInicial = estadoDAO.findByNombre("RECIBIDA")
            .orElseThrow(() -> new IllegalStateException("Estado base no configurado"));
        Postulacion postulacion = new Postulacion();
        postulacion.setCandidato(candidato);
        postulacion.setVacante(vacante);
        postulacion.setCurriculum(cv);
        postulacion.setEstado(estadoInicial);
        postulacionDAO.save(postulacion);
        Usuario reclutador = vacante.getReclutador();
        if (reclutador != null) {
            String asunto = "Nueva postulación recibida - " + vacante.getTitulo();
            if (asunto.length() > 150) asunto = asunto.substring(0, 150);
            String mensaje = "El candidato " + candidato.getNombres() + " " + candidato.getApellidos()
                + " registró una postulación para la vacante \"" + vacante.getTitulo()
                + "\". Revisa el pipeline para consultar su CV y continuar con la evaluación.";
            notificacionService.registrarNotificacionSistema(reclutador, postulacion,
                "POSTULACION", asunto, mensaje);
        }
        log.info("Postulación registrada para candidato {} y vacante {}", candidato.getIdUsuario(), vacante.getIdVacante());
    }

    @Transactional(rollbackFor = IOException.class)
    public CurriculumVitae registrarCvEnTalentPool(MultipartFile archivo, String correoCandidato) throws IOException {
        return guardarArchivo(archivo, buscarCandidato(correoCandidato));
    }

    public CurriculumVitae obtenerCvParaCandidato(Integer idCv, String correoCandidato) {
        Usuario candidato = buscarCandidato(correoCandidato);
        CurriculumVitae cv = curriculumDAO.findById(idCv)
            .orElseThrow(() -> new IllegalArgumentException("CV no encontrado."));
        if (!cv.getCandidato().getIdUsuario().equals(candidato.getIdUsuario())) {
            throw new IllegalArgumentException("No tienes permiso para descargar este CV.");
        }
        return cv;
    }

    public CurriculumVitae obtenerCvParaReclutador(Integer idCv, String correoReclutador) {
        CurriculumVitae cv = curriculumDAO.findById(idCv)
            .orElseThrow(() -> new IllegalArgumentException("CV no encontrado."));
        if (!postulacionDAO.existsCvForReclutador(idCv, correoReclutador)) {
            throw new IllegalArgumentException("No tienes permiso para acceder a este CV.");
        }
        return cv;
    }

    public List<CurriculumVitae> listarCvCandidato(Integer idCandidato) {
        return curriculumDAO.findByCandidatoIdUsuario(idCandidato);
    }

    private MultipartFile archivoDesde(PostulacionRequestDto dto) {
        return dto.getArchivoCv();
    }

    private CurriculumVitae guardarArchivo(MultipartFile archivo, Usuario candidato) throws IOException {
        if (archivo == null || archivo.isEmpty() || archivo.getSize() > MAX_CV_SIZE) {
            throw new IllegalArgumentException("formatoInvalido");
        }
        String nombreOriginal = normalizarNombreArchivo(archivo.getOriginalFilename());
        if (!nombreOriginal.toLowerCase(Locale.ROOT).endsWith(".pdf")) {
            throw new IllegalArgumentException("formatoInvalido");
        }
        byte[] contenido = archivo.getBytes();
        if (contenido.length < PDF_SIGNATURE.length || !coincideFirmaPdf(contenido)) {
            throw new IllegalArgumentException("formatoInvalido");
        }

        Path carpeta = Paths.get("uploads", "cvs").toAbsolutePath().normalize();
        Files.createDirectories(carpeta);
        Path rutaArchivo = carpeta.resolve(UUID.randomUUID() + ".pdf").normalize();
        if (!rutaArchivo.startsWith(carpeta)) throw new IllegalArgumentException("Nombre de archivo no permitido");

        Files.write(rutaArchivo, contenido, StandardOpenOption.CREATE_NEW);
        try {
            CurriculumVitae cv = new CurriculumVitae();
            cv.setCandidato(candidato);
            cv.setNombreArchivo(nombreOriginal);
            cv.setArchivoUrl(rutaArchivo.toString());
            return curriculumDAO.save(cv);
        } catch (RuntimeException e) {
            Files.deleteIfExists(rutaArchivo);
            throw e;
        }
    }

    private Usuario buscarCandidato(String correo) {
        return usuarioDAO.findByCorreo(correo)
            .filter(u -> "CANDIDATO".equalsIgnoreCase(u.getRol()))
            .filter(u -> "ACTIVO".equalsIgnoreCase(u.getEstado()))
            .orElseThrow(() -> new IllegalArgumentException("candidatoNoValido"));
    }

    private String normalizarNombreArchivo(String nombre) {
        if (nombre == null || nombre.isBlank()) return "curriculum.pdf";
        String limpio = nombre.replace('\\', '/');
        limpio = limpio.substring(limpio.lastIndexOf('/') + 1).trim();
        if (limpio.isBlank()) return "curriculum.pdf";
        return limpio.length() > 200 ? limpio.substring(limpio.length() - 200) : limpio;
    }

    private boolean coincideFirma(byte[] contenido) {
        for (int i = 0; i < PDF_SIGNATURE.length; i++) if (contenido[i] != PDF_SIGNATURE[i]) return false;
        return true;
    }

    private boolean coincideFirmaPdf(byte[] contenido) {
        return coincideFirma(contenido);
    }
}
