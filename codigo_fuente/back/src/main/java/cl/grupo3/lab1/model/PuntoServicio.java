package cl.grupo3.lab1.model;

/** Fila de la tabla punto_servicio; ubicacion es el punto en GeoJSON. */
public record PuntoServicio(Long idPunto, Long idRecinto, String nombre, String tipo, String ubicacion) {
}
