package com.canvia.ats_gestion_talento.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;
import lombok.Data;

@Data
public class VacanteDto {

  private Integer idVacante;

  @NotBlank(message = "El título es obligatorio")
  @Size(max = 150)
  private String titulo;

  @NotBlank(message = "La descripción es obligatoria")
  private String descripcion;

  @NotBlank(message = "El área es obligatoria")
  @Size(max = 100)
  private String area;

  @NotBlank(message = "La ubicación es obligatoria")
  @Size(max = 150)
  private String ubicacion;

  @NotBlank(message = "Selecciona una modalidad")
  private String modalidad;

  private LocalDate fechaCierre;

  @NotBlank(message = "Ingresa los criterios ATS")
  @Size(max = 2000)
  private String criteriosTexto;
}
