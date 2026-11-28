package com.canvia.ats_gestion_talento.dao;

import com.canvia.ats_gestion_talento.entity.Vacante;
import jakarta.persistence.PersistenceContext;
import jakarta.persistence.EntityManager;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Repository;

@Repository
public class VacanteDAO {
    @PersistenceContext private EntityManager entityManager;

    public List<Vacante> listarTodas() {
        return entityManager.createQuery(
            "SELECT v FROM Vacante v JOIN FETCH v.reclutador ORDER BY v.fechaRegistro DESC", Vacante.class)
            .getResultList();
    }

    public List<Vacante> buscarPorEstado(String estado) {
        return entityManager.createQuery(
            "SELECT v FROM Vacante v JOIN FETCH v.reclutador WHERE v.estado = :estado ORDER BY v.fechaPublicacion DESC",
            Vacante.class).setParameter("estado", estado).getResultList();
    }

    public Optional<Vacante> buscarPorId(Integer id) {
        return Optional.ofNullable(entityManager.find(Vacante.class, id));
    }

    public Vacante guardar(Vacante vacante) {
        if (vacante.getIdVacante() == null) {
            entityManager.persist(vacante);
            return vacante;
        }
        return entityManager.merge(vacante);
    }
}
