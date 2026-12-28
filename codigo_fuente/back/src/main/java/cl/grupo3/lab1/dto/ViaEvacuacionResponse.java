package cl.grupo3.lab1.dto;

import java.math.BigDecimal;

import com.fasterxml.jackson.annotation.JsonRawValue;
import io.swagger.v3.oas.annotations.media.Schema;

/** Vía de evacuación devuelta por la API. trazado sale como objeto GeoJSON. */
public record ViaEvacuacionResponse(
        Long idVia,
        Long idRecinto,
        String nombre,
        BigDecimal anchoM,

        @JsonRawValue
        @Schema(type = "object", description = "LineString GeoJSON en [lon, lat]",
                example = ViaEvacuacionRequest.EJEMPLO_TRAZADO)
        String trazado) {
}
