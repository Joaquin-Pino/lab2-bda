package cl.grupo3.lab1.dto;

import java.time.OffsetDateTime;

/** Ingreso a una zona ya registrado. Un rechazo no usa este DTO: sale como 409 con el motivo en error. */
public record IngresoZonaResponse(boolean permitido, String mensaje, Long idIngreso, Long idTicket, String nombreTipo, Long idZona, String nombreZona, OffsetDateTime fecha) {
}