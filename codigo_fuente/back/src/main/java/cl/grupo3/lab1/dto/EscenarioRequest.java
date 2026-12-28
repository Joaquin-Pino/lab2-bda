package cl.grupo3.lab1.dto;

import com.fasterxml.jackson.databind.JsonNode;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

/** Cuerpo de POST/PUT /api/escenarios. */
public record EscenarioRequest(
        @NotNull(message = "es obligatorio")
        Long idRecinto,

        @NotBlank(message = "es obligatorio")
        @Size(max = 120, message = "debe tener como máximo 120 caracteres")
        String nombre,

        @NotNull(message = "es obligatorio")
        @Positive(message = "debe ser mayor que 0")
        Integer capacidadMaxima,

        // Un escenario puede existir sin ubicación en el plano.
        // Llega como objeto JSON y se valida con GeoJsonHelper en el service.
        @Schema(type = "object", nullable = true, example = EJEMPLO_AREA,
                description = "Polygon GeoJSON en [lon, lat]. Si se omite al actualizar, se conserva el actual.")
        JsonNode area) {

    static final String EJEMPLO_AREA = "{\"type\":\"Polygon\",\"coordinates\":[[[-70.6594,-33.4665],[-70.6590,-33.4665],"
            + "[-70.6590,-33.4668],[-70.6594,-33.4668],[-70.6594,-33.4665]]]}";

    /** Recorta espacios antes de validar. */
    public EscenarioRequest {
        nombre = nombre == null ? null : nombre.strip();
    }
}
