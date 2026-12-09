package com.canvia.ats_gestion_talento.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import com.canvia.ats_gestion_talento.dao.CriterioVacanteDAO;
import com.canvia.ats_gestion_talento.dao.UsuarioDAO;
import com.canvia.ats_gestion_talento.dao.VacanteDAO;
import com.canvia.ats_gestion_talento.dto.VacanteDto;
import com.canvia.ats_gestion_talento.entity.CriterioVacante;
import com.canvia.ats_gestion_talento.entity.Usuario;
import com.canvia.ats_gestion_talento.entity.Vacante;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class VacanteServiceTest {

    @Mock private VacanteDAO vacanteDAO;
    @Mock private CriterioVacanteDAO criterioVacanteDAO;
    @Mock private UsuarioDAO usuarioDAO;

    @InjectMocks private VacanteService vacanteService;

    @Test
    void crearPublicada_distribuyePesosAlCienPorCientoYNormalizaModalidad() {
        Usuario reclutador = new Usuario();
        reclutador.setIdUsuario(1);
        reclutador.setCorreo("reclutador@test.com");
        reclutador.setRol("RECLUTADOR");
        reclutador.setEstado("ACTIVO");

        VacanteDto dto = new VacanteDto();
        dto.setTitulo("  Desarrollador Java Senior  ");
        dto.setDescripcion("  Desarrollo de microservicios con Spring Boot  ");
        dto.setArea("  Desarrollo Backend  ");
        dto.setUbicacion("  Lima, Perú  ");
        dto.setModalidad("hibrido");
        dto.setFechaCierre(LocalDate.now().plusDays(10));
        dto.setCriteriosTexto("Java, Spring Boot, java, SQL");

        when(usuarioDAO.findByCorreo("reclutador@test.com")).thenReturn(Optional.of(reclutador));
        when(vacanteDAO.guardar(any(Vacante.class))).thenAnswer(inv -> {
            Vacante v = inv.getArgument(0);
            v.setIdVacante(10);
            return v;
        });
        when(criterioVacanteDAO.save(any(CriterioVacante.class))).thenAnswer(inv -> inv.getArgument(0));

        Vacante creada = vacanteService.crearPublicada(dto, "reclutador@test.com");

        assertEquals("PUBLICADA", creada.getEstado());
        assertEquals("Híbrido", creada.getModalidad());
        assertEquals("Desarrollador Java Senior", creada.getTitulo());

        ArgumentCaptor<CriterioVacante> captor = ArgumentCaptor.forClass(CriterioVacante.class);
        verify(criterioVacanteDAO, times(3)).save(captor.capture());

        List<CriterioVacante> criteriosGuardados = captor.getAllValues();
        BigDecimal sumaPesos = criteriosGuardados.stream()
                .map(CriterioVacante::getPeso)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        assertEquals(0, new BigDecimal("100.00").compareTo(sumaPesos));
    }

    @Test
    void crearPublicada_rechazaFechaCierreAnteriorAHoy() {
        VacanteDto dto = new VacanteDto();
        dto.setTitulo("Analista QA");
        dto.setDescripcion("Automatización");
        dto.setArea("QA");
        dto.setUbicacion("Lima");
        dto.setModalidad("Remoto");
        dto.setFechaCierre(LocalDate.now().minusDays(1));
        dto.setCriteriosTexto("Java, Selenium");

        IllegalArgumentException ex = assertThrows(
                IllegalArgumentException.class,
                () -> vacanteService.crearPublicada(dto, "reclutador@test.com"));

        assertEquals("La fecha de cierre no puede ser anterior a hoy.", ex.getMessage());
        verifyNoInteractions(vacanteDAO, criterioVacanteDAO);
    }

    @Test
    void cambiarEstado_rechazaReabrirVacanteCerrada() {
        Usuario reclutador = new Usuario();
        reclutador.setIdUsuario(1);
        reclutador.setCorreo("reclutador@test.com");

        Vacante cerrada = new Vacante();
        cerrada.setIdVacante(5);
        cerrada.setReclutador(reclutador);
        cerrada.setEstado("CERRADA");

        when(vacanteDAO.buscarPorId(5)).thenReturn(Optional.of(cerrada));

        IllegalArgumentException ex = assertThrows(
                IllegalArgumentException.class,
                () -> vacanteService.cambiarEstado(5, "PUBLICADA", "reclutador@test.com"));

        assertEquals("Una vacante cerrada no puede reabrirse desde este panel.", ex.getMessage());
        verify(vacanteDAO, never()).guardar(any());
    }
}