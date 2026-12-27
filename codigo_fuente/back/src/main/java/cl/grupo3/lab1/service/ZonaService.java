package cl.grupo3.lab1.service;

import java.util.List;

import cl.grupo3.lab1.dto.ZonaRequest;
import cl.grupo3.lab1.dto.ZonaResponse;
import cl.grupo3.lab1.exception.ConflictException;
import cl.grupo3.lab1.exception.NotFoundException;
import cl.grupo3.lab1.model.Zona;
import cl.grupo3.lab1.repository.GeoJsonHelper;
import cl.grupo3.lab1.repository.ZonaRepository;
import org.springframework.stereotype.Service;

/** CRUD de zonas de acceso. Lectura para todos, escritura para productor y administrador. */
@Service
public class ZonaService {

    static final String MSG_NO_ENCONTRADA = "Zona no encontrada";

    private final ZonaRepository zonaRepository;
    private final GeoJsonHelper geoJsonHelper;
    private final TransactionRunner transactionRunner;

    public ZonaService(ZonaRepository zonaRepository, GeoJsonHelper geoJsonHelper, TransactionRunner transactionRunner) {
        this.zonaRepository = zonaRepository;
        this.geoJsonHelper = geoJsonHelper;
        this.transactionRunner = transactionRunner;
    }

    public List<ZonaResponse> listar(Long idRecinto) {
        return zonaRepository.findAll(idRecinto).stream().map(ZonaService::toResponse).toList();
    }

    public ZonaResponse obtener(Long id) {
        return zonaRepository.findById(id).map(ZonaService::toResponse)
                .orElseThrow(() -> new NotFoundException(MSG_NO_ENCONTRADA));
    }

    public ZonaResponse crear(ZonaRequest request) {
        return transactionRunner.run(() -> {
            String area = geoJsonHelper.validar(request.area(), "area", GeoJsonHelper.POLYGON);
            Long id = zonaRepository.insert(request.idRecinto(), request.nombre(), request.tipo(), request.capacidad(), area);
            return obtener(id);
        });
    }

    public ZonaResponse actualizar(Long id, ZonaRequest request) {
        return transactionRunner.run(() -> {
            Zona actual = zonaRepository.findById(id).orElseThrow(() -> new NotFoundException(MSG_NO_ENCONTRADA));
            if (!actual.idRecinto().equals(request.idRecinto())) {
                throw new ConflictException("No se puede cambiar el recinto de una zona");
            }
            String area = geoJsonHelper.validar(request.area(), "area", GeoJsonHelper.POLYGON);
            zonaRepository.update(id, request.nombre(), request.tipo(), request.capacidad(), area);
            return obtener(id);
        });
    }

    public void eliminar(Long id) {
        if (zonaRepository.delete(id) == 0) {
            throw new NotFoundException(MSG_NO_ENCONTRADA);
        }
    }

    private static ZonaResponse toResponse(Zona zona) {
        return new ZonaResponse(zona.idZona(), zona.idRecinto(), zona.nombre(), zona.tipo(), zona.capacidad(), zona.area());
    }
}
