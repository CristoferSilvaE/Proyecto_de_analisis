package com.canvia.ats_gestion_talento.controller;

import com.canvia.ats_gestion_talento.dto.RegistroCandidatoDto;
import com.canvia.ats_gestion_talento.service.UsuarioService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequiredArgsConstructor
public class AuthController {

    private final UsuarioService usuarioService;

    @Value("\${app.demo-credentials-visible:false}")
    private boolean mostrarCredencialesDemo;
    @Value("\${app.demo.candidate-email:}")
    private String correoCandidato;
    @Value("\${app.demo.candidate-password:}")
    private String passwordCandidato;
    @Value("\${app.demo.recruiter-email:}")
    private String correoReclutador;
    @Value("\${app.demo.recruiter-password:}")
    private String passwordReclutador;

    @GetMapping("/")
    public String inicio() {
        return "redirect:/login";
    }

    @GetMapping("/login")
    public String mostrarLogin(Model model, CsrfToken csrfToken) {
        csrfToken.getToken();
        boolean datosDisponibles = mostrarCredencialesDemo
                && !correoCandidato.isBlank() && !passwordCandidato.isBlank()
                && !correoReclutador.isBlank() && !passwordReclutador.isBlank();
        model.addAttribute("mostrarCredencialesDemo", datosDisponibles);
        if (datosDisponibles) {
            model.addAttribute("demoCandidatoCorreo", correoCandidato);
            model.addAttribute("demoCandidatoPassword", passwordCandidato);
            model.addAttribute("demoReclutadorCorreo", correoReclutador);
            model.addAttribute("demoReclutadorPassword", passwordReclutador);
        }
        return "auth/login";
    }

    @GetMapping("/registro")
    public String mostrarRegistro(Model model) {
        model.addAttribute("registroDto", new RegistroCandidatoDto());
        return "auth/registro";
    }

    @PostMapping("/registro")
    public String registrar(@Valid @ModelAttribute("registroDto") RegistroCandidatoDto dto,
                            BindingResult result, Model model, RedirectAttributes redirect) {
        if (result.hasErrors()) {
            return "auth/registro";
        }
        try {
            usuarioService.registrarCandidato(dto);
            redirect.addFlashAttribute("registroExitoso", "Cuenta creada. Ya puedes iniciar sesión.");
            return "redirect:/login";
        } catch (IllegalArgumentException e) {
            model.addAttribute("errorRegistro", e.getMessage());
            return "auth/registro";
        }
    }
}
