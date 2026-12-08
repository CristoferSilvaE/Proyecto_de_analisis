package com.canvia.ats_gestion_talento.config;

import com.canvia.ats_gestion_talento.entity.*;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@Profile({"dev", "prod"})
@ConditionalOnProperty(name = "app.seed-demo-users", havingValue = "true")
public class DemoDataInitializer implements CommandLineRunner {

    @PersistenceContext private EntityManager entityManager;
    private final PasswordEncoder passwordEncoder;

    private static final String[][] VACANTES = {
        {"Desarrollador Java Junior - Prueba ATS", "Desarrollo Backend", "Java, Spring Boot, SQL, REST API"},
        {"Analista QA Automation - Prueba ATS", "QA", "QA, Selenium, Java, Testing, JUnit"},
        {"Ingeniero Cloud Junior - Prueba ATS", "Cloud", "AWS, Docker, Linux, CI CD, Cloud"},
        {"Desarrollador Backend Python - Prueba ATS", "Desarrollo Backend", "Python, Django, PostgreSQL, REST API"},
        {"Analista DevOps - Prueba ATS", "Cloud", "Docker, Kubernetes, AWS, Linux, CI CD"}
    };

    public DemoDataInitializer(PasswordEncoder passwordEncoder) {
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    @Transactional
    public void run(String... args) {
        Usuario reclutador = obtenerOCrearUsuario("Carlos", "Reclutador", "reclutador@test.com",
                "Reclutador123!", "RECLUTADOR");
        obtenerOCrearUsuario("Juan", "Candidato", "candidato@test.com", "Candidato123!", "CANDIDATO");
        obtenerOCrearUsuario("Ana", "QA", "qa.java@test.com", "Candidato123!", "CANDIDATO");
        obtenerOCrearUsuario("Luis", "Cloud", "dev.cloud@test.com", "Candidato123!", "CANDIDATO");

        List<Usuario> candidatos = entityManager.createQuery(
                "SELECT u FROM Usuario u WHERE u.rol = 'CANDIDATO' AND u.estado = 'ACTIVO' " +
                "AND LOWER(u.correo) IN ('candidato@test.com', 'qa.java@test.com', 'dev.cloud@test.com') " +
                "ORDER BY u.idUsuario",
                Usuario.class).setMaxResults(3).getResultList();
        for (Usuario candidato : candidatos) asegurarPerfil(candidato);

        List<Vacante> vacantes = entityManager.createQuery(
                "SELECT v FROM Vacante v WHERE v.reclutador.idUsuario = :id ORDER BY v.idVacante",
                Vacante.class).setParameter("id", reclutador.getIdUsuario()).getResultList();

        for (String[] datos : VACANTES) {
            if (vacantes.size() >= 5) break;
            Vacante vacante = new Vacante();
            vacante.setReclutador(reclutador);
            vacante.setTitulo(datos[0]);
            vacante.setDescripcion("Oportunidad de prueba para evaluar competencias técnicas mediante el motor ATS. Requisitos: " + datos[2] + ".");
            vacante.setArea(datos[1]);
            vacante.setUbicacion("Lima");
            vacante.setModalidad(vacantes.size() % 2 == 0 ? "Remoto" : "Híbrido");
            vacante.setEstado("PUBLICADA");
            vacante.setFechaPublicacion(java.time.LocalDate.now());
            vacante.setFechaCierre(java.time.LocalDate.now().plusDays(14));
            entityManager.persist(vacante);
            entityManager.flush();
            crearCriterios(vacante, datos[2]);
            vacantes.add(vacante);
        }

        // Renovar fechas de cierre de vacantes de demostración.
        java.time.LocalDate fechaMinima = java.time.LocalDate.now().plusDays(7);
        java.time.LocalDate nuevaFechaCierre = java.time.LocalDate.now().plusDays(14);

        for (Vacante vacante : vacantes) {
            if (vacante.getTitulo() != null
                    && vacante.getTitulo().contains("Prueba ATS")
                    && (vacante.getFechaCierre() == null
                        || vacante.getFechaCierre().isBefore(fechaMinima))) {

                vacante.setFechaCierre(nuevaFechaCierre);
            }
        }

        for (Vacante vacante : vacantes) {
            Long criterios = entityManager.createQuery(
                    "SELECT COUNT(c) FROM CriterioVacante c WHERE c.vacante.idVacante = :id", Long.class)
                    .setParameter("id", vacante.getIdVacante()).getSingleResult();
            if (criterios == 0) crearCriterios(vacante, "Java, Spring Boot, SQL, REST API");
        }

        long total = entityManager.createQuery(
                "SELECT COUNT(p) FROM Postulacion p WHERE p.vacante.reclutador.idUsuario = :id", Long.class)
                .setParameter("id", reclutador.getIdUsuario()).getSingleResult();

        EstadoPostulacion recibida = obtenerOCrearEstadoRecibida();

        outer:
        for (Usuario candidato : candidatos) {
            for (Vacante vacante : vacantes) {
                if (total >= 10) break outer;
                Long duplicada = entityManager.createQuery(
                        "SELECT COUNT(p) FROM Postulacion p WHERE p.candidato.idUsuario = :c AND p.vacante.idVacante = :v",
                        Long.class).setParameter("c", candidato.getIdUsuario())
                        .setParameter("v", vacante.getIdVacante()).getSingleResult();
                if (duplicada > 0) continue;

                String textoCv = candidato.getNombres() + " " + candidato.getApellidos()
                        + "\nPerfil profesional de demostración para pruebas ATS."
                        + "\nExperiencia y conocimientos: " + criteriosDe(vacante) + ".";
                CurriculumVitae cv = new CurriculumVitae();
                cv.setCandidato(candidato);
                cv.setNombreArchivo("CV_" + candidato.getNombres() + "_" + vacante.getIdVacante() + ".pdf");
                Path rutaDemo = generarPdf(textoCv, vacante.getTitulo());
                try {
                    cv.setContenidoPdf(Files.readAllBytes(rutaDemo));
                } catch (IOException e) {
                    throw new IllegalStateException("No se pudo leer el CV demo.", e);
                } finally {
                    try { Files.deleteIfExists(rutaDemo); } catch (IOException ignored) { }
                }
                cv.setArchivoUrl("db://demo-" + UUID.randomUUID() + ".pdf");
                entityManager.persist(cv);
                entityManager.flush();

                Postulacion postulacion = new Postulacion();
                postulacion.setCandidato(candidato);
                postulacion.setVacante(vacante);
                postulacion.setCurriculum(cv);
                postulacion.setEstado(recibida);
                entityManager.persist(postulacion);
                total++;
            }
        }
        recuperarCvsDemoFaltantes(reclutador);
        System.out.println("DemoDataInitializer: datos de prueba verificados. Postulaciones del reclutador: " + total);
    }

    /**
     * Regenera únicamente los PDF generados por el seed que ya no están en
     * uploads/cvs del proyecto actual. No modifica los CV cargados por usuarios.
     * También corrige rutas antiguas de otras copias del proyecto y de Docker.
     */
    private void recuperarCvsDemoFaltantes(Usuario reclutador) {
        List<Postulacion> postulaciones = entityManager.createQuery(
                "SELECT p FROM Postulacion p JOIN FETCH p.curriculum "
                        + "JOIN FETCH p.candidato JOIN FETCH p.vacante v "
                        + "WHERE v.reclutador.idUsuario = :id",
                Postulacion.class)
                .setParameter("id", reclutador.getIdUsuario())
                .getResultList();
        int reparados = 0;
        for (Postulacion postulacion : postulaciones) {
            CurriculumVitae cv = postulacion.getCurriculum();
            String rutaGuardada = cv.getArchivoUrl();
            if (rutaGuardada == null || rutaGuardada.isBlank()) continue;
            String normalizada = rutaGuardada.replace('\\', '/');
            String archivoFisico = normalizada.substring(normalizada.lastIndexOf('/') + 1);
            if (!archivoFisico.startsWith("demo-") || !archivoFisico.toLowerCase(Locale.ROOT).endsWith(".pdf")) continue;
            if (cv.getContenidoPdf() != null && cv.getContenidoPdf().length > 0) continue;

            byte[] contenido = null;
            if (archivoFisico.startsWith("demo-v2-")) {
                try {
                    Path ruta = Path.of(rutaGuardada);
                    if (Files.isRegularFile(ruta)) contenido = Files.readAllBytes(ruta);
                } catch (IOException | RuntimeException ignored) { /* Ruta en otra maquina. */ }
            }
            if (contenido == null || contenido.length == 0) {
                Usuario candidato = postulacion.getCandidato();
                String texto = candidato.getNombres() + " " + candidato.getApellidos()
                        + "\nPerfil profesional de demostración para pruebas ATS."
                        + "\nExperiencia y conocimientos: " + criteriosDe(postulacion.getVacante()) + ".";
                Path generado = generarPdf(texto, postulacion.getVacante().getTitulo());
                try {
                    contenido = Files.readAllBytes(generado);
                } catch (IOException e) {
                    throw new IllegalStateException("No se pudo leer el CV demo generado.", e);
                } finally {
                    try { Files.deleteIfExists(generado); } catch (IOException ignored) { }
                }
            }
            cv.setContenidoPdf(contenido);
            cv.setArchivoUrl("db://demo-" + UUID.randomUUID() + ".pdf");
            reparados++;
        }
        if (reparados > 0) {
            System.out.println("DemoDataInitializer: CV de demostración migrados a BD: " + reparados);
        }
    }
    /**
     * Garantiza el estado base requerido por las postulaciones de demostración.
     * Es idempotente: no duplica el registro si ya existe.
     */
    private EstadoPostulacion obtenerOCrearEstadoRecibida() {
        EstadoPostulacion estado = entityManager.createQuery(
                "SELECT e FROM EstadoPostulacion e WHERE UPPER(e.nombre) = 'RECIBIDA'",
                EstadoPostulacion.class)
                .getResultStream()
                .findFirst()
                .orElse(null);

        if (estado != null) return estado;

        estado = new EstadoPostulacion();
        estado.setNombre("RECIBIDA");
        estado.setDescripcion("Postulación recibida y pendiente de evaluación.");
        entityManager.persist(estado);
        entityManager.flush();
        System.out.println("DemoDataInitializer: se creó el estado inicial RECIBIDA.");
        return estado;
    }

    private Usuario obtenerOCrearUsuario(String nombres, String apellidos, String correo, String clave, String rol) {
        Usuario usuario = entityManager.createQuery(
                "SELECT u FROM Usuario u WHERE LOWER(u.correo) = LOWER(:correo)", Usuario.class)
                .setParameter("correo", correo).getResultStream().findFirst().orElse(null);
        if (usuario != null) return usuario;
        usuario = new Usuario();
        usuario.setNombres(nombres);
        usuario.setApellidos(apellidos);
        usuario.setCorreo(correo);
        usuario.setPasswordHash(passwordEncoder.encode(clave));
        usuario.setRol(rol);
        usuario.setEstado("ACTIVO");
        entityManager.persist(usuario);
        entityManager.flush();
        return usuario;
    }

    private void asegurarPerfil(Usuario candidato) {
        PerfilCandidato perfil = entityManager.find(PerfilCandidato.class, candidato.getIdUsuario());
        if (perfil != null) return;
        perfil = new PerfilCandidato();
        perfil.setUsuario(candidato);
        perfil.setTelefono("999999999");
        perfil.setAniosExperiencia(1);
        entityManager.persist(perfil);
    }

    private void crearCriterios(Vacante vacante, String texto) {
        String[] elementos = texto.split(",");
        BigDecimal peso = new BigDecimal("100.00").divide(BigDecimal.valueOf(elementos.length), 2, java.math.RoundingMode.DOWN);
        BigDecimal asignado = BigDecimal.ZERO;
        for (int i = 0; i < elementos.length; i++) {
            CriterioVacante criterio = new CriterioVacante();
            criterio.setVacante(vacante);
            criterio.setNombre(elementos[i].trim());
            criterio.setDescripcion("Competencia para evaluación ATS");
            criterio.setObligatorio(false);
            BigDecimal actual = i == elementos.length - 1 ? new BigDecimal("100.00").subtract(asignado) : peso;
            criterio.setPeso(actual);
            asignado = asignado.add(actual);
            entityManager.persist(criterio);
        }
    }

    private String criteriosDe(Vacante vacante) {
        return entityManager.createQuery(
                "SELECT c.nombre FROM CriterioVacante c WHERE c.vacante.idVacante = :id", String.class)
                .setParameter("id", vacante.getIdVacante()).getResultList().stream()
                .reduce((a, b) -> a + ", " + b).orElse("Java, SQL, REST API");
    }

    private Path generarPdf(String texto, String tituloVacante) {
        return DemoCvPdfGenerator.generar(texto, tituloVacante);
    }
}
