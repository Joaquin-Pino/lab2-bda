package cl.grupo3.lab1.service;

import java.util.List;

import cl.grupo3.lab1.dto.PuntoServicioResponse;
import cl.grupo3.lab1.dto.SalidaEmergenciaRequest;
import cl.grupo3.lab1.exception.ConflictException;
import cl.grupo3.lab1.exception.NotFoundException;
import cl.grupo3.lab1.model.PuntoServicio;
import cl.grupo3.lab1.repository.GeoJsonHelper;
import cl.grupo3.lab1.repository.PuntoServicioRepository;
import cl.grupo3.lab1.security.AuthUser;
import org.springframework.stereotype.Service;

/**
 * CRUD de salidas de emergencia: las filas de punto_servicio con tipo SALIDA_EMERGENCIA. Las de comida y
 * primeros auxilios se gestionan en PuntoServicioService; desde aquí no se ven ni se tocan.
 *
 * Usa el mismo repositorio y la misma regla de dueño que los puntos de servicio: el administrador escribe en
 * cualquier recinto y el productor solo donde tiene un festival (en otro, 404 como si no existiera).
 */
@Service
public class SalidaEmergenciaService {

    private static final String TIPO = "SALIDA_EMERGENCIA";
    static final String MSG_NO_ENCONTRADA = "Salida de emergencia no encontrada";
    static final String MSG_RECINTO_NO_ENCONTRADO = "Recinto no encontrado";

    private final PuntoServicioRepository puntoRepository;
    private final RecintoService recintoService;
    private final GeoJsonHelper geoJsonHelper;
    private final TransactionRunner transactionRunner;

    public SalidaEmergenciaService(PuntoServicioRepository puntoRepository, RecintoService recintoService,
                                   GeoJsonHelper geoJsonHelper, TransactionRunner transactionRunner) {
        this.puntoRepository = puntoRepository;
        this.recintoService = recintoService;
        this.geoJsonHelper = geoJsonHelper;
        this.transactionRunner = transactionRunner;
    }

    public List<PuntoServicioResponse> listar(Long idRecinto) {
        return puntoRepository.findAll(idRecinto, TIPO).stream().map(SalidaEmergenciaService::toResponse).toList();
    }

    public PuntoServicioResponse obtener(Long id) {
        return toResponse(buscar(id));
    }

    public PuntoServicioResponse crear(SalidaEmergenciaRequest request, AuthUser usuario) {
        return transactionRunner.run(() -> {
            recintoService.obtener(request.idRecinto());
            verificarDueno(request.idRecinto(), usuario, MSG_RECINTO_NO_ENCONTRADO);
            Long id = puntoRepository.insert(request.idRecinto(), request.nombre(), TIPO, validarUbicacion(request));
            return obtener(id);
        });
    }

    public PuntoServicioResponse actualizar(Long id, SalidaEmergenciaRequest request, AuthUser usuario) {
        return transactionRunner.run(() -> {
            PuntoServicio actual = buscar(id);
            verificarDueno(actual.idRecinto(), usuario, MSG_NO_ENCONTRADA);
            if (!actual.idRecinto().equals(request.idRecinto())) {
                throw new ConflictException("No se puede cambiar el recinto de una salida de emergencia");
            }
            puntoRepository.update(id, request.nombre(), TIPO, validarUbicacion(request));
            return obtener(id);
        });
    }

    public void eliminar(Long id, AuthUser usuario) {
        verificarDueno(buscar(id).idRecinto(), usuario, MSG_NO_ENCONTRADA);
        if (puntoRepository.delete(id) == 0) {
            throw new NotFoundException(MSG_NO_ENCONTRADA);
        }
    }

    /** 404 si no existe o si el punto no es una salida de emergencia. */
    private PuntoServicio buscar(Long id) {
        return puntoRepository.findById(id)
                .filter(punto -> TIPO.equals(punto.tipo()))
                .orElseThrow(() -> new NotFoundException(MSG_NO_ENCONTRADA));
    }

    private void verificarDueno(Long idRecinto, AuthUser usuario, String mensajeNoEncontrado) {
        if (!usuario.esAdmin() && !puntoRepository.productorTieneFestivalEnRecinto(usuario.idUsuario(), idRecinto)) {
            throw new NotFoundException(mensajeNoEncontrado);
        }
    }

    private String validarUbicacion(SalidaEmergenciaRequest request) {
        return geoJsonHelper.validar(request.ubicacion(), "ubicacion", GeoJsonHelper.POINT);
    }

    private static PuntoServicioResponse toResponse(PuntoServicio punto) {
        return new PuntoServicioResponse(punto.idPunto(), punto.idRecinto(), punto.nombre(), punto.tipo(),
                punto.ubicacion());
    }
}
