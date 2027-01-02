package cl.grupo3.lab1.service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import cl.grupo3.lab1.exception.NotFoundException;
import cl.grupo3.lab1.repository.DensidadRepository;
import cl.grupo3.lab1.security.AuthUser;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

@Service
public class DensidadService {

    private final DensidadRepository densidadRepository;

    public DensidadService(DensidadRepository densidadRepository) {
        this.densidadRepository = densidadRepository;
    }

    public List<Map<String, Object>> obtenerPeriodos(AuthUser usuario) {
        return densidadRepository.findPeriodos(usuario.idUsuario(), usuario.esAdmin());
    }

    public String obtener(Long idFestival, LocalDateTime hora, AuthUser usuario) {
        if (!densidadRepository.tieneAccesoFestival(idFestival, usuario.idUsuario(), usuario.esAdmin())) {
            throw new NotFoundException("Festival no encontrado");
        }
        return densidadRepository.findDensidad(idFestival, hora, usuario.idUsuario(), usuario.esAdmin());
    }

    public void refrescar() {
        densidadRepository.refrescar();
    }

    @Scheduled(cron = "0 */10 * * * *", zone = "America/Santiago")
    public void refrescoAutomatico() {
        densidadRepository.refrescar();
    }
}
