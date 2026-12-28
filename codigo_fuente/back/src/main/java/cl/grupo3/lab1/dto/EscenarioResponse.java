package cl.grupo3.lab1.dto;

import com.fasterxml.jackson.annotation.JsonRawValue;
import io.swagger.v3.oas.annotations.media.Schema;

/** Escenario devuelto por la API. area sale como objeto GeoJSON, o null si no tiene ubicación. */
public record EscenarioResponse(Long idEscenario, Long idRecinto, String nombreRecinto, String nombre,
                                Integer capacidadMaxima,

                                // @JsonRawValue: el texto ya es JSON, se escribe tal cual (sin comillas)
                                @JsonRawValue
                                @Schema(type = "object", nullable = true, description = "Polygon GeoJSON en [lon, lat]",
                                        example = EscenarioRequest.EJEMPLO_AREA)
                                String area) {
}
