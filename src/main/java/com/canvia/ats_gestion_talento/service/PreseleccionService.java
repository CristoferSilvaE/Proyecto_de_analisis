package com.canvia.ats_gestion_talento.service;

import com.canvia.ats_gestion_talento.dao.CriterioVacanteDAO;
import com.canvia.ats_gestion_talento.dao.DetalleEvaluacionDAO;
import com.canvia.ats_gestion_talento.dao.EvaluacionPreseleccionDAO;
import com.canvia.ats_gestion_talento.dao.PostulacionDAO;
import com.canvia.ats_gestion_talento.dao.UsuarioDAO;
import com.canvia.ats_gestion_talento.entity.CriterioVacante;
import com.canvia.ats_gestion_talento.entity.DetalleEvaluacion;
import com.canvia.ats_gestion_talento.entity.EvaluacionPreseleccion;
import com.canvia.ats_gestion_talento.entity.Postulacion;
import com.canvia.ats_gestion_talento.entity.Usuario;
import java.math.BigDecimal;
import java.text.Normalizer;
import java.util.List;
import java.util.Locale;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class PreseleccionService {
    private static final BigDecimal PUNTAJE_MINIMO = new BigDecimal("50.00");

    private final PostulacionDAO postulacionDAO;
    private final CriterioVacanteDAO criterioDAO;
    private final EvaluacionPreseleccionDAO evaluacionDAO;
    private final DetalleEvaluacionDAO detalleDAO;
    private final UsuarioDAO usuarioDAO;
    private final PdfService pdfService;
    private final HistorialService historialService;
    private final NotificacionService notificacionService;

    public long contarEvaluaciones() {
        return evaluacionDAO.count();
    }

    public List<EvaluacionPreseleccion> listarTopMatches(int limite) {
        return evaluacionDAO.findTopEvaluaciones(limite);
    }

    public java.util.Optional<EvaluacionPreseleccion> buscarPorPostulacion(Integer idPostulacion) {
        return evaluacionDAO.findByPostulacionIdPostulacion(idPostulacion);
    }

    public List<DetalleEvaluacion> listarDetalles(Integer idEvaluacion) {
        return detalleDAO.findByEvaluacionIdEvaluacion(idEvaluacion);
    }

    @Transactional
    public EvaluacionPreseleccion evaluarCandidatoAutomatizado(Integer idPostulacion, String correoReclutador) {
        Postulacion postulacion = postulacionDAO.findById(idPostulacion)
            .orElseThrow(() -> new IllegalArgumentException("postulacionNoEncontrada"));
        Usuario reclutador = usuarioDAO.findByCorreo(correoReclutador)
            .filter(u -> "RECLUTADOR".equalsIgnoreCase(u.getRol()))
            .filter(u -> "ACTIVO".equalsIgnoreCase(u.getEstado()))
            .orElseThrow(() -> new IllegalArgumentException("reclutadorNoEncontrado"));
        if (postulacion.getVacante().getReclutador() == null
                || !postulacion.getVacante().getReclutador().getIdUsuario().equals(reclutador.getIdUsuario())) {
            throw new IllegalArgumentException("vacanteNoPropia");
        }
        if (!"RECIBIDA".equalsIgnoreCase(postulacion.getEstado().getNombre())
                || evaluacionDAO.findByPostulacionIdPostulacion(idPostulacion).isPresent()) {
            throw new IllegalArgumentException("postulacionYaEvaluada");
        }

        List<CriterioVacante> criterios = criterioDAO.findByVacanteIdVacante(postulacion.getVacante().getIdVacante());
        if (criterios.isEmpty()) throw new IllegalStateException("La vacante no tiene criterios ATS configurados.");

        String textoCv = pdfService.extraerTextoDePdf(postulacion.getCurriculum().getArchivoUrl());
        if (textoCv == null || textoCv.isBlank()) throw new IllegalArgumentException("cvNoLegible");
        String cvNormalizado = normalizarTexto(textoCv);
        boolean identidadVerificada = identidadVerificada(postulacion.getCandidato(), cvNormalizado);

        EvaluacionPreseleccion evaluacion = new EvaluacionPreseleccion();
        evaluacion.setPostulacion(postulacion);
        evaluacion.setReclutador(reclutador);
        evaluacion.setResultado("PENDIENTE");
        evaluacion = evaluacionDAO.save(evaluacion);

        BigDecimal puntajeTotal = BigDecimal.ZERO;
        boolean cumpleTodosObligatorios = true;
        for (CriterioVacante criterio : criterios) {
            String criterioNormalizado = normalizarTexto(criterio.getNombre());
            boolean cumple = !criterioNormalizado.isBlank()
                && (" " + cvNormalizado + " ").contains(" " + criterioNormalizado + " ");
            if (Boolean.TRUE.equals(criterio.getObligatorio()) && !cumple) cumpleTodosObligatorios = false;
            BigDecimal puntaje = cumple && criterio.getPeso() != null ? criterio.getPeso() : BigDecimal.ZERO;
            puntajeTotal = puntajeTotal.add(puntaje);

            DetalleEvaluacion detalle = new DetalleEvaluacion();
            detalle.setEvaluacion(evaluacion);
            detalle.setCriterio(criterio);
            detalle.setCumple(cumple);
            detalle.setPuntaje(puntaje);
            detalle.setObservacion(cumple ? "Criterio encontrado en el texto del CV." : "No se encontró el criterio en el texto del CV.");
            detalleDAO.save(detalle);
        }

        String veredicto = !identidadVerificada ? "VERIFICACION_MANUAL"
            : (cumpleTodosObligatorios && puntajeTotal.compareTo(PUNTAJE_MINIMO) >= 0
                ? "PRESELECCIONADO" : "DESCARTADO");
        evaluacion.setPuntajeTotal(puntajeTotal);
        evaluacion.setResultado(veredicto);
        String observaciones = "Evaluación automatizada por coincidencia textual de los criterios configurados en la vacante.";
        observaciones += identidadVerificada
            ? " IDENTIDAD_COINCIDE: se encontraron el primer nombre y apellido registrados en el CV."
            : " IDENTIDAD_NO_VERIFICADA: el CV no contiene el primer nombre y primer apellido registrados del candidato. Se requiere revisión humana.";
        evaluacion.setObservaciones(observaciones);
        evaluacion = evaluacionDAO.save(evaluacion);
        if (identidadVerificada) {
            historialService.cambiarEstado(postulacion, veredicto, reclutador,
                "Evaluación ATS completada. Puntaje: " + puntajeTotal + "/100.");
        } else {
            // La postulación permanece RECIBIDA hasta que el reclutador valide la identidad.
            historialService.cambiarEstado(postulacion, "RECIBIDA", reclutador,
                "VERIFICACION_MANUAL: el nombre del CV no coincide con los datos del candidato. Puntaje ATS preliminar: "
                    + puntajeTotal + "/100. No se permite preselección automática.");
        }

        String asunto = ("VERIFICACION_MANUAL".equals(veredicto) ? "Verificación manual requerida: " : "Resultado ATS: ")
            + veredicto + " - " + postulacion.getVacante().getTitulo();
        if (asunto.length() > 150) asunto = asunto.substring(0, 150);
        String mensaje = "Hola " + postulacion.getCandidato().getNombres() + ", tu CV para la vacante \""
            + postulacion.getVacante().getTitulo() + "\" fue evaluado. Resultado: " + veredicto
            + ". Puntaje de coincidencia: " + puntajeTotal + "/100."
            + " Este resultado es una ayuda automatizada y no reemplaza la revisión del equipo de selección.";
        if ("VERIFICACION_MANUAL".equals(veredicto)) {
            mensaje = "Tu CV requiere una verificación manual de identidad antes de continuar con el proceso. "
                + "El equipo de selección revisará el documento y actualizará el estado de tu postulación.";
        }
        if (!identidadVerificada) {
            mensaje += " Además, el nombre del CV requiere verificación manual porque no coincide con los datos registrados.";
        }
        // El resultado ATS debe llegar por correo y permanecer visible en el portal del candidato.
        notificacionService.registrarYEnviarNotificacion(postulacion.getCandidato(), postulacion,
            "ATS", asunto, mensaje);

        log.info("Evaluación ATS {} para postulación {}. Resultado: {}, puntaje: {}",
            evaluacion.getIdEvaluacion(), idPostulacion, veredicto, puntajeTotal);
        return evaluacion;
    }

    private boolean identidadVerificada(Usuario candidato, String cvNormalizado) {
        if (candidato == null || cvNormalizado == null || cvNormalizado.isBlank()) return false;
        String[] nombres = normalizarTexto(candidato.getNombres()).split(" ");
        String[] apellidos = normalizarTexto(candidato.getApellidos()).split(" ");
        if (nombres.length == 0 || apellidos.length == 0) return false;
        return contienePalabra(cvNormalizado, nombres[0]) && contienePalabra(cvNormalizado, apellidos[0]);
    }

    private boolean contienePalabra(String texto, String palabra) {
        return palabra != null && !palabra.isBlank()
            && (" " + texto + " ").contains(" " + palabra + " ");
    }

    private String normalizarTexto(String texto) {
        if (texto == null) return "";
        String sinAcentos = Normalizer.normalize(texto, Normalizer.Form.NFD).replaceAll("\\p{M}+", "");
        return sinAcentos.toLowerCase(Locale.ROOT).replaceAll("[^\\p{L}\\p{N}+#.]+", " ")
            .trim().replaceAll("\\s+", " ");
    }
}
