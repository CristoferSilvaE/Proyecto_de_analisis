package com.canvia.ats_gestion_talento.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;

@Slf4j
@Service
@RequiredArgsConstructor
public class CorreoService {
    private final JavaMailSender mailSender;

    @Value("${BREVO_API_KEY:}")
    private String brevoApiKey;

    @Value("${BREVO_SENDER_EMAIL:}")
    private String brevoSender;

    public boolean enviarCorreoSimple(String destinatario, String asunto, String mensaje) {
        if (brevoApiKey != null && !brevoApiKey.isBlank()) {
            return enviarPorBrevo(destinatario, asunto, mensaje);
        }
        try {
            SimpleMailMessage correo = new SimpleMailMessage();
            correo.setTo(destinatario);
            correo.setSubject(asunto);
            correo.setText(mensaje);
            mailSender.send(correo);
            log.info("Correo SMTP aceptado para {}", destinatario);
            return true;
        } catch (Exception ex) {
            log.error("No se pudo enviar el correo SMTP a {}: {}", destinatario, ex.getMessage());
            return false;
        }
    }

    private boolean enviarPorBrevo(String destinatario, String asunto, String mensaje) {
        if (brevoSender == null || brevoSender.isBlank()) {
            log.error("BREVO_SENDER_EMAIL no configurado");
            return false;
        }
        String cuerpo = "{\"sender\":{\"name\":\"Canvia ATS\",\"email\":" + json(brevoSender)
            + "},\"to\":[{\"email\":" + json(destinatario) + "}],\"subject\":"
            + json(asunto) + ",\"textContent\":" + json(mensaje) + "}";
        try {
            HttpClient cliente = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build();
            HttpRequest solicitud = HttpRequest.newBuilder(URI.create("https://api.brevo.com/v3/smtp/email"))
                .timeout(Duration.ofSeconds(15))
                .header("accept", "application/json")
                .header("api-key", brevoApiKey)
                .header("content-type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(cuerpo))
                .build();
            HttpResponse<String> respuesta = cliente.send(solicitud, HttpResponse.BodyHandlers.ofString());
            if (respuesta.statusCode() >= 200 && respuesta.statusCode() < 300) {
                log.info("Correo aceptado por Brevo para {}", destinatario);
                return true;
            }
            log.error("Brevo rechazo el correo: HTTP {}", respuesta.statusCode());
            return false;
        } catch (Exception ex) {
            log.error("Error al usar Brevo: {}", ex.getMessage());
            return false;
        }
    }

    private static String json(String valor) {
        StringBuilder s = new StringBuilder("\"");
        for (int i = 0; i < valor.length(); i++) {
            char c = valor.charAt(i);
            switch (c) {
                case '"' -> s.append("\\\"");
                case '\\' -> s.append("\\\\");
                case '\n' -> s.append("\\n");
                case '\r' -> s.append("\\r");
                case '\t' -> s.append("\\t");
                default -> {
                    if (c < 32) s.append(String.format("\\u%04x", (int) c));
                    else s.append(c);
                }
            }
        }
        return s.append('"').toString();
    }
}