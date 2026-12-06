package com.canvia.ats_gestion_talento.dao;

import com.canvia.ats_gestion_talento.entity.Postulacion;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Repository;

@Repository
public class PostulacionDAO extends BaseDAO<Postulacion> {
    public PostulacionDAO() { super(Postulacion.class); }

    public List<Postulacion> findByCandidatoIdUsuario(Integer idCandidato) {
        return entityManager.createQuery(
            "SELECT p FROM Postulacion p JOIN FETCH p.vacante JOIN FETCH p.estado JOIN FETCH p.curriculum " +
            "WHERE p.candidato.idUsuario = :id ORDER BY p.fechaPostulacion DESC", Postulacion.class)
            .setParameter("id", idCandidato).getResultList();
    }

    public List<Postulacion> findByVacanteIdVacante(Integer idVacante) {
        return entityManager.createQuery(
            "SELECT p FROM Postulacion p JOIN FETCH p.candidato JOIN FETCH p.estado JOIN FETCH p.vacante " +
            "JOIN FETCH p.curriculum WHERE p.vacante.idVacante = :id ORDER BY p.fechaPostulacion DESC",
            Postulacion.class).setParameter("id", idVacante).getResultList();
    }

    public List<Postulacion> findAllConDetalle() {
        return entityManager.createQuery(
            "SELECT p FROM Postulacion p JOIN FETCH p.candidato JOIN FETCH p.estado JOIN FETCH p.vacante " +
            "JOIN FETCH p.curriculum ORDER BY p.fechaPostulacion DESC", Postulacion.class).getResultList();
    }

    public Optional<Postulacion> findByCandidatoIdUsuarioAndVacanteIdVacante(Integer idCandidato, Integer idVacante) {
        return entityManager.createQuery(
            "SELECT p FROM Postulacion p WHERE p.candidato.idUsuario = :candidato AND p.vacante.idVacante = :vacante",
            Postulacion.class).setParameter("candidato", idCandidato).setParameter("vacante", idVacante)
            .getResultStream().findFirst();
    }

    public List<Postulacion> findByEstadoNombreIn(List<String> estados) {
        if (estados == null || estados.isEmpty()) return List.of();
        return entityManager.createQuery(
            "SELECT p FROM Postulacion p JOIN FETCH p.estado JOIN FETCH p.candidato JOIN FETCH p.vacante " +
            "JOIN FETCH p.curriculum WHERE p.estado.nombre IN :estados ORDER BY p.fechaPostulacion DESC",
            Postulacion.class).setParameter("estados", estados).getResultList();
    }

    public List<Postulacion> findByReclutadorCorreoAndEstadoNombreIn(
            String correoReclutador, List<String> estados) {
        if (correoReclutador == null || correoReclutador.isBlank()
                || estados == null || estados.isEmpty()) {
            return List.of();
        }
        return entityManager.createQuery(
            "SELECT p FROM Postulacion p JOIN FETCH p.estado JOIN FETCH p.candidato " +
            "JOIN FETCH p.vacante JOIN FETCH p.curriculum " +
            "WHERE LOWER(p.vacante.reclutador.correo) = LOWER(:correo) " +
            "AND p.estado.nombre IN :estados ORDER BY p.fechaPostulacion DESC",
            Postulacion.class)
            .setParameter("correo", correoReclutador)
            .setParameter("estados", estados)
            .getResultList();
    }
    public boolean existsCvForReclutador(Integer idCv, String correoReclutador) {
        Long total = entityManager.createQuery(
            "SELECT COUNT(p) FROM Postulacion p WHERE p.curriculum.idCurriculum = :cv AND LOWER(p.vacante.reclutador.correo) = LOWER(:correo)",
            Long.class).setParameter("cv", idCv).setParameter("correo", correoReclutador).getSingleResult();
        return total > 0;
    }

    public long countByEstadoNombre(String estado) {
        return entityManager.createQuery(
            "SELECT COUNT(p) FROM Postulacion p WHERE p.estado.nombre = :estado", Long.class)
            .setParameter("estado", estado).getSingleResult();
    }

    public long countByVacanteId(Integer idVacante) {
        return entityManager.createQuery(
            "SELECT COUNT(p) FROM Postulacion p WHERE p.vacante.idVacante = :id", Long.class)
            .setParameter("id", idVacante).getSingleResult();
    }
}
