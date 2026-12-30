package cl.grupo3.lab1.controller;

import java.util.List;

import cl.grupo3.lab1.dto.PuntoServicioResponse;
import cl.grupo3.lab1.dto.SalidaEmergenciaRequest;
import cl.grupo3.lab1.security.Autenticado;
import cl.grupo3.lab1.security.AuthUser;
import cl.grupo3.lab1.security.SoloProductorOAdmin;
import cl.grupo3.lab1.service.SalidaEmergenciaService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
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
 * CRUD de salidas de emergencia (/api/salidas-emergencia). Lectura: cualquier usuario autenticado.
 * Escritura: administrador, o productor con un festival en el recinto.
 */
@Tag(name = "Salidas de emergencia")
@RestController
@RequestMapping("/api/salidas-emergencia")
public class SalidaEmergenciaController {

    private final SalidaEmergenciaService salidaService;

    public SalidaEmergenciaController(SalidaEmergenciaService salidaService) {
        this.salidaService = salidaService;
    }

    @Operation(summary = "Lista las salidas de emergencia (filtro opcional por id_recinto)")
    @Autenticado
    @GetMapping
    public List<PuntoServicioResponse> listar(@RequestParam(name = "id_recinto", required = false) Long idRecinto) {
        return salidaService.listar(idRecinto);
    }

    @Operation(summary = "Obtiene una salida de emergencia por id")
    @Autenticado
    @GetMapping("/{id}")
    public PuntoServicioResponse obtener(@PathVariable Long id) {
        return salidaService.obtener(id);
    }

    @Operation(summary = "Crea una salida de emergencia",
            description = "ubicacion es un Point GeoJSON en [lon, lat]. 400 si es inválido, 404 si el recinto no existe "
                    + "o el productor no tiene un festival en él.")
    @SoloProductorOAdmin
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public PuntoServicioResponse crear(@Valid @RequestBody SalidaEmergenciaRequest request,
                                       @AuthenticationPrincipal AuthUser usuarioAutenticado) {
        return salidaService.crear(request, usuarioAutenticado);
    }

    @Operation(summary = "Actualiza una salida de emergencia (nombre y ubicación; el recinto no cambia)")
    @SoloProductorOAdmin
    @PutMapping("/{id}")
    public PuntoServicioResponse actualizar(@PathVariable Long id, @Valid @RequestBody SalidaEmergenciaRequest request,
                                            @AuthenticationPrincipal AuthUser usuarioAutenticado) {
        return salidaService.actualizar(id, request, usuarioAutenticado);
    }

    @Operation(summary = "Elimina una salida de emergencia")
    @SoloProductorOAdmin
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void eliminar(@PathVariable Long id, @AuthenticationPrincipal AuthUser usuarioAutenticado) {
        salidaService.eliminar(id, usuarioAutenticado);
    }
}
