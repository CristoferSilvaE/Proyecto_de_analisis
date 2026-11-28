package com.canvia.ats_gestion_talento.service;

import com.canvia.ats_gestion_talento.dao.CurriculumVitaeDAO;
import com.canvia.ats_gestion_talento.dao.EstadoPostulacionDAO;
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
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

@Slf4j
@Service
@RequiredArgsConstructor
public class PostulacionService {

    private static final long MAX_CV_SIZE = 5L * 1024 * 1024;
    private static final byte[] PDF_SIGNATURE = "%PDF-".getBytes(StandardCharsets.US_ASCII);

    private final PostulacionDAO postulacionDAO;
    private final UsuarioDAO usuarioDAO;
    private final VacanteDAO vacanteDAO;
    private final EstadoPostulacionDAO estadoDAO;
    private final CurriculumVitaeDAO curriculumDAO;

    @Transactional(readOnly = true)
    public List<Postulacion> listarPorCandidato(String correoCandidato) {
        Usuario candidato = buscarCandidato(correoCandidato);
        return postulacionDAO.findByCandidatoIdUsuario(candidato.getIdUsuario());
    }

    @Transactional(readOnly = true)
    public List<Postulacion> listarPendientesAts() {
        return postulacionDAO.findByEstadoNombreIn(List.of("RECIBIDA", "PRESELECCIONADO"));
    }

    @Transactional(readOnly = true)
    public long contarTodas() {
        return postulacionDAO.count();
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

        if (postulacionDAO.findByCandidatoIdUsuarioAndVacanteIdVacante(
                candidato.getIdUsuario(), vacante.getIdVacante()).isPresent()) {
            throw new IllegalArgumentException("postulacionDuplicada");
        }

        MultipartFile archivo = dto.getArchivoCv();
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

        EstadoPostulacion estadoInicial = estadoDAO.findByNombre("RECIBIDA")
                .orElseThrow(() -> new IllegalStateException("Estado base no configurado"));

        Path carpeta = Paths.get("uploads", "cvs").toAbsolutePath().normalize();
        Files.createDirectories(carpeta);
        Path rutaArchivo = carpeta.resolve(UUID.randomUUID() + ".pdf").normalize();
        if (!rutaArchivo.startsWith(carpeta)) {
            throw new IllegalArgumentException("Nombre de archivo no permitido");
        }

        Files.write(rutaArchivo, contenido, StandardOpenOption.CREATE_NEW);
        boolean registroCompletado = false;
        try {
            CurriculumVitae cv = new CurriculumVitae();
            cv.setCandidato(candidato);
            cv.setNombreArchivo(nombreOriginal);
            cv.setArchivoUrl(rutaArchivo.toString());
            cv = curriculumDAO.save(cv);

            Postulacion postulacion = new Postulacion();
            postulacion.setCandidato(candidato);
            postulacion.setVacante(vacante);
            postulacion.setCurriculum(cv);
            postulacion.setEstado(estadoInicial);
            postulacionDAO.save(postulacion);

            registroCompletado = true;
            log.info("Postulación registrada: candidato {}, vacante {}",
                    candidato.getIdUsuario(), vacante.getIdVacante());
        } finally {
            if (!registroCompletado) {
                try {
                    Files.deleteIfExists(rutaArchivo);
                } catch (IOException errorLimpieza) {
                    log.warn("No se pudo eliminar el CV temporal {}", rutaArchivo, errorLimpieza);
                }
            }
        }
    }

    private Usuario buscarCandidato(String correo) {
        return usuarioDAO.findByCorreo(correo)
                .filter(usuario -> "CANDIDATO".equalsIgnoreCase(usuario.getRol()))
                .filter(usuario -> "ACTIVO".equalsIgnoreCase(usuario.getEstado()))
                .orElseThrow(() -> new IllegalArgumentException("candidatoNoValido"));
    }

    private String normalizarNombreArchivo(String nombre) {
        if (nombre == null || nombre.isBlank()) {
            return "curriculum.pdf";
        }
        String limpio = nombre.replace('\\', '/');
        limpio = limpio.substring(limpio.lastIndexOf('/') + 1).trim();
        if (limpio.isBlank()) {
            return "curriculum.pdf";
        }
        return limpio.length() > 200 ? limpio.substring(limpio.length() - 200) : limpio;
    }

    private boolean coincideFirmaPdf(byte[] contenido) {
        for (int i = 0; i < PDF_SIGNATURE.length; i++) {
            if (contenido[i] != PDF_SIGNATURE[i]) {
                return false;
            }
        }
        return true;
    }
}
