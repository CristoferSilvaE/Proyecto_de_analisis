package com.canvia.ats_gestion_talento.controller;

import com.canvia.ats_gestion_talento.service.UsuarioService;
import java.security.Principal;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/cuenta")
@RequiredArgsConstructor
public class CuentaController {
    private final UsuarioService usuarioService;

    @GetMapping("/seguridad")
    public String seguridad() {
        return "cuenta/seguridad";
    }

    @PostMapping("/password")
    public String cambiarPassword(@RequestParam String actual,
                                  @RequestParam String nueva,
                                  @RequestParam String confirmar,
                                  Principal principal,
                                  RedirectAttributes redirect) {
        try {
            usuarioService.cambiarPassword(principal.getName(), actual, nueva, confirmar);
            redirect.addFlashAttribute("exito", "Contraseña actualizada correctamente.");
        } catch (IllegalArgumentException e) {
            redirect.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/cuenta/seguridad";
    }
}
