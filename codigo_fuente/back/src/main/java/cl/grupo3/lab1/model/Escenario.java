package cl.grupo3.lab1.model;

/** Fila de la tabla escenario (más el nombre de su recinto). area es GeoJSON como texto, o null. */
public record Escenario(Long idEscenario, Long idRecinto, String nombreRecinto, String nombre, Integer capacidadMaxima,
                        String area) {
}
