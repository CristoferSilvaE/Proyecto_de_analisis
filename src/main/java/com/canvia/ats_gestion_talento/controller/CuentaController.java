package com.canvia.ats_gestion_talento.controller;

import com.canvia.ats_gestion_talento.entity.Usuario;
import com.canvia.ats_gestion_talento.service.UsuarioService;
import java.security.Principal;
import java.util.Map;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;

@Controller
@RequestMapping("/cuenta")
@RequiredArgsConstructor
public class CuentaController {
    private final UsuarioService usuarioService;

    /**
     * Compatibilidad con enlaces antiguos: la seguridad ya se gestiona desde el modal de cuenta.
     */
    @GetMapping("/seguridad")
    public String seguridad(Principal principal) {
        String rol = usuarioService.buscarPorCorreo(principal.getName())
            .map(Usuario::getRol).orElse("");
        return "redirect:" + ("CANDIDATO".equalsIgnoreCase(rol)
            ? "/candidato/vacantes" : "/reclutador/dashboard");
    }


    @PostMapping("/perfil")
    public String actualizarPerfil(@RequestParam("nombres") String nombres,
                                   @RequestParam("apellidos") String apellidos,
                                   @RequestParam("correo") String correo,
                                   @RequestParam("passwordActual") String passwordActual,
                                   Authentication authentication,
                                   HttpServletRequest request,
                                   HttpServletResponse response,
                                   RedirectAttributes redirect) {
        try {
            Usuario actualizado = usuarioService.actualizarPerfil(
                authentication.getName(), nombres, apellidos, correo, passwordActual);
            var nuevaAutenticacion = UsernamePasswordAuthenticationToken.authenticated(
                actualizado.getCorreo(), null, authentication.getAuthorities());
            SecurityContext contexto = SecurityContextHolder.createEmptyContext();
            contexto.setAuthentication(nuevaAutenticacion);
            SecurityContextHolder.setContext(contexto);
            new HttpSessionSecurityContextRepository().saveContext(contexto, request, response);
            redirect.addFlashAttribute("perfilExito", "Tus datos se actualizaron correctamente.");
        } catch (IllegalArgumentException e) {
            redirect.addFlashAttribute("perfilError", e.getMessage());
        }
        boolean esReclutador = authentication.getAuthorities().stream()
            .anyMatch(a -> "ROLE_RECLUTADOR".equals(a.getAuthority()));
        return "redirect:" + (esReclutador ? "/reclutador/dashboard" : "/candidato/vacantes");
    }

    @PostMapping(value = "/password", produces = MediaType.APPLICATION_JSON_VALUE)
    @ResponseBody
    public ResponseEntity<Map<String, Object>> cambiarPassword(@RequestParam("actual") String actual,
                                                               @RequestParam("nueva") String nueva,
                                                               @RequestParam("confirmar") String confirmar,
                                                               Principal principal) {
        try {
            usuarioService.cambiarPassword(principal.getName(), actual, nueva, confirmar);
            return ResponseEntity.ok(Map.of(
                "ok", true,
                "mensaje", "Tu contraseña se actualizó correctamente."
            ));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(Map.of(
                "ok", false,
                "mensaje", e.getMessage()
            ));
        }
    }
}
