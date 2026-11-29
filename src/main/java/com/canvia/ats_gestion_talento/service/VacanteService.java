package com.canvia.ats_gestion_talento.service;

import com.canvia.ats_gestion_talento.dao.CriterioVacanteDAO;
import com.canvia.ats_gestion_talento.dao.UsuarioDAO;
import com.canvia.ats_gestion_talento.dao.VacanteDAO;
import com.canvia.ats_gestion_talento.dto.VacanteDto;
import com.canvia.ats_gestion_talento.dto.VacanteEdicionDto;
import com.canvia.ats_gestion_talento.entity.CriterioVacante;
import com.canvia.ats_gestion_talento.entity.Usuario;
import com.canvia.ats_gestion_talento.entity.Vacante;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.*;
import java.util.stream.Collectors;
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
        return vacanteDAO.buscarPorEstado("PUBLICADA").stream()
            .filter(v -> v.getFechaCierre() == null || !v.getFechaCierre().isBefore(LocalDate.now()))
            .toList();
    }

    public List<Vacante> buscarPublicadas(String texto, String area, String modalidad) {
        String q = texto == null ? "" : texto.trim().toLowerCase(Locale.ROOT);
        String a = area == null ? "" : area.trim().toLowerCase(Locale.ROOT);
        String m = modalidad == null ? "" : modalidad.trim().toLowerCase(Locale.ROOT);
        return listarPublicadas().stream()
            .filter(v -> q.isBlank() || contiene(v.getTitulo(), q) || contiene(v.getDescripcion(), q) || contiene(v.getArea(), q))
            .filter(v -> a.isBlank() || a.equals("todas") || contiene(v.getArea(), a))
            .filter(v -> m.isBlank() || m.equals("todas") || contiene(v.getModalidad(), m))
            .toList();
    }

    public List<Vacante> listarTodas() {
        return vacanteDAO.listarTodas();
    }

    public Optional<Vacante> buscarPorId(Integer id) {
        return vacanteDAO.buscarPorId(id);
    }

    public List<CriterioVacante> listarCriterios(Integer idVacante) {
        return criterioVacanteDAO.findByVacanteIdVacante(idVacante);
    }

    public long contarPublicadas() {
        return listarPublicadas().size();
    }

    @Transactional
    public Vacante crearPublicada(VacanteDto dto, String correoReclutador) {
        if (dto.getFechaCierre() != null && dto.getFechaCierre().isBefore(LocalDate.now())) {
            throw new IllegalArgumentException("La fecha de cierre no puede ser anterior a hoy.");
        }
        Usuario reclutador = usuarioDAO.findByCorreo(correoReclutador)
            .filter(u -> "RECLUTADOR".equalsIgnoreCase(u.getRol()))
            .filter(u -> "ACTIVO".equalsIgnoreCase(u.getEstado()))
            .orElseThrow(() -> new IllegalArgumentException("No se encontró al reclutador activo."));

        List<String> criterios = procesarCriterios(dto.getCriteriosTexto());
        Vacante vacante = new Vacante();
        vacante.setReclutador(reclutador);
        vacante.setTitulo(dto.getTitulo().trim());
        vacante.setDescripcion(dto.getDescripcion().trim());
        vacante.setArea(dto.getArea().trim());
        vacante.setUbicacion(dto.getUbicacion().trim());
        vacante.setModalidad(normalizarModalidad(dto.getModalidad()));
        vacante.setEstado("PUBLICADA");
        vacante.setFechaPublicacion(LocalDate.now());
        vacante.setFechaCierre(dto.getFechaCierre());
        vacante = vacanteDAO.guardar(vacante);

        BigDecimal pesoBase = new BigDecimal("100.00").divide(BigDecimal.valueOf(criterios.size()), 2, RoundingMode.DOWN);
        BigDecimal pesoAsignado = BigDecimal.ZERO;
        for (int i = 0; i < criterios.size(); i++) {
            BigDecimal peso = i == criterios.size() - 1
                ? new BigDecimal("100.00").subtract(pesoAsignado) : pesoBase;
            CriterioVacante criterio = new CriterioVacante();
            criterio.setVacante(vacante);
            criterio.setNombre(criterios.get(i));
            criterio.setDescripcion("Criterio de evaluación ATS");
            criterio.setObligatorio(false);
            criterio.setPeso(peso);
            criterioVacanteDAO.save(criterio);
            pesoAsignado = pesoAsignado.add(peso);
        }
        return vacante;
    }

    @Transactional
    public Vacante actualizar(Integer id, VacanteEdicionDto dto, String correoReclutador) {
        Vacante vacante = buscarPropia(id, correoReclutador);
        if (dto.getFechaCierre() != null && dto.getFechaCierre().isBefore(LocalDate.now())) {
            throw new IllegalArgumentException("La fecha de cierre no puede ser anterior a hoy.");
        }
        if ("CERRADA".equalsIgnoreCase(vacante.getEstado())) {
            throw new IllegalArgumentException("No se puede editar una vacante cerrada.");
        }
        vacante.setTitulo(dto.getTitulo().trim());
        vacante.setDescripcion(dto.getDescripcion().trim());
        vacante.setArea(dto.getArea().trim());
        vacante.setUbicacion(dto.getUbicacion().trim());
        vacante.setModalidad(normalizarModalidad(dto.getModalidad()));
        vacante.setFechaCierre(dto.getFechaCierre());
        return vacanteDAO.guardar(vacante);
    }

    @Transactional
    public Vacante cambiarEstado(Integer id, String estado, String correoReclutador) {
        Vacante vacante = buscarPropia(id, correoReclutador);
        String nuevo = estado == null ? "" : estado.trim().toUpperCase(Locale.ROOT);
        if (!Set.of("PUBLICADA", "PAUSADA", "CERRADA").contains(nuevo)) {
            throw new IllegalArgumentException("Estado de vacante no válido.");
        }
        if ("CERRADA".equalsIgnoreCase(vacante.getEstado()) && !"CERRADA".equals(nuevo)) {
            throw new IllegalArgumentException("Una vacante cerrada no puede reabrirse desde este panel.");
        }
        vacante.setEstado(nuevo);
        return vacanteDAO.guardar(vacante);
    }

    public Vacante buscarPropia(Integer id, String correoReclutador) {
        Vacante vacante = vacanteDAO.buscarPorId(id)
            .orElseThrow(() -> new IllegalArgumentException("La vacante no existe."));
        if (vacante.getReclutador() == null || !vacante.getReclutador().getCorreo().equalsIgnoreCase(correoReclutador)) {
            throw new IllegalArgumentException("No tienes permiso para modificar esta vacante.");
        }
        return vacante;
    }

    private List<String> procesarCriterios(String texto) {
        if (texto == null || texto.isBlank()) throw new IllegalArgumentException("Debes ingresar al menos un criterio ATS.");
        List<String> criterios = new ArrayList<>();
        Set<String> unicos = new HashSet<>();
        for (String elemento : texto.split("[,;\\r\\n]+")) {
            String nombre = elemento.trim();
            if (nombre.isEmpty()) continue;
            if (nombre.length() > 100) throw new IllegalArgumentException("Cada criterio debe tener máximo 100 caracteres.");
            if (unicos.add(nombre.toLowerCase(Locale.ROOT))) criterios.add(nombre);
        }
        if (criterios.isEmpty()) throw new IllegalArgumentException("Ingresa al menos un criterio ATS.");
        if (criterios.size() > 20) throw new IllegalArgumentException("Puedes ingresar como máximo 20 criterios.");
        return criterios;
    }

    private String normalizarModalidad(String modalidad) {
        if (modalidad == null) throw new IllegalArgumentException("Selecciona una modalidad válida.");
        return switch (modalidad.trim().toUpperCase(Locale.ROOT)) {
            case "REMOTO" -> "Remoto";
            case "HIBRIDO", "HÍBRIDO" -> "Híbrido";
            case "PRESENCIAL" -> "Presencial";
            default -> throw new IllegalArgumentException("Modalidad no válida.");
        };
    }

    private boolean contiene(String valor, String q) {
        return valor != null && valor.toLowerCase(Locale.ROOT).contains(q);
    }
}
