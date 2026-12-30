package cl.grupo3.lab1.dto;

import com.fasterxml.jackson.databind.JsonNode;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * Cuerpo de POST/PUT /api/salidas-emergencia. No lleva tipo: siempre es SALIDA_EMERGENCIA.
 * El punto lo valida GeoJsonHelper.
 */
public record SalidaEmergenciaRequest(
        @NotNull(message = "es obligatorio")
        Long idRecinto,

        @NotBlank(message = "es obligatorio")
        @Size(max = 120, message = "debe tener como máximo 120 caracteres")
        @Schema(example = "Salida Poniente 2")
        String nombre,

        @NotNull(message = "es obligatorio")
        @Schema(type = "object", description = "Point GeoJSON en [lon, lat]",
                example = "{\"type\":\"Point\",\"coordinates\":[-70.6595,-33.4625]}")
        JsonNode ubicacion) {

    /** Recorta espacios antes de validar. */
    public SalidaEmergenciaRequest {
        nombre = nombre == null ? null : nombre.strip();
    }
}
