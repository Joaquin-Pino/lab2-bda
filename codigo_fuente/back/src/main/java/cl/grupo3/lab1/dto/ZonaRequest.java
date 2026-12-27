package cl.grupo3.lab1.dto;

import com.fasterxml.jackson.databind.JsonNode;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

/** Cuerpo de POST/PUT /api/zonas. El polígono lo valida GeoJsonHelper. */
public record ZonaRequest(
        @NotNull(message = "es obligatorio")
        Long idRecinto,

        @NotBlank(message = "es obligatorio")
        @Size(max = 120, message = "debe tener como máximo 120 caracteres")
        @Schema(example = "VIP Oriente")
        String nombre,

        @NotNull(message = "es obligatorio")
        @Pattern(regexp = "GENERAL|VIP|BACKSTAGE", message = "debe ser GENERAL, VIP o BACKSTAGE")
        @Schema(example = "VIP")
        String tipo,

        @NotNull(message = "es obligatorio")
        @Positive(message = "debe ser mayor que 0")
        @Schema(example = "500")
        Integer capacidad,

        @NotNull(message = "es obligatorio")
        @Schema(type = "object", description = "Polygon GeoJSON en [lon, lat]", example = EJEMPLO_AREA)
        JsonNode area) {

    static final String EJEMPLO_AREA = "{\"type\":\"Polygon\",\"coordinates\":[[[-70.6594,-33.4665],[-70.6590,-33.4665],"
            + "[-70.6590,-33.4668],[-70.6594,-33.4668],[-70.6594,-33.4665]]]}";

    /** Recorta espacios antes de validar. */
    public ZonaRequest {
        nombre = nombre == null ? null : nombre.strip();
    }
}
