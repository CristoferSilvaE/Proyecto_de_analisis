package com.canvia.ats_gestion_talento.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class RegistroCandidatoDto {
    @NotBlank(message = "Ingresa tus nombres")
    @Size(max = 80, message = "Máximo 80 caracteres")
    private String nombres;

    @NotBlank(message = "Ingresa tus apellidos")
    @Size(max = 80, message = "Máximo 80 caracteres")
    private String apellidos;

    @NotBlank(message = "Ingresa tu correo")
    @Email(message = "Ingresa un correo válido")
    @Size(max = 150)
    private String correo;

    @NotBlank(message = "Ingresa una contraseña")
    @Size(min = 8, max = 72, message = "La contraseña debe tener entre 8 y 72 caracteres")
    private String password;

    @NotBlank(message = "Confirma tu contraseña")
    private String confirmarPassword;
}
