package cl.grupo3.lab1.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;

import cl.grupo3.lab1.dto.ZonaRequest;
import cl.grupo3.lab1.dto.ZonaResponse;
import cl.grupo3.lab1.security.Autenticado;
import cl.grupo3.lab1.security.SoloProductorOAdmin;
import cl.grupo3.lab1.service.ZonaService;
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

/** CRUD de zonas de acceso (/api/zonas). Lectura: cualquier usuario autenticado. Escritura: productor o administrador. */
@Tag(name = "Zonas")
@RestController
@RequestMapping("/api/zonas")
public class ZonaController {

    private final ZonaService zonaService;

    public ZonaController(ZonaService zonaService) {
        this.zonaService = zonaService;
    }

    @Operation(summary = "Lista las zonas (filtro opcional por id_recinto)")
    @Autenticado
    @GetMapping
    public List<ZonaResponse> listar(@RequestParam(name = "id_recinto", required = false) Long idRecinto) {
        return zonaService.listar(idRecinto);
    }

    @Operation(summary = "Obtiene una zona por id")
    @Autenticado
    @GetMapping("/{id}")
    public ZonaResponse obtener(@PathVariable Long id) {
        return zonaService.obtener(id);
    }

    @Operation(summary = "Crea una zona")
    @SoloProductorOAdmin
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ZonaResponse crear(@Valid @RequestBody ZonaRequest zonaRequest) {
        return zonaService.crear(zonaRequest);
    }

    @Operation(summary = "Actualiza una zona")
    @SoloProductorOAdmin
    @PutMapping("/{id}")
    public ZonaResponse actualizar(@PathVariable Long id, @Valid @RequestBody ZonaRequest zonaRequest) {
        return zonaService.actualizar(id, zonaRequest);
    }

    @Operation(summary = "Elimina una zona")
    @SoloProductorOAdmin
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void eliminar(@PathVariable Long id) {
        zonaService.eliminar(id);
    }
}
