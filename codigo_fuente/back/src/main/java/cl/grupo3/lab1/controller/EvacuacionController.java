package cl.grupo3.lab1.controller;

import java.math.BigDecimal;

import cl.grupo3.lab1.security.SoloProductorOAdmin;
import cl.grupo3.lab1.service.EvacuacionService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.constraints.Positive;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Evacuación de un recinto (/api/recintos/{id}/evacuacion). Solo productor o administrador.
 */
@Tag(name = "Evacuación")
@RestController
@RequestMapping("/api/recintos")
public class EvacuacionController {

    private final EvacuacionService evacuacionService;

    public EvacuacionController(EvacuacionService evacuacionService) {
        this.evacuacionService = evacuacionService;
    }

    @Operation(summary = "Salida de emergencia más cercana a cada zona, en GeoJSON",
            description = "FeatureCollection con properties.capa: zona (polígono) o ruta_evacuacion (línea). "
                    + "alerta es true si el punto más lejano de la zona está a más de max_m metros "
                    + "en línea recta, o si el recinto no tiene salidas de emergencia.")
    @ApiResponse(responseCode = "200", content = @Content(schema = @Schema(type = "object", example = """
            {"type":"FeatureCollection","features":[{"type":"Feature",
            "geometry":{"type":"LineString","coordinates":[[-70.660585,-33.45975],[-70.660585,-33.45861]]},
            "properties":{"capa":"ruta_evacuacion","id":6,"id_salida":10,"nombre_salida":"Salida Norte",
            "distancia_min_m":126.4,"distancia_max_m":195.8,"alerta":true}}]}""")))
    @SoloProductorOAdmin
    @GetMapping(value = "/{id}/evacuacion", produces = MediaType.APPLICATION_JSON_VALUE)
    public String obtener(@PathVariable Long id,
                          @RequestParam(name = "max_m", defaultValue = "150")
                          @Positive(message = "debe ser mayor que 0") BigDecimal maxM) {
        return evacuacionService.obtener(id, maxM);
    }
}
