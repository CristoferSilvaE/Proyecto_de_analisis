package com.canvia.ats_gestion_talento.controller;

import com.canvia.ats_gestion_talento.entity.Usuario;
import com.canvia.ats_gestion_talento.service.UsuarioService;
import java.security.Principal;
import java.util.Map;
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
