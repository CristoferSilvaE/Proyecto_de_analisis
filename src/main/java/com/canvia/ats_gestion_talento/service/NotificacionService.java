package com.canvia.ats_gestion_talento.service;

import com.canvia.ats_gestion_talento.dao.NotificacionDAO;
import com.canvia.ats_gestion_talento.dao.UsuarioDAO;
import com.canvia.ats_gestion_talento.entity.Notificacion;
import com.canvia.ats_gestion_talento.entity.Postulacion;
import com.canvia.ats_gestion_talento.entity.Usuario;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class NotificacionService {
    private final NotificacionDAO notificacionDAO;
    private final UsuarioDAO usuarioDAO;
    private final CorreoService correoService;

    @Transactional
    public void registrarYEnviarNotificacion(Usuario usuario, Postulacion postulacion,
                                             String tipo, String asunto, String mensaje) {
        Notificacion notificacion = new Notificacion();
        notificacion.setUsuario(usuario);
        notificacion.setPostulacion(postulacion);
        notificacion.setTipo(tipo);
        notificacion.setAsunto(asunto);
        notificacion.setMensaje(mensaje);
        notificacion.setCanal("CORREO");
        boolean enviado = correoService.enviarCorreoSimple(usuario.getCorreo(), asunto, mensaje);
        notificacion.setEstadoEnvio(enviado ? "ENVIADA" : "ERROR");
        notificacionDAO.save(notificacion);
    }

    @Transactional
    public void registrarNotificacionSistema(Usuario usuario, Postulacion postulacion,
                                             String tipo, String asunto, String mensaje) {
        if (usuario == null) {
            return;
        }
        Notificacion notificacion = new Notificacion();
        notificacion.setUsuario(usuario);
        notificacion.setPostulacion(postulacion);
        notificacion.setTipo(tipo);
        notificacion.setAsunto(asunto);
        notificacion.setMensaje(mensaje);
        // Los avisos internos se muestran en el portal; se usan los valores de canal/estado
        // compatibles con el catálogo de notificaciones de la aplicación.
        notificacion.setCanal("SISTEMA");
        notificacion.setEstadoEnvio("ENVIADA");
        notificacionDAO.save(notificacion);
    }

    @Transactional(readOnly = true)
    public List<Notificacion> listarPorCorreo(String correo) {
        Usuario usuario = usuarioDAO.findByCorreo(correo)
            .orElseThrow(() -> new IllegalArgumentException("Usuario no encontrado."));
        return notificacionDAO.findByUsuarioIdUsuarioOrderByFechaEnvioDesc(usuario.getIdUsuario());
    }
}
