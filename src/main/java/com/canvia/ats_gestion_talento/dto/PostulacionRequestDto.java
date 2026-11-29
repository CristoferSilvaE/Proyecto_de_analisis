package com.canvia.ats_gestion_talento.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Data;
import org.springframework.web.multipart.MultipartFile;

/** La identidad del candidato se obtiene de la sesión autenticada, no del formulario. */
@Data
public class PostulacionRequestDto {

    @NotNull(message = "La vacante es obligatoria")
    private Integer idVacante;

    @NotNull(message = "Debe adjuntar su currículum en formato PDF")
    private MultipartFile archivoCv;
}
