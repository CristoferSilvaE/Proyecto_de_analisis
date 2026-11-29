package com.canvia.ats_gestion_talento.service;

import com.canvia.ats_gestion_talento.dao.PerfilCandidatoDAO;
import com.canvia.ats_gestion_talento.dao.UsuarioDAO;
import com.canvia.ats_gestion_talento.dto.RegistroCandidatoDto;
import com.canvia.ats_gestion_talento.entity.PerfilCandidato;
import com.canvia.ats_gestion_talento.entity.Usuario;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class UsuarioService {
    private final UsuarioDAO usuarioDAO;
    private final PerfilCandidatoDAO perfilCandidatoDAO;
    private final PasswordEncoder passwordEncoder;

    public Optional<Usuario> buscarPorCorreo(String correo) {
        return usuarioDAO.findByCorreo(correo);
    }

    public Optional<Usuario> buscarPorId(Integer id) {
        return usuarioDAO.findById(id);
    }

    public List<Usuario> listarPorRol(String rol) {
        return usuarioDAO.findByRol(rol);
    }

    @Transactional
    public Usuario registrarCandidato(RegistroCandidatoDto dto) {
        String correo = dto.getCorreo().trim().toLowerCase(Locale.ROOT);
        if (usuarioDAO.findByCorreo(correo).isPresent()) {
            throw new IllegalArgumentException("El correo ya está registrado.");
        }
        if (!dto.getPassword().equals(dto.getConfirmarPassword())) {
            throw new IllegalArgumentException("Las contraseñas no coinciden.");
        }

        Usuario usuario = new Usuario();
        usuario.setNombres(dto.getNombres().trim());
        usuario.setApellidos(dto.getApellidos().trim());
        usuario.setCorreo(correo);
        usuario.setPasswordHash(passwordEncoder.encode(dto.getPassword()));
        usuario.setRol("CANDIDATO");
        usuario.setEstado("ACTIVO");
        usuario = usuarioDAO.save(usuario);

        PerfilCandidato perfil = new PerfilCandidato();
        perfil.setUsuario(usuario);
        perfil.setTelefono("");
        perfil.setAniosExperiencia(0);
        perfilCandidatoDAO.save(perfil);
        return usuario;
    }

    @Transactional
    public Usuario actualizarPerfil(String correoActual, String nombres, String apellidos,
                                              String nuevoCorreo, String passwordActual) {
        Usuario usuario = usuarioDAO.findByCorreo(correoActual)
                .orElseThrow(() -> new IllegalArgumentException("No se encontró la cuenta."));
        if (!"CANDIDATO".equalsIgnoreCase(usuario.getRol()) && !"RECLUTADOR".equalsIgnoreCase(usuario.getRol())) {
            throw new IllegalArgumentException("Esta cuenta no tiene permiso para editar el perfil.");
        }
        if (passwordActual == null || !passwordEncoder.matches(passwordActual, usuario.getPasswordHash())) {
            throw new IllegalArgumentException("La contraseña actual no es correcta.");
        }

        String nombresLimpios = nombres == null ? "" : nombres.trim().replaceAll("\\s+", " ");
        String apellidosLimpios = apellidos == null ? "" : apellidos.trim().replaceAll("\\s+", " ");
        String correoLimpio = nuevoCorreo == null ? "" : nuevoCorreo.trim().toLowerCase(Locale.ROOT);

        if (nombresLimpios.length() < 2 || nombresLimpios.length() > 80
                || !nombresLimpios.matches("[\\p{L}][\\p{L} .'-]*")) {
            throw new IllegalArgumentException("Ingresa nombres válidos (2 a 80 caracteres).");
        }
        if (apellidosLimpios.length() < 2 || apellidosLimpios.length() > 80
                || !apellidosLimpios.matches("[\\p{L}][\\p{L} .'-]*")) {
            throw new IllegalArgumentException("Ingresa apellidos válidos (2 a 80 caracteres).");
        }
        if (correoLimpio.length() > 150
                || !correoLimpio.matches("^[A-Za-z0-9.!#$%&'*+/=?^_\u0060{|}~-]+@[A-Za-z0-9](?:[A-Za-z0-9-]*[A-Za-z0-9])?(?:\\.[A-Za-z0-9](?:[A-Za-z0-9-]*[A-Za-z0-9])?)+$")) {
            throw new IllegalArgumentException("Ingresa una dirección de correo válida.");
        }

        usuarioDAO.findByCorreo(correoLimpio)
                .filter(otro -> !otro.getIdUsuario().equals(usuario.getIdUsuario()))
                .ifPresent(otro -> { throw new IllegalArgumentException("Ese correo ya está registrado en otra cuenta."); });

        usuario.setNombres(nombresLimpios);
        usuario.setApellidos(apellidosLimpios);
        usuario.setCorreo(correoLimpio);
        return usuarioDAO.save(usuario);
    }

    @Transactional
    public void cambiarPassword(String correo, String actual, String nueva, String confirmar) {
        Usuario usuario = usuarioDAO.findByCorreo(correo)
                .orElseThrow(() -> new IllegalArgumentException("No se encontró la cuenta."));
        if (actual == null || !passwordEncoder.matches(actual, usuario.getPasswordHash())) {
            throw new IllegalArgumentException("La contraseña actual no es correcta.");
        }
        if (nueva == null || nueva.length() < 8 || nueva.length() > 72) {
            throw new IllegalArgumentException("La nueva contraseña debe tener entre 8 y 72 caracteres.");
        }
        if (!nueva.equals(confirmar)) {
            throw new IllegalArgumentException("La confirmación no coincide con la nueva contraseña.");
        }
        if (passwordEncoder.matches(nueva, usuario.getPasswordHash())) {
            throw new IllegalArgumentException("La nueva contraseña debe ser diferente a la actual.");
        }
        usuario.setPasswordHash(passwordEncoder.encode(nueva));
        usuarioDAO.save(usuario);
    }
}
