package com.canvia.ats_gestion_talento.config;

import com.canvia.ats_gestion_talento.entity.Notificacion;
import com.canvia.ats_gestion_talento.entity.Usuario;
import com.canvia.ats_gestion_talento.service.NotificacionService;
import com.canvia.ats_gestion_talento.service.UsuarioService;
import java.security.Principal;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

@ControllerAdvice
@RequiredArgsConstructor
public class GlobalModelAdvice {
    private final UsuarioService usuarioService;
    private final NotificacionService notificacionService;

    @ModelAttribute("usuarioActual")
    public Usuario usuarioActual(Principal principal) {
        if (principal == null) {
            return null;
        }
        return usuarioService.buscarPorCorreo(principal.getName()).orElse(null);
    }

    @ModelAttribute
    public void agregarNotificacionesGlobales(Model model, Principal principal) {
        if (principal == null) {
            model.addAttribute("notificacionesRecientes", List.of());
            model.addAttribute("cantidadNotificaciones", 0);
            return;
        }

        try {
            List<Notificacion> notificaciones = notificacionService.listarPorCorreo(principal.getName());
            model.addAttribute("cantidadNotificaciones", notificaciones.size());
            model.addAttribute("notificacionesRecientes", notificaciones.stream().limit(5).toList());
        } catch (IllegalArgumentException ex) {
            model.addAttribute("notificacionesRecientes", List.of());
            model.addAttribute("cantidadNotificaciones", 0);
        }
    }
}
