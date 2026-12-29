package cl.grupo3.lab1.controller;

import cl.grupo3.lab1.dto.AccesoResponse;
import cl.grupo3.lab1.dto.ValidarAccesoRequest;
import cl.grupo3.lab1.security.AuthUser;
import cl.grupo3.lab1.security.SoloProductorOAdmin;
import cl.grupo3.lab1.service.AccesoService;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import cl.grupo3.lab1.dto.IngresoZonaRequest;
import cl.grupo3.lab1.dto.IngresoZonaResponse;
import cl.grupo3.lab1.security.SoloAdmin;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

/**
 * Control de acceso (/api/acceso/validar). Dueño del festival o admin.
 */
@Tag(name = "Control de acceso")
@RestController
@RequestMapping("/api")
public class AccesoController {

    private final AccesoService accesoService;

    public AccesoController(AccesoService accesoService) {
        this.accesoService = accesoService;
    }

    @Operation(summary = "Valida un ticket en la entrada del recinto")
    @SoloProductorOAdmin
    @PostMapping("/acceso/validar")
    public AccesoResponse validar(@Valid @RequestBody ValidarAccesoRequest request,
                                  @AuthenticationPrincipal AuthUser usuarioAutenticado) {
        return accesoService.validar(request, usuarioAutenticado);
    }


    @Operation(summary = "Registra el ingreso de un ticket a una zona",
            description = "La regla la aplica el trigger trg_validar_ingreso_zona. 201 si se permite; 409 con el motivo "
                    + "si el tipo de entrada no tiene permiso, el lector está fuera de la zona o el ticket no puede "
                    + "usarse; 404 si el código o la zona no existen.")
    @SoloAdmin
    @PostMapping("/accesos/zona")
    @ResponseStatus(HttpStatus.CREATED)
    public IngresoZonaResponse ingresarZona(@Valid @RequestBody IngresoZonaRequest request,
                                            @AuthenticationPrincipal AuthUser usuarioAutenticado) {
        return accesoService.ingresarZona(request, usuarioAutenticado);
    }
}
