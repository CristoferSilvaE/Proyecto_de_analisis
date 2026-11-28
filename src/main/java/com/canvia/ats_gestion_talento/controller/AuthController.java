package com.canvia.ats_gestion_talento.controller;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class AuthController {

  @Value("${app.demo-credentials-visible:false}")
  private boolean mostrarCredencialesDemo;

  @Value("${app.demo.candidate-email:}")
  private String correoCandidato;

  @Value("${app.demo.candidate-password:}")
  private String passwordCandidato;

  @Value("${app.demo.recruiter-email:}")
  private String correoReclutador;

  @Value("${app.demo.recruiter-password:}")
  private String passwordReclutador;

  @GetMapping("/")
  public String inicio() {
    return "redirect:/login";
  }

  @GetMapping("/login")
  public String mostrarLogin(Model model, CsrfToken csrfToken) {

    csrfToken.getToken();
    boolean datosDisponibles =
        mostrarCredencialesDemo
            && !correoCandidato.isBlank()
            && !passwordCandidato.isBlank()
            && !correoReclutador.isBlank()
            && !passwordReclutador.isBlank();

    model.addAttribute("mostrarCredencialesDemo", datosDisponibles);

    if (datosDisponibles) {
      model.addAttribute("demoCandidatoCorreo", correoCandidato);
      model.addAttribute("demoCandidatoPassword", passwordCandidato);
      model.addAttribute("demoReclutadorCorreo", correoReclutador);
      model.addAttribute("demoReclutadorPassword", passwordReclutador);
    }

    return "auth/login";
  }
}
