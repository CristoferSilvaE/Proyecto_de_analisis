package com.canvia.ats_gestion_talento.integration;

import static org.junit.jupiter.api.Assertions.*;

import com.canvia.ats_gestion_talento.dao.UsuarioDAO;
import com.canvia.ats_gestion_talento.dto.VacanteDto;
import com.canvia.ats_gestion_talento.entity.CriterioVacante;
import com.canvia.ats_gestion_talento.entity.Usuario;
import com.canvia.ats_gestion_talento.entity.Vacante;
import com.canvia.ats_gestion_talento.service.VacanteService;
import jakarta.persistence.EntityManager;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class VacanteIntegracionTest {

    @Autowired private UsuarioDAO usuarioDAO;
    @Autowired private VacanteService vacanteService;
    @Autowired private EntityManager entityManager;

    @Test
    void flujoCompletoPublicarBuscarYPausarVacanteConCriteriosEnH2() {
        Usuario reclutador = new Usuario();
        reclutador.setNombres("Carlos");
        reclutador.setApellidos("Reclutador");
        reclutador.setCorreo("integracion.reclutador@canvia.test");
        reclutador.setPasswordHash("$2a$10$hashPruebaIntegracion12345678901234567890123456789012");
        reclutador.setRol("RECLUTADOR");
        reclutador.setEstado("ACTIVO");
        usuarioDAO.save(reclutador);

        VacanteDto dto = new VacanteDto();
        dto.setTitulo("Arquitecto Cloud Java");
        dto.setDescripcion("Diseño de plataformas cloud nativas y microservicios.");
        dto.setArea("Cloud");
        dto.setUbicacion("Lima, Perú");
        dto.setModalidad("remoto");
        dto.setFechaCierre(LocalDate.now().plusDays(15));
        dto.setCriteriosTexto("Java, Spring Boot, AWS");

        Vacante guardada = vacanteService.crearPublicada(dto, reclutador.getCorreo());
        assertNotNull(guardada.getIdVacante());

        entityManager.flush();
        entityManager.clear();

        List<Vacante> encontradas = vacanteService.buscarPublicadas("Arquitecto", "Cloud", "Remoto");
        assertEquals(1, encontradas.size());
        assertEquals("Arquitecto Cloud Java", encontradas.get(0).getTitulo());
        assertEquals("Remoto", encontradas.get(0).getModalidad());
        assertEquals(reclutador.getCorreo(), encontradas.get(0).getReclutador().getCorreo());

        List<CriterioVacante> criterios = vacanteService.listarCriterios(guardada.getIdVacante());
        assertEquals(3, criterios.size());
        BigDecimal sumaPesos = criterios.stream()
                .map(CriterioVacante::getPeso)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        assertEquals(0, new BigDecimal("100.00").compareTo(sumaPesos));

        vacanteService.cambiarEstado(guardada.getIdVacante(), "PAUSADA", reclutador.getCorreo());
        entityManager.flush();
        entityManager.clear();

        assertTrue(vacanteService.buscarPublicadas("Arquitecto", "Cloud", "Remoto").isEmpty());
        Vacante pausada = vacanteService.buscarPorId(guardada.getIdVacante()).orElseThrow();
        assertEquals("PAUSADA", pausada.getEstado());
    }
}