package cl.grupo3.lab1.service;

import java.math.BigDecimal;
import java.util.List;

import cl.grupo3.lab1.dto.ViaEvacuacionRequest;
import cl.grupo3.lab1.dto.ViaEvacuacionResponse;
import cl.grupo3.lab1.exception.ConflictException;
import cl.grupo3.lab1.exception.NotFoundException;
import cl.grupo3.lab1.model.ViaEvacuacion;
import cl.grupo3.lab1.repository.GeoJsonHelper;
import cl.grupo3.lab1.repository.ViaEvacuacionRepository;
import org.springframework.stereotype.Service;

/** CRUD de vías de evacuación. Lectura para todos, escritura para productor y administrador. */
@Service
public class ViaEvacuacionService {

    static final String MSG_NO_ENCONTRADA = "Vía de evacuación no encontrada";

    /** El mismo valor que el DEFAULT de la columna ancho_m. */
    private static final BigDecimal ANCHO_POR_DEFECTO = BigDecimal.valueOf(4);

    private final ViaEvacuacionRepository viaRepository;
    private final GeoJsonHelper geoJsonHelper;
    private final TransactionRunner transactionRunner;

    public ViaEvacuacionService(ViaEvacuacionRepository viaRepository, GeoJsonHelper geoJsonHelper,
                                TransactionRunner transactionRunner) {
        this.viaRepository = viaRepository;
        this.geoJsonHelper = geoJsonHelper;
        this.transactionRunner = transactionRunner;
    }

    public List<ViaEvacuacionResponse> listar(Long idRecinto) {
        return viaRepository.findAll(idRecinto).stream().map(ViaEvacuacionService::toResponse).toList();
    }

    public ViaEvacuacionResponse obtener(Long id) {
        return viaRepository.findById(id).map(ViaEvacuacionService::toResponse)
                .orElseThrow(() -> new NotFoundException(MSG_NO_ENCONTRADA));
    }

    public ViaEvacuacionResponse crear(ViaEvacuacionRequest request) {
        return transactionRunner.run(() -> {
            String trazado = validarTrazado(request);
            BigDecimal ancho = request.anchoM() != null ? request.anchoM() : ANCHO_POR_DEFECTO;
            Long id = viaRepository.insert(request.idRecinto(), request.nombre(), ancho, trazado);
            return obtener(id);
        });
    }

    public ViaEvacuacionResponse actualizar(Long id, ViaEvacuacionRequest request) {
        return transactionRunner.run(() -> {
            ViaEvacuacion actual = viaRepository.findById(id)
                    .orElseThrow(() -> new NotFoundException(MSG_NO_ENCONTRADA));
            if (!actual.idRecinto().equals(request.idRecinto())) {
                throw new ConflictException("No se puede cambiar el recinto de una vía de evacuación");
            }
            String trazado = validarTrazado(request);
            // Si no viene el ancho se conserva: volver a 4 sin avisar cambiaría el corredor
            BigDecimal ancho = request.anchoM() != null ? request.anchoM() : actual.anchoM();
            viaRepository.update(id, request.nombre(), ancho, trazado);
            return obtener(id);
        });
    }

    public void eliminar(Long id) {
        if (viaRepository.delete(id) == 0) {
            throw new NotFoundException(MSG_NO_ENCONTRADA);
        }
    }

    private String validarTrazado(ViaEvacuacionRequest request) {
        return geoJsonHelper.validar(request.trazado(), "trazado", GeoJsonHelper.LINE_STRING);
    }

    private static ViaEvacuacionResponse toResponse(ViaEvacuacion via) {
        return new ViaEvacuacionResponse(via.idVia(), via.idRecinto(), via.nombre(), via.anchoM(), via.trazado());
    }
}
