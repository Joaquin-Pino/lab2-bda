package cl.grupo3.lab1.dto;

import com.fasterxml.jackson.annotation.JsonRawValue;
import io.swagger.v3.oas.annotations.media.Schema;

/** Punto de servicio devuelto por la API. ubicacion sale como objeto GeoJSON, no como texto. */
public record PuntoServicioResponse(
        Long idPunto,
        Long idRecinto,
        String nombre,
        String tipo,

        @JsonRawValue
        @Schema(type = "object", description = "Point GeoJSON en [lon, lat]", example = PuntoServicioRequest.EJEMPLO_UBICACION)
        String ubicacion) {
}
