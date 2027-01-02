package cl.grupo3.lab1.controller;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import cl.grupo3.lab1.security.AuthUser;
import cl.grupo3.lab1.security.SoloAdmin;
import cl.grupo3.lab1.security.SoloProductorOAdmin;
import cl.grupo3.lab1.service.DensidadService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/reportes/densidad")
public class DensidadController {

    private final DensidadService densidadService;

    public DensidadController(DensidadService densidadService) {
        this.densidadService = densidadService;
    }

    @SoloProductorOAdmin
    @GetMapping("/periodos")
    public List<Map<String, Object>> periodos(@AuthenticationPrincipal AuthUser usuarioAutenticado) {
        return densidadService.obtenerPeriodos(usuarioAutenticado);
    }

    @SoloProductorOAdmin
    @GetMapping(produces = MediaType.APPLICATION_JSON_VALUE)
    public String obtener(@RequestParam(name = "id_festival") Long idFestival,
                          @RequestParam @DateTimeFormat(pattern = "yyyy-MM-dd'T'HH:mm") LocalDateTime hora,
                          @AuthenticationPrincipal AuthUser usuarioAutenticado) {
        return densidadService.obtener(idFestival, hora, usuarioAutenticado);
    }

    @SoloAdmin
    @PostMapping("/refrescar")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void refrescar() {
        densidadService.refrescar();
    }
}
