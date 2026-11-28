package com.canvia.ats_gestion_talento.dao;

import com.canvia.ats_gestion_talento.entity.Usuario;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import org.springframework.stereotype.Repository;

@Repository
public class UsuarioDAO extends BaseDAO<Usuario> {

    public UsuarioDAO() {
        super(Usuario.class);
    }

    public Optional<Usuario> findByCorreo(String correo) {
        if (correo == null) return Optional.empty();
        return entityManager.createQuery(
                "SELECT u FROM Usuario u WHERE LOWER(u.correo) = :correo", Usuario.class)
            .setParameter("correo", correo.trim().toLowerCase(Locale.ROOT))
            .getResultStream().findFirst();
    }

    public List<Usuario> findByRol(String rol) {
        return entityManager.createQuery(
                "SELECT u FROM Usuario u WHERE u.rol = :rol ORDER BY u.fechaRegistro DESC", Usuario.class)
            .setParameter("rol", rol).getResultList();
    }
}
