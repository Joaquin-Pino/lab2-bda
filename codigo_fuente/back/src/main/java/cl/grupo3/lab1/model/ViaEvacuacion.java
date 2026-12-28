package cl.grupo3.lab1.model;

import java.math.BigDecimal;

/** Fila de la tabla via_evacuacion, trazado es la línea en GeoJSON. */
public record ViaEvacuacion(Long idVia, Long idRecinto, String nombre, BigDecimal anchoM, String trazado) {
}