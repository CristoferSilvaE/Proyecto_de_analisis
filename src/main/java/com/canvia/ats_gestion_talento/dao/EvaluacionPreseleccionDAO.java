package com.canvia.ats_gestion_talento.dao;

import com.canvia.ats_gestion_talento.entity.EvaluacionPreseleccion;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Repository;

@Repository
public class EvaluacionPreseleccionDAO extends BaseDAO<EvaluacionPreseleccion> {
    public EvaluacionPreseleccionDAO() { super(EvaluacionPreseleccion.class); }

    public Optional<EvaluacionPreseleccion> findByPostulacionIdPostulacion(Integer idPostulacion) {
        return entityManager.createQuery(
            "SELECT e FROM EvaluacionPreseleccion e WHERE e.postulacion.idPostulacion = :id",
            EvaluacionPreseleccion.class).setParameter("id", idPostulacion).getResultStream().findFirst();
    }

    public Optional<EvaluacionPreseleccion> findByPostulacionIdPostulacionAndReclutadorCorreo(
            Integer idPostulacion, String correoReclutador) {
        return entityManager.createQuery(
            "SELECT e FROM EvaluacionPreseleccion e " +
            "JOIN FETCH e.postulacion p JOIN FETCH p.candidato JOIN FETCH p.vacante " +
            "JOIN FETCH p.curriculum " +
            "WHERE p.idPostulacion = :id " +
            "AND LOWER(p.vacante.reclutador.correo) = LOWER(:correo)",
            EvaluacionPreseleccion.class)
            .setParameter("id", idPostulacion)
            .setParameter("correo", correoReclutador)
            .getResultStream()
            .findFirst();
    }

    public List<Integer> findPostulacionIdsEvaluadasByCandidato(Integer idCandidato) {
        return entityManager.createQuery(
            "SELECT e.postulacion.idPostulacion FROM EvaluacionPreseleccion e " +
            "WHERE e.postulacion.candidato.idUsuario = :id",
            Integer.class)
            .setParameter("id", idCandidato)
            .getResultList();
    }

    public List<Integer> findPostulacionIdsEvaluadasByReclutadorCorreo(String correoReclutador) {
        return entityManager.createQuery(
            "SELECT e.postulacion.idPostulacion FROM EvaluacionPreseleccion e " +
            "WHERE LOWER(e.postulacion.vacante.reclutador.correo) = LOWER(:correo)",
            Integer.class)
            .setParameter("correo", correoReclutador)
            .getResultList();
    }
    public List<EvaluacionPreseleccion> findTopEvaluaciones(int limite) {
        return entityManager.createQuery(
            "SELECT e FROM EvaluacionPreseleccion e JOIN FETCH e.postulacion p JOIN FETCH p.candidato " +
            "JOIN FETCH p.vacante ORDER BY e.puntajeTotal DESC, e.fechaEvaluacion DESC",
            EvaluacionPreseleccion.class).setMaxResults(limite).getResultList();
    }
}
