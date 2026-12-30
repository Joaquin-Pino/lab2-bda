package cl.grupo3.lab1.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;

import cl.grupo3.lab1.dto.PuntoServicioRequest;
import cl.grupo3.lab1.dto.PuntoServicioResponse;
import cl.grupo3.lab1.security.Autenticado;
import cl.grupo3.lab1.security.AuthUser;
import cl.grupo3.lab1.security.SoloProductorOAdmin;
import cl.grupo3.lab1.service.PuntoServicioService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/**
 * CRUD de puntos de comida y primeros auxilios (/api/puntos-servicio). Lectura: cualquier usuario autenticado.
 * Escritura: administrador, o productor con un festival en el recinto.
 */
@Tag(name = "Puntos de servicio")
@RestController
@RequestMapping("/api/puntos-servicio")
public class PuntoServicioController {

    private final PuntoServicioService puntoServicioService;

    public PuntoServicioController(PuntoServicioService puntoServicioService) {
        this.puntoServicioService = puntoServicioService;
    }

    @Operation(summary = "Lista los puntos de servicio (filtros opcionales por id_recinto y tipo)",
            description = "tipo: COMIDA, PRIMEROS_AUXILIOS o SALIDA_EMERGENCIA. Las salidas se listan pero no se editan aquí.")
    @Autenticado
    @GetMapping
    public List<PuntoServicioResponse> listar(@RequestParam(name = "id_recinto", required = false) Long idRecinto,
                                              @RequestParam(required = false) String tipo) {
        return puntoServicioService.listar(idRecinto, tipo);
    }

    @Operation(summary = "Obtiene un punto de servicio por id")
    @Autenticado
    @GetMapping("/{id}")
    public PuntoServicioResponse obtener(@PathVariable Long id) {
        return puntoServicioService.obtener(id);
    }

    @Operation(summary = "Crea un punto de comida o de primeros auxilios",
            description = "ubicacion es un Point GeoJSON en [lon, lat]. 400 si es inválido, 404 si el recinto no existe "
                    + "o el productor no tiene un festival en él.")
    @SoloProductorOAdmin
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public PuntoServicioResponse crear(@Valid @RequestBody PuntoServicioRequest request,
                                       @AuthenticationPrincipal AuthUser usuarioAutenticado) {
        return puntoServicioService.crear(request, usuarioAutenticado);
    }

    @Operation(summary = "Actualiza un punto de servicio (nombre, tipo y ubicación; el recinto no cambia)")
    @SoloProductorOAdmin
    @PutMapping("/{id}")
    public PuntoServicioResponse actualizar(@PathVariable Long id, @Valid @RequestBody PuntoServicioRequest request,
                                            @AuthenticationPrincipal AuthUser usuarioAutenticado) {
        return puntoServicioService.actualizar(id, request, usuarioAutenticado);
    }

    @Operation(summary = "Elimina un punto de servicio")
    @SoloProductorOAdmin
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void eliminar(@PathVariable Long id, @AuthenticationPrincipal AuthUser usuarioAutenticado) {
        puntoServicioService.eliminar(id, usuarioAutenticado);
    }
}
