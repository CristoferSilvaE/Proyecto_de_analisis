package com.canvia.ats_gestion_talento.service;

import com.canvia.ats_gestion_talento.dao.EntrevistaDAO;
import com.canvia.ats_gestion_talento.dao.PostulacionDAO;
import com.canvia.ats_gestion_talento.dao.UsuarioDAO;
import com.canvia.ats_gestion_talento.dto.EntrevistaDto;
import com.canvia.ats_gestion_talento.entity.Entrevista;
import com.canvia.ats_gestion_talento.entity.Postulacion;
import com.canvia.ats_gestion_talento.entity.Usuario;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@RequiredArgsConstructor
public class EntrevistaService {
    private static final Set<String> MODALIDADES = Set.of("VIRTUAL", "PRESENCIAL");
    private static final Set<String> TIPOS = Set.of("GENERAL", "RRHH", "TECNICA", "FINAL");
    private static final Set<String> ESTADOS_PERMITIDOS = Set.of("PRESELECCIONADO", "EN_ENTREVISTA");
    private static final DateTimeFormatter FORMATO_FECHA = DateTimeFormatter.ofPattern("dd/MM/yyyy 'a las' HH:mm");

    private final EntrevistaDAO entrevistaDAO;
    private final PostulacionDAO postulacionDAO;
    private final UsuarioDAO usuarioDAO;
    private final HistorialService historialService;
    private final NotificacionService notificacionService;

    @Transactional(readOnly = true)
    public List<Entrevista> listarTodas() { return entrevistaDAO.findAllConDetalle(); }

    @Transactional(readOnly = true)
    public List<Entrevista> listarPorReclutador(String correo) { return entrevistaDAO.findAllConDetallePorReclutador(correo); }

    @Transactional(readOnly = true)
    public List<Entrevista> listarPorCandidato(Integer id) { return entrevistaDAO.findByCandidato(id); }

    @Transactional(readOnly = true)
    public long contarActivas() { return entrevistaDAO.countActivas(); }

    @Transactional(readOnly = true)
    public List<Postulacion> listarPostulacionesAptas() {
        return postulacionDAO.findByEstadoNombreIn(List.copyOf(ESTADOS_PERMITIDOS));
    }

    @Transactional
    public Entrevista programar(EntrevistaDto dto, String correoReclutador) {
        Postulacion postulacion = postulacionDAO.findById(dto.getIdPostulacion())
            .orElseThrow(() -> new IllegalArgumentException("postulacionNoEncontrada"));
        Usuario reclutador = buscarReclutador(correoReclutador);
        if (!reclutador.getIdUsuario().equals(postulacion.getVacante().getReclutador().getIdUsuario()))
            throw new IllegalArgumentException("vacanteNoPropia");
        String estadoActual = postulacion.getEstado().getNombre();
        if (!ESTADOS_PERMITIDOS.contains(estadoActual)) throw new IllegalArgumentException("estadoNoPermiteEntrevista");
        String modalidad = normalizar(dto.getModalidad());
        String tipo = dto.getTipo() == null || dto.getTipo().isBlank() ? "GENERAL" : normalizar(dto.getTipo());
        String enlace = dto.getEnlaceReunion() == null ? null : dto.getEnlaceReunion().trim();
        validarDatos(dto.getFechaHora(), modalidad, tipo, enlace);

        Entrevista entrevista = new Entrevista();
        entrevista.setPostulacion(postulacion);
        entrevista.setReclutador(reclutador);
        entrevista.setFechaHora(dto.getFechaHora());
        entrevista.setModalidad(modalidad);
        entrevista.setTipo(tipo);
        entrevista.setEnlaceReunion(enlace == null || enlace.isEmpty() ? null : enlace);
        entrevista.setObservaciones(dto.getObservaciones());
        entrevista.setEstado("PROGRAMADA");
        entrevista = entrevistaDAO.save(entrevista);
        if (!"EN_ENTREVISTA".equals(estadoActual))
            historialService.cambiarEstado(postulacion, "EN_ENTREVISTA", reclutador,
                "Entrevista " + tipo + " programada para el " + dto.getFechaHora().format(FORMATO_FECHA));
        notificarEntrevista(postulacion, entrevista, "Entrevista programada");
        return entrevista;
    }

    @Transactional
    public Entrevista reprogramar(Integer id, LocalDateTime fecha, String enlace, String correo) {
        Entrevista e = buscarEntrevistaActivaPropia(id, correo);
        String nuevoEnlace = enlace == null || enlace.isBlank() ? e.getEnlaceReunion() : enlace.trim();
        validarDatos(fecha, e.getModalidad(), e.getTipo(), nuevoEnlace);
        e.setFechaHora(fecha);
        e.setEnlaceReunion(nuevoEnlace);
        e.setEstado("REPROGRAMADA");
        e = entrevistaDAO.save(e);
        notificarEntrevista(e.getPostulacion(), e, "Entrevista reprogramada");
        return e;
    }

