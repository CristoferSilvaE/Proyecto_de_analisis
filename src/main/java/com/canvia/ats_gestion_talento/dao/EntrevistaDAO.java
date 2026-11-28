package com.canvia.ats_gestion_talento.dao;

import com.canvia.ats_gestion_talento.entity.Entrevista;
import java.util.List;
import org.springframework.stereotype.Repository;

@Repository
public class EntrevistaDAO extends BaseDAO<Entrevista> {
    public EntrevistaDAO() { super(Entrevista.class); }

    public List<Entrevista> findByPostulacionIdPostulacion(Integer idPostulacion) {
        return entityManager.createQuery(
            "SELECT e FROM Entrevista e JOIN FETCH e.postulacion p JOIN FETCH p.candidato " +
            "JOIN FETCH p.vacante WHERE p.idPostulacion = :id ORDER BY e.fechaHora ASC",
            Entrevista.class).setParameter("id", idPostulacion).getResultList();
    }

    public List<Entrevista> findAllConDetalle() {
        return entityManager.createQuery(
            "SELECT e FROM Entrevista e JOIN FETCH e.postulacion p JOIN FETCH p.candidato " +
            "JOIN FETCH p.vacante JOIN FETCH p.estado ORDER BY e.fechaHora ASC",
            Entrevista.class).getResultList();
    }

    public List<Entrevista> findAllConDetallePorReclutador(String correo) {
        return entityManager.createQuery(
            "SELECT e FROM Entrevista e JOIN FETCH e.postulacion p JOIN FETCH p.candidato " +
            "JOIN FETCH p.vacante JOIN FETCH p.estado WHERE e.reclutador.correo = :correo ORDER BY e.fechaHora ASC",
            Entrevista.class).setParameter("correo", correo).getResultList();
    }

    public List<Entrevista> findByCandidato(Integer idCandidato) {
        return entityManager.createQuery(
            "SELECT e FROM Entrevista e JOIN FETCH e.postulacion p JOIN FETCH p.vacante " +
            "WHERE p.candidato.idUsuario = :id ORDER BY e.fechaHora ASC", Entrevista.class)
            .setParameter("id", idCandidato).getResultList();
    }

    public long countActivas() {
        return entityManager.createQuery(
            "SELECT COUNT(e) FROM Entrevista e WHERE e.estado IN ('PROGRAMADA','REPROGRAMADA')", Long.class)
            .getSingleResult();
    }
}
