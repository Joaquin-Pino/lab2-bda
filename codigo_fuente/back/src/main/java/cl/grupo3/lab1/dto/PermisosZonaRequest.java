package cl.grupo3.lab1.dto;

import java.util.List;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;

/** Cuerpo de PUT /api/tipos-entrada/{id}/zonas: la lista completa de zonas que abre. Vacía = ninguna. */
public record PermisosZonaRequest(
        @NotNull(message = "es obligatorio")
        @Schema(example = "[3, 4, 5]")
        List<@NotNull(message = "no puede ser nulo") Long> idsZonas) {
}