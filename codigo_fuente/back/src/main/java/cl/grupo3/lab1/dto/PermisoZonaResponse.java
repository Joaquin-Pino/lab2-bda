package cl.grupo3.lab1.dto;

/** Zona del recinto del festival y si el tipo de entrada la abre. */
public record PermisoZonaResponse(Long idZona, String nombre, String tipo, boolean permitida) {
}

