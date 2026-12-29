package cl.grupo3.lab1.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** Cuerpo de POST /api/accesos/zona: el ticket leído, la zona y la ubicación GPS del lector. */
public record IngresoZonaRequest(
        @NotBlank(message = "es obligatorio")
        @Size(max = 40, message = "máximo 40 caracteres")
        String codigo,

        @NotNull(message = "es obligatorio")
        @Schema(example = "3")
        Long idZona,

        @NotNull(message = "es obligatorio")
        @DecimalMin(value = "-90", message = "debe estar entre -90 y 90")
        @DecimalMax(value = "90", message = "debe estar entre -90 y 90")
        @Schema(example = "-33.4625")
        Double lat,

        @NotNull(message = "es obligatorio")
        @DecimalMin(value = "-180", message = "debe estar entre -180 y 180")
        @DecimalMax(value = "180", message = "debe estar entre -180 y 180")
        @Schema(example = "-70.6595")
        Double lon) {
}