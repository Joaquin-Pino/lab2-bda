package cl.grupo3.lab1.dto;

import com.fasterxml.jackson.databind.JsonNode;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * Cuerpo de POST/PUT /api/puntos-servicio. Solo comida y primeros auxilios: las salidas de emergencia
 * no se gestionan aquí. El punto lo valida GeoJsonHelper.
 */
public record PuntoServicioRequest(
        @NotNull(message = "es obligatorio")
        Long idRecinto,

        @NotBlank(message = "es obligatorio")
        @Size(max = 120, message = "debe tener como máximo 120 caracteres")
        @Schema(example = "Comida Elipse Norte")
        String nombre,

        @NotNull(message = "es obligatorio")
        @Pattern(regexp = "COMIDA|PRIMEROS_AUXILIOS", message = "debe ser COMIDA o PRIMEROS_AUXILIOS")
        @Schema(example = "COMIDA")
        String tipo,

        @NotNull(message = "es obligatorio")
        @Schema(type = "object", description = "Point GeoJSON en [lon, lat]", example = EJEMPLO_UBICACION)
        JsonNode ubicacion) {

    static final String EJEMPLO_UBICACION = "{\"type\":\"Point\",\"coordinates\":[-70.6595,-33.4625]}";

    /** Recorta espacios antes de validar. */
    public PuntoServicioRequest {
        nombre = nombre == null ? null : nombre.strip();
    }
}
