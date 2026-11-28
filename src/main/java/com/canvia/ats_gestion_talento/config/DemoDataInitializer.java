package com.canvia.ats_gestion_talento.config;

import com.canvia.ats_gestion_talento.entity.PerfilCandidato;
import com.canvia.ats_gestion_talento.entity.Usuario;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@Profile("dev")
@ConditionalOnProperty(name = "app.seed-demo-users", havingValue = "true")
public class DemoDataInitializer implements CommandLineRunner {

  @PersistenceContext private EntityManager entityManager;

  private final PasswordEncoder passwordEncoder;

  public DemoDataInitializer(PasswordEncoder passwordEncoder) {
    this.passwordEncoder = passwordEncoder;
  }

  @Override
  @Transactional
  public void run(String... args) {

    Long total =
        entityManager.createQuery("SELECT COUNT(u) FROM Usuario u", Long.class).getSingleResult();

    if (total > 0) {
      System.out.println("Ya existen usuarios. No se crean cuentas demo.");
      return;
    }

    Usuario candidato =
        crearUsuario("Juan", "Candidato", "candidato@test.com", "Candidato123!", "CANDIDATO");

    entityManager.persist(candidato);

    PerfilCandidato perfil = new PerfilCandidato();
    perfil.setUsuario(candidato);
    perfil.setTelefono("999999999");
    perfil.setAniosExperiencia(0);

    entityManager.persist(perfil);

    Usuario reclutador =
        crearUsuario("Carlos", "Reclutador", "reclutador@test.com", "Reclutador123!", "RECLUTADOR");

    entityManager.persist(reclutador);

    System.out.println("Usuarios de prueba creados correctamente.");
  }

  private Usuario crearUsuario(
      String nombres, String apellidos, String correo, String password, String rol) {

    Usuario usuario = new Usuario();

    usuario.setNombres(nombres);
    usuario.setApellidos(apellidos);
    usuario.setCorreo(correo);
    usuario.setPasswordHash(passwordEncoder.encode(password));
    usuario.setRol(rol);
    usuario.setEstado("ACTIVO");

    return usuario;
  }
}
