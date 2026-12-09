package com.canvia.ats_gestion_talento.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import com.canvia.ats_gestion_talento.dao.CurriculumVitaeDAO;
import com.canvia.ats_gestion_talento.dao.EstadoPostulacionDAO;
import com.canvia.ats_gestion_talento.dao.PostulacionDAO;
import com.canvia.ats_gestion_talento.dao.UsuarioDAO;
import com.canvia.ats_gestion_talento.dao.VacanteDAO;
import com.canvia.ats_gestion_talento.dto.PostulacionRequestDto;
import com.canvia.ats_gestion_talento.entity.Postulacion;
import com.canvia.ats_gestion_talento.entity.Usuario;
import com.canvia.ats_gestion_talento.entity.Vacante;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockMultipartFile;

@ExtendWith(MockitoExtension.class)
class PostulacionServiceTest {

    @Mock private PostulacionDAO postulacionDAO;
    @Mock private UsuarioDAO usuarioDAO;
    @Mock private VacanteDAO vacanteDAO;
    @Mock private EstadoPostulacionDAO estadoDAO;
    @Mock private CurriculumVitaeDAO curriculumDAO;
    @Mock private NotificacionService notificacionService;

    @InjectMocks private PostulacionService postulacionService;

    private Usuario crearCandidatoActivo() {
        Usuario candidato = new Usuario();
        candidato.setIdUsuario(2);
        candidato.setNombres("Juan");
        candidato.setApellidos("Candidato");
        candidato.setCorreo("candidato@test.com");
        candidato.setRol("CANDIDATO");
        candidato.setEstado("ACTIVO");
        return candidato;
    }

    @Test
    void registrarPostulacion_rechazaVacanteNoPublicada() {
        Usuario candidato = crearCandidatoActivo();
        Vacante vacante = new Vacante();
        vacante.setIdVacante(7);
        vacante.setEstado("CERRADA");

        PostulacionRequestDto dto = new PostulacionRequestDto();
        dto.setIdVacante(7);

        when(usuarioDAO.findByCorreo("candidato@test.com")).thenReturn(Optional.of(candidato));
        when(vacanteDAO.buscarPorId(7)).thenReturn(Optional.of(vacante));

        IllegalArgumentException ex = assertThrows(
                IllegalArgumentException.class,
                () -> postulacionService.registrarPostulacion(dto, "candidato@test.com"));

        assertEquals("vacanteNoDisponible", ex.getMessage());
        verifyNoInteractions(curriculumDAO, postulacionDAO);
    }

    @Test
    void registrarPostulacion_rechazaPostulacionDuplicada() {
        Usuario candidato = crearCandidatoActivo();
        Vacante vacante = new Vacante();
        vacante.setIdVacante(7);
        vacante.setEstado("PUBLICADA");
        vacante.setFechaCierre(LocalDate.now().plusDays(5));

        PostulacionRequestDto dto = new PostulacionRequestDto();
        dto.setIdVacante(7);

        when(usuarioDAO.findByCorreo("candidato@test.com")).thenReturn(Optional.of(candidato));
        when(vacanteDAO.buscarPorId(7)).thenReturn(Optional.of(vacante));
        when(postulacionDAO.findByCandidatoIdUsuarioAndVacanteIdVacante(2, 7))
                .thenReturn(Optional.of(new Postulacion()));

        IllegalArgumentException ex = assertThrows(
                IllegalArgumentException.class,
                () -> postulacionService.registrarPostulacion(dto, "candidato@test.com"));

        assertEquals("postulacionDuplicada", ex.getMessage());
        verifyNoInteractions(curriculumDAO, notificacionService);
    }

    @Test
    void registrarPostulacion_rechazaArchivoSinFirmaPdf() {
        Usuario candidato = crearCandidatoActivo();
        Vacante vacante = new Vacante();
        vacante.setIdVacante(7);
        vacante.setEstado("PUBLICADA");
        vacante.setFechaCierre(LocalDate.now().plusDays(5));

        MockMultipartFile falsoPdf = new MockMultipartFile(
                "archivoCv",
                "cv.pdf",
                "application/pdf",
                "contenido que no es un PDF real".getBytes(StandardCharsets.UTF_8));

        PostulacionRequestDto dto = new PostulacionRequestDto();
        dto.setIdVacante(7);
        dto.setArchivoCv(falsoPdf);

        when(usuarioDAO.findByCorreo("candidato@test.com")).thenReturn(Optional.of(candidato));
        when(vacanteDAO.buscarPorId(7)).thenReturn(Optional.of(vacante));
        when(postulacionDAO.findByCandidatoIdUsuarioAndVacanteIdVacante(2, 7))
                .thenReturn(Optional.empty());

        IllegalArgumentException ex = assertThrows(
                IllegalArgumentException.class,
                () -> postulacionService.registrarPostulacion(dto, "candidato@test.com"));

        assertEquals("formatoInvalido", ex.getMessage());
        verifyNoInteractions(curriculumDAO, estadoDAO, notificacionService);
    }
}