package com.canvia.ats_gestion_talento.service;

import com.canvia.ats_gestion_talento.dao.CriterioVacanteDAO;
import com.canvia.ats_gestion_talento.dao.UsuarioDAO;
import com.canvia.ats_gestion_talento.dao.VacanteDAO;
import com.canvia.ats_gestion_talento.dto.VacanteDto;
import com.canvia.ats_gestion_talento.entity.CriterioVacante;
import com.canvia.ats_gestion_talento.entity.Usuario;
import com.canvia.ats_gestion_talento.entity.Vacante;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class VacanteService {

  private final VacanteDAO vacanteDAO;
  private final CriterioVacanteDAO criterioVacanteDAO;
  private final UsuarioDAO usuarioDAO;

  public List<Vacante> listarPublicadas() {
    return vacanteDAO.buscarPorEstado("PUBLICADA");
  }

  public List<Vacante> listarTodas() {
    return vacanteDAO.listarTodas();
  }

  public Optional<Vacante> buscarPorId(Integer id) {
    return vacanteDAO.buscarPorId(id);
  }

  @Transactional
  public Vacante guardar(Vacante vacante) {
    return vacanteDAO.guardar(vacante);
  }

  @Transactional
  public Vacante crearPublicada(VacanteDto dto, String correoReclutador) {

    if (dto.getFechaCierre() != null && dto.getFechaCierre().isBefore(LocalDate.now())) {
      throw new IllegalArgumentException("La fecha de cierre no puede ser anterior a hoy.");
    }

    Usuario reclutador =
        usuarioDAO
            .findByCorreo(correoReclutador)
            .orElseThrow(
                () -> new IllegalArgumentException("No se encontró al reclutador autenticado."));

    if (!"RECLUTADOR".equalsIgnoreCase(reclutador.getRol())) {
      throw new IllegalArgumentException("El usuario no tiene permisos de reclutador.");
    }

    List<String> criterios = procesarCriterios(dto.getCriteriosTexto());

    String modalidad = normalizarModalidad(dto.getModalidad());

    Vacante vacante = new Vacante();

    vacante.setReclutador(reclutador);
    vacante.setTitulo(dto.getTitulo().trim());
    vacante.setDescripcion(dto.getDescripcion().trim());
    vacante.setArea(dto.getArea().trim());
    vacante.setUbicacion(dto.getUbicacion().trim());
    vacante.setModalidad(modalidad);
    vacante.setEstado("PUBLICADA");
    vacante.setFechaPublicacion(LocalDate.now());
    vacante.setFechaCierre(dto.getFechaCierre());

    // Primero guardamos la vacante para obtener su ID.
    vacante = vacanteDAO.guardar(vacante);

    // Distribuimos el peso de los criterios hasta completar 100%.
    BigDecimal pesoBase =
        new BigDecimal("100.00").divide(BigDecimal.valueOf(criterios.size()), 2, RoundingMode.DOWN);

    BigDecimal pesoAsignado = BigDecimal.ZERO;

    for (int i = 0; i < criterios.size(); i++) {

      BigDecimal peso =
          (i == criterios.size() - 1) ? new BigDecimal("100.00").subtract(pesoAsignado) : pesoBase;

      CriterioVacante criterio = new CriterioVacante();

      criterio.setVacante(vacante);
      criterio.setNombre(criterios.get(i));
      criterio.setDescripcion("Criterio de evaluación ATS");
      // Los criterios ingresados alimentan el puntaje ponderado; no son filtros excluyentes.
      // Si en el futuro se habilitan criterios obligatorios, deberán configurarse explícitamente.
      criterio.setObligatorio(false);
      criterio.setPeso(peso);

      criterioVacanteDAO.save(criterio);

      pesoAsignado = pesoAsignado.add(peso);
    }

    return vacante;
  }

  private List<String> procesarCriterios(String texto) {

    if (texto == null || texto.isBlank()) {
      throw new IllegalArgumentException("Debes ingresar al menos un criterio ATS.");
    }

    List<String> criterios = new ArrayList<>();
    Set<String> unicos = new HashSet<>();

    for (String elemento : texto.split("[,;\\r\\n]+")) {

      String nombre = elemento.trim();

      if (nombre.isEmpty()) {
        continue;
      }

      if (nombre.length() > 100) {
        throw new IllegalArgumentException("Cada criterio debe tener máximo 100 caracteres.");
      }

      if (unicos.add(nombre.toLowerCase(Locale.ROOT))) {
        criterios.add(nombre);
      }
    }

    if (criterios.isEmpty()) {
      throw new IllegalArgumentException("Ingresa al menos un criterio ATS.");
    }

    if (criterios.size() > 20) {
      throw new IllegalArgumentException("Puedes ingresar como máximo 20 criterios.");
    }

    return criterios;
  }

  private String normalizarModalidad(String modalidad) {

    if (modalidad == null) {
      throw new IllegalArgumentException("Selecciona una modalidad válida.");
    }

    return switch (modalidad.trim().toUpperCase(Locale.ROOT)) {
      case "REMOTO" -> "Remoto";
      case "HIBRIDO", "HÍBRIDO" -> "Híbrido";
      case "PRESENCIAL" -> "Presencial";
      default -> throw new IllegalArgumentException("Modalidad no válida.");
    };
  }
}
