package cl.grupo3.lab1.model;

/** Fila de la tabla zona; area es el polígono en GeoJSON. */
public record Zona(Long idZona, Long idRecinto, String nombre, String tipo, Integer capacidad, String area) {
}
