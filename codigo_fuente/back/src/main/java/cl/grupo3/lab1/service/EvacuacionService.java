package cl.grupo3.lab1.service;

import java.math.BigDecimal;

import cl.grupo3.lab1.repository.EvacuacionRepository;
import org.springframework.stereotype.Service;

/** Plan de evacuación: distancia de cada zona a su salida de emergencia más cercana. */
@Service
public class EvacuacionService {

    private final EvacuacionRepository evacuacionRepository;
    private final RecintoService recintoService;

    public EvacuacionService(EvacuacionRepository evacuacionRepository, RecintoService recintoService) {
        this.evacuacionRepository = evacuacionRepository;
        this.recintoService = recintoService;
    }

    public String obtener(Long idRecinto, BigDecimal maxM) {
        // Lanza 404 si el recinto no existe
        recintoService.obtener(idRecinto);
        return evacuacionRepository.findEvacuacion(idRecinto, maxM);
    }
}

