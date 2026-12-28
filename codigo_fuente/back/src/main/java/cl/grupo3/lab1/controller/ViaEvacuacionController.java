package cl.grupo3.lab1.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;

import cl.grupo3.lab1.dto.ViaEvacuacionRequest;
import cl.grupo3.lab1.dto.ViaEvacuacionResponse;
import cl.grupo3.lab1.security.Autenticado;
import cl.grupo3.lab1.security.SoloProductorOAdmin;
import cl.grupo3.lab1.service.ViaEvacuacionService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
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

/** CRUD de vías de evacuación (/api/vias-evacuacion). Lectura: cualquier usuario autenticado. Escritura: productor o administrador. */
@Tag(name = "Vías de evacuación")
@RestController
@RequestMapping("/api/vias-evacuacion")
public class ViaEvacuacionController {

    private final ViaEvacuacionService viaService;

    public ViaEvacuacionController(ViaEvacuacionService viaService) {
        this.viaService = viaService;
    }

    @Operation(summary = "Lista las vías de evacuación (filtro opcional por id_recinto)")
    @Autenticado
    @GetMapping
    public List<ViaEvacuacionResponse> listar(@RequestParam(name = "id_recinto", required = false) Long idRecinto) {
        return viaService.listar(idRecinto);
    }

    @Operation(summary = "Obtiene una vía por id")
    @Autenticado
    @GetMapping("/{id}")
    public ViaEvacuacionResponse obtener(@PathVariable Long id) {
        return viaService.obtener(id);
    }

    @Operation(summary = "Crea una vía")
    @SoloProductorOAdmin
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ViaEvacuacionResponse crear(@Valid @RequestBody ViaEvacuacionRequest viaRequest) {
        return viaService.crear(viaRequest);
    }

    @Operation(summary = "Actualiza una vía")
    @SoloProductorOAdmin
    @PutMapping("/{id}")
    public ViaEvacuacionResponse actualizar(@PathVariable Long id, @Valid @RequestBody ViaEvacuacionRequest viaRequest) {
        return viaService.actualizar(id, viaRequest);
    }

    @Operation(summary = "Elimina una vía")
    @SoloProductorOAdmin
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void eliminar(@PathVariable Long id) {
        viaService.eliminar(id);
    }
}