    @Transactional
    public Entrevista marcarRealizada(Integer id, String observaciones, String correo) {
        Entrevista e = buscarEntrevistaActivaPropia(id, correo);
        e.setEstado("REALIZADA");
        if (observaciones != null && !observaciones.isBlank()) e.setObservaciones(observaciones.trim());
        return entrevistaDAO.save(e);
    }

    @Transactional
    public Entrevista cancelar(Integer id, String motivo, String correo) {
        Entrevista e = buscarEntrevistaActivaPropia(id, correo);
        e.setEstado("CANCELADA");
        if (motivo != null && !motivo.isBlank()) e.setObservaciones(motivo.trim());
        e = entrevistaDAO.save(e);
        Usuario candidato = e.getPostulacion().getCandidato();
        String asunto = "Entrevista cancelada - " + e.getPostulacion().getVacante().getTitulo();
        if (asunto.length() > 150) asunto = asunto.substring(0, 150);
        String mensaje = "Hola " + candidato.getNombres() + ", la entrevista programada para el "
            + e.getFechaHora().format(FORMATO_FECHA) + " de la vacante \""
            + e.getPostulacion().getVacante().getTitulo() + "\" ha sido cancelada."
            + (motivo == null || motivo.isBlank() ? "" : "\\nMotivo: " + motivo.trim())
            + "\\n\\nEl equipo de selección se comunicará contigo si corresponde reprogramarla.";
        notificacionService.registrarYEnviarNotificacion(candidato, e.getPostulacion(),
            "ENTREVISTA", asunto, mensaje);
        return e;
    }

    private Usuario buscarReclutador(String correo) {
        return usuarioDAO.findByCorreo(correo).filter(u -> "RECLUTADOR".equalsIgnoreCase(u.getRol()))
            .filter(u -> "ACTIVO".equalsIgnoreCase(u.getEstado()))
            .orElseThrow(() -> new IllegalArgumentException("reclutadorNoEncontrado"));
    }

    private Entrevista buscarEntrevistaActivaPropia(Integer id, String correo) {
        Entrevista e = entrevistaDAO.findById(id).orElseThrow(() -> new IllegalArgumentException("entrevistaNoEncontrada"));
        if (!e.getReclutador().getCorreo().equalsIgnoreCase(correo)) throw new IllegalArgumentException("vacanteNoPropia");
        if (Set.of("REALIZADA", "CANCELADA").contains(e.getEstado())) throw new IllegalArgumentException("entrevistaFinalizada");
        return e;
    }

    private void validarDatos(LocalDateTime fecha, String modalidad, String tipo, String enlace) {
        if (fecha == null || !fecha.isAfter(LocalDateTime.now())) throw new IllegalArgumentException("fechaInvalida");
        if (!MODALIDADES.contains(modalidad)) throw new IllegalArgumentException("modalidadInvalida");
        if (!TIPOS.contains(tipo)) throw new IllegalArgumentException("tipoInvalido");
        if ("VIRTUAL".equals(modalidad) && (enlace == null || enlace.isBlank()))
            throw new IllegalArgumentException("enlaceObligatorio");
    }

    private void notificarEntrevista(Postulacion p, Entrevista e, String titulo) {
        Usuario candidato = p.getCandidato();
        String asunto = (titulo + " - " + p.getVacante().getTitulo());
        if (asunto.length() > 150) asunto = asunto.substring(0, 150);
        StringBuilder mensaje = new StringBuilder("Hola ").append(candidato.getNombres()).append(",\n\n")
            .append("Tu entrevista para la vacante \"").append(p.getVacante().getTitulo()).append("\" ")
            .append("VIRTUAL".equals(e.getModalidad()) ? "será virtual" : "será presencial")
            .append(" el ").append(e.getFechaHora().format(FORMATO_FECHA)).append(".\n");
        if (e.getEnlaceReunion() != null) mensaje.append("Enlace: ").append(e.getEnlaceReunion()).append("\n");
        mensaje.append("\nTipo: ").append(e.getTipo()).append("\n\nEquipo Canvia ATS");
        notificacionService.registrarYEnviarNotificacion(candidato, p, "ENTREVISTA", asunto, mensaje.toString());
    }

    private static String normalizar(String valor) { return valor == null ? "" : valor.trim().toUpperCase(); }
}
