package cl.grupo3.lab1.dto;

import com.fasterxml.jackson.annotation.JsonRawValue;
import io.swagger.v3.oas.annotations.media.Schema;

/** Zona devuelta por la API. area sale como objeto GeoJSON, no como texto. */
public record ZonaResponse(
        Long idZona,
        Long idRecinto,
        String nombre,
        String tipo,
        Integer capacidad,

        @JsonRawValue
        @Schema(type = "object", description = "Polygon GeoJSON en [lon, lat]", example = ZonaRequest.EJEMPLO_AREA)
        String area) {
}
