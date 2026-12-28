package cl.grupo3.lab1.dto;

import java.math.BigDecimal;

import com.fasterxml.jackson.databind.JsonNode;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

/** Cuerpo de POST/PUT /api/vias-evacuacion. La línea la valida GeoJsonHelper. */
public record ViaEvacuacionRequest(
        @NotNull(message = "es obligatorio")
        Long idRecinto,

        @NotBlank(message = "es obligatorio")
        @Size(max = 120, message = "debe tener como máximo 120 caracteres")
        @Schema(example = "Vía Sur")
        String nombre,

        // Opcional. La columna es NUMERIC(5,1): hasta 4 enteros y 1 decimal
        @Positive(message = "debe ser mayor que 0")
        @Digits(integer = 4, fraction = 1, message = "admite hasta 4 enteros y 1 decimal")
        @Schema(example = "4", description = "Ancho en metros. Si se omite: 4 al crear, el actual al modificar.")
        BigDecimal anchoM,

        @NotNull(message = "es obligatorio")
        @Schema(type = "object", description = "LineString GeoJSON en [lon, lat]", example = EJEMPLO_TRAZADO)
        JsonNode trazado) {

    static final String EJEMPLO_TRAZADO =
            "{\"type\":\"LineString\",\"coordinates\":[[-70.6594,-33.4665],[-70.6590,-33.4668]]}";

    /** Recorta espacios antes de validar. */
    public ViaEvacuacionRequest {
        nombre = nombre == null ? null : nombre.strip();
    }
}
