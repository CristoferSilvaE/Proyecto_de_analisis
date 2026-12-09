package com.canvia.ats_gestion_talento.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import com.canvia.ats_gestion_talento.dao.CriterioVacanteDAO;
import com.canvia.ats_gestion_talento.dao.DetalleEvaluacionDAO;
import com.canvia.ats_gestion_talento.dao.EvaluacionPreseleccionDAO;
import com.canvia.ats_gestion_talento.dao.PostulacionDAO;
import com.canvia.ats_gestion_talento.dao.UsuarioDAO;
import com.canvia.ats_gestion_talento.entity.CriterioVacante;
import com.canvia.ats_gestion_talento.entity.CurriculumVitae;
import com.canvia.ats_gestion_talento.entity.DetalleEvaluacion;
import com.canvia.ats_gestion_talento.entity.EstadoPostulacion;
import com.canvia.ats_gestion_talento.entity.EvaluacionPreseleccion;
import com.canvia.ats_gestion_talento.entity.Postulacion;
import com.canvia.ats_gestion_talento.entity.Usuario;
import com.canvia.ats_gestion_talento.entity.Vacante;
import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class PreseleccionServiceTest {

    @Mock private PostulacionDAO postulacionDAO;
    @Mock private CriterioVacanteDAO criterioDAO;
    @Mock private EvaluacionPreseleccionDAO evaluacionDAO;
    @Mock private DetalleEvaluacionDAO detalleDAO;
    @Mock private UsuarioDAO usuarioDAO;
    @Mock private PdfService pdfService;
    @Mock private HistorialService historialService;
    @Mock private NotificacionService notificacionService;

    @InjectMocks private PreseleccionService preseleccionService;

    private Postulacion crearPostulacionBase(Usuario reclutador) {
        Usuario candidato = new Usuario();
        candidato.setIdUsuario(2);
        candidato.setNombres("Juan Carlos");
        candidato.setApellidos("Pérez Gómez");
        candidato.setCorreo("juan@test.com");

        Vacante vacante = new Vacante();
        vacante.setIdVacante(10);
        vacante.setTitulo("Desarrollador Java");
        vacante.setReclutador(reclutador);

        CurriculumVitae cv = new CurriculumVitae();
        cv.setIdCurriculum(20);
        cv.setArchivoUrl("/tmp/cv-juan.pdf");

        EstadoPostulacion estado = new EstadoPostulacion();
        estado.setNombre("RECIBIDA");

        Postulacion postulacion = new Postulacion();
        postulacion.setIdPostulacion(100);
        postulacion.setCandidato(candidato);
        postulacion.setVacante(vacante);
        postulacion.setCurriculum(cv);
        postulacion.setEstado(estado);
        return postulacion;
    }

    private Usuario crearReclutadorActivo() {
        Usuario reclutador = new Usuario();
        reclutador.setIdUsuario(1);
        reclutador.setCorreo("reclutador@test.com");
        reclutador.setRol("RECLUTADOR");
        reclutador.setEstado("ACTIVO");
        return reclutador;
    }

    private List<CriterioVacante> crearCriterios() {
        CriterioVacante c1 = new CriterioVacante();
        c1.setNombre("Java");
        c1.setObligatorio(true);
        c1.setPeso(new BigDecimal("60.00"));

        CriterioVacante c2 = new CriterioVacante();
        c2.setNombre("AWS");
        c2.setObligatorio(false);
        c2.setPeso(new BigDecimal("40.00"));
        return List.of(c1, c2);
    }

    @Test
    void evaluarCandidatoAutomatizado_preseleccionaSiIdentidadYScoreSuperanUmbral() {
        Usuario reclutador = crearReclutadorActivo();
        Postulacion postulacion = crearPostulacionBase(reclutador);

        when(postulacionDAO.findById(100)).thenReturn(Optional.of(postulacion));
        when(usuarioDAO.findByCorreo("reclutador@test.com")).thenReturn(Optional.of(reclutador));
        when(evaluacionDAO.findByPostulacionIdPostulacion(100)).thenReturn(Optional.empty());
        when(criterioDAO.findByVacanteIdVacante(10)).thenReturn(crearCriterios());
        when(pdfService.extraerTextoDePdf("/tmp/cv-juan.pdf"))
                .thenReturn("Juan Perez - Desarrollador con experiencia en Java y Spring Boot");
        when(evaluacionDAO.save(any(EvaluacionPreseleccion.class))).thenAnswer(inv -> {
            EvaluacionPreseleccion e = inv.getArgument(0);
            if (e.getIdEvaluacion() == null) e.setIdEvaluacion(500);
            return e;
        });
        when(detalleDAO.save(any(DetalleEvaluacion.class))).thenAnswer(inv -> inv.getArgument(0));

        EvaluacionPreseleccion resultado =
                preseleccionService.evaluarCandidatoAutomatizado(100, "reclutador@test.com");

        assertEquals("PRESELECCIONADO", resultado.getResultado());
        assertEquals(0, new BigDecimal("60.00").compareTo(resultado.getPuntajeTotal()));
        assertTrue(resultado.getObservaciones().contains("IDENTIDAD_COINCIDE"));
        verify(historialService).cambiarEstado(eq(postulacion), eq("PRESELECCIONADO"), eq(reclutador), anyString());
        verify(notificacionService).registrarYEnviarNotificacion(
                eq(postulacion.getCandidato()), eq(postulacion), eq("ATS"), anyString(), anyString());
    }

    @Test
    void evaluarCandidatoAutomatizado_derivaAVerificacionManualSiIdentidadNoCoincide() {
        Usuario reclutador = crearReclutadorActivo();
        Postulacion postulacion = crearPostulacionBase(reclutador);

        when(postulacionDAO.findById(100)).thenReturn(Optional.of(postulacion));
        when(usuarioDAO.findByCorreo("reclutador@test.com")).thenReturn(Optional.of(reclutador));
        when(evaluacionDAO.findByPostulacionIdPostulacion(100)).thenReturn(Optional.empty());
        when(criterioDAO.findByVacanteIdVacante(10)).thenReturn(crearCriterios());
        when(pdfService.extraerTextoDePdf("/tmp/cv-juan.pdf"))
                .thenReturn("Maria Lopez - Experta en Java y AWS");
        when(evaluacionDAO.save(any(EvaluacionPreseleccion.class))).thenAnswer(inv -> {
            EvaluacionPreseleccion e = inv.getArgument(0);
            if (e.getIdEvaluacion() == null) e.setIdEvaluacion(501);
            return e;
        });
        when(detalleDAO.save(any(DetalleEvaluacion.class))).thenAnswer(inv -> inv.getArgument(0));

        EvaluacionPreseleccion resultado =
                preseleccionService.evaluarCandidatoAutomatizado(100, "reclutador@test.com");

        assertEquals("VERIFICACION_MANUAL", resultado.getResultado());
        assertEquals(0, new BigDecimal("100.00").compareTo(resultado.getPuntajeTotal()));
        assertTrue(resultado.getObservaciones().contains("IDENTIDAD_NO_VERIFICADA"));
        verify(historialService).cambiarEstado(
                eq(postulacion), eq("RECIBIDA"), eq(reclutador), contains("VERIFICACION_MANUAL"));
    }

    @Test
    void resolverDecisionManual_preseleccionaYNotificaAlCandidato() {
        Usuario reclutador = crearReclutadorActivo();
        Postulacion postulacion = crearPostulacionBase(reclutador);

        EvaluacionPreseleccion evaluacion = new EvaluacionPreseleccion();
        evaluacion.setIdEvaluacion(502);
        evaluacion.setPostulacion(postulacion);
        evaluacion.setReclutador(reclutador);
        evaluacion.setResultado("VERIFICACION_MANUAL");
        evaluacion.setObservaciones("IDENTIDAD_NO_VERIFICADA");

        when(postulacionDAO.findById(100)).thenReturn(Optional.of(postulacion));
        when(usuarioDAO.findByCorreo("reclutador@test.com")).thenReturn(Optional.of(reclutador));
        when(evaluacionDAO.findByPostulacionIdPostulacion(100)).thenReturn(Optional.of(evaluacion));
        when(evaluacionDAO.save(any(EvaluacionPreseleccion.class))).thenAnswer(inv -> inv.getArgument(0));

        EvaluacionPreseleccion resuelta =
                preseleccionService.resolverDecisionManual(100, "PRESELECCIONAR", "reclutador@test.com");

        assertEquals("PRESELECCIONADO", resuelta.getResultado());
        assertTrue(resuelta.getObservaciones().contains("DECISION_MANUAL:"));
        verify(historialService).cambiarEstado(eq(postulacion), eq("PRESELECCIONADO"), eq(reclutador), anyString());
        verify(notificacionService).registrarYEnviarNotificacion(
                eq(postulacion.getCandidato()), eq(postulacion), eq("ATS"), anyString(), anyString());
    }
}