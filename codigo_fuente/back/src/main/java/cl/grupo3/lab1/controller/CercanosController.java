package cl.grupo3.lab1.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;

import cl.grupo3.lab1.security.Autenticado;
import cl.grupo3.lab1.service.CercanosService;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Elementos más cercanos a un asistente dentro de un recinto (/api/recintos/{id}/cercanos). Cualquier usuario autenticado. */
@Tag(name = "Cercanos")
@RestController
@RequestMapping("/api/recintos/{id}/cercanos")
public class CercanosController {

    private final CercanosService cercanosService;

    public CercanosController(CercanosService cercanosService) {
        this.cercanosService = cercanosService;
    }

    @Operation(summary = "Escenario, comida y primeros auxilios más cercanos",
            description = "FeatureCollection con una feature por categoría (escenario, comida, primeros auxilios), "
                    + "en ese orden. properties.distancia_m son metros (0 si la ubicación está dentro del escenario) y "
                    + "properties.punto_cercano es el punto del elemento más cercano a la ubicación, para dibujar la línea. "
                    + "Coordenadas en [lon, lat]; los parámetros de la consulta son lat y lon. "
                    + "Falta una feature si el recinto no tiene esa categoría; sin features si no tiene plano. "
                    + "400 si lat o lon están fuera de rango, 404 si el recinto no existe.")
    @ApiResponse(responseCode = "200", content = @Content(schema = @Schema(type = "object", example = """
            {"type":"FeatureCollection","features":[
            {"type":"Feature","geometry":{"type":"Polygon","coordinates":[[[-70.660918,-33.459701],[-70.660273,-33.459709],[-70.660269,-33.459484],[-70.660914,-33.459475],[-70.660918,-33.459701]]]},
            "properties":{"capa":"escenario","categoria":"ESCENARIO","id":2,"nombre":"Escenario Principal","tipo":"ESCENARIO","distancia_m":317.8,
            "punto_cercano":{"type":"Point","coordinates":[-70.660273,-33.459709]}}},
            {"type":"Feature","geometry":{"type":"Point","coordinates":[-70.659004,-33.462567]},
            "properties":{"capa":"punto","categoria":"COMIDA","id":1,"nombre":"Comida Elipse Oriente","tipo":"COMIDA","distancia_m":46.7,
            "punto_cercano":{"type":"Point","coordinates":[-70.659004,-33.462567]}}},
            {"type":"Feature","geometry":{"type":"Point","coordinates":[-70.658987,-33.461665]},
            "properties":{"capa":"punto","categoria":"PRIMEROS_AUXILIOS","id":7,"nombre":"Primeros Auxilios Elipse","tipo":"PRIMEROS_AUXILIOS","distancia_m":104.2,
            "punto_cercano":{"type":"Point","coordinates":[-70.658987,-33.461665]}}}]}""")))
    @Autenticado
    @GetMapping(produces = MediaType.APPLICATION_JSON_VALUE)
    public String obtenerCercanos(@PathVariable Long id, @RequestParam double lat, @RequestParam double lon) {
        return cercanosService.obtenerCercanos(id, lat, lon);
    }
}
