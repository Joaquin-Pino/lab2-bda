package cl.grupo3.lab1.service;

import java.util.List;

import cl.grupo3.lab1.dto.PuntoServicioRequest;
import cl.grupo3.lab1.dto.PuntoServicioResponse;
import cl.grupo3.lab1.exception.ConflictException;
import cl.grupo3.lab1.exception.NotFoundException;
import cl.grupo3.lab1.model.PuntoServicio;
import cl.grupo3.lab1.repository.GeoJsonHelper;
import cl.grupo3.lab1.repository.PuntoServicioRepository;
import cl.grupo3.lab1.security.AuthUser;
import org.springframework.stereotype.Service;

/**
 * CRUD de puntos de comida y primeros auxilios. Lectura para todos. Escritura: el administrador en cualquier
 * recinto y el productor solo en recintos donde tiene un festival (en otro, 404 como si no existiera).
 */
@Service
public class PuntoServicioService {

    static final String MSG_NO_ENCONTRADO = "Punto de servicio no encontrado";
    static final String MSG_RECINTO_NO_ENCONTRADO = "Recinto no encontrado";
    static final String MSG_SALIDA = "Las salidas de emergencia no se gestionan en este recurso";

    private final PuntoServicioRepository puntoRepository;
    private final RecintoService recintoService;
    private final GeoJsonHelper geoJsonHelper;
    private final TransactionRunner transactionRunner;

    public PuntoServicioService(PuntoServicioRepository puntoRepository, RecintoService recintoService,
                                GeoJsonHelper geoJsonHelper, TransactionRunner transactionRunner) {
        this.puntoRepository = puntoRepository;
        this.recintoService = recintoService;
        this.geoJsonHelper = geoJsonHelper;
        this.transactionRunner = transactionRunner;
    }

    public List<PuntoServicioResponse> listar(Long idRecinto, String tipo) {
        return puntoRepository.findAll(idRecinto, tipo).stream().map(PuntoServicioService::toResponse).toList();
    }

    public PuntoServicioResponse obtener(Long id) {
        return puntoRepository.findById(id).map(PuntoServicioService::toResponse)
                .orElseThrow(() -> new NotFoundException(MSG_NO_ENCONTRADO));
    }

    public PuntoServicioResponse crear(PuntoServicioRequest request, AuthUser usuario) {
        return transactionRunner.run(() -> {
            recintoService.obtener(request.idRecinto());
            verificarDueno(request.idRecinto(), usuario, MSG_RECINTO_NO_ENCONTRADO);
            String ubicacion = geoJsonHelper.validar(request.ubicacion(), "ubicacion", GeoJsonHelper.POINT);
            Long id = puntoRepository.insert(request.idRecinto(), request.nombre(), request.tipo(), ubicacion);
            return obtener(id);
        });
    }

    public PuntoServicioResponse actualizar(Long id, PuntoServicioRequest request, AuthUser usuario) {
        return transactionRunner.run(() -> {
            PuntoServicio actual = editable(id, usuario);
            if (!actual.idRecinto().equals(request.idRecinto())) {
                throw new ConflictException("No se puede cambiar el recinto de un punto de servicio");
            }
            String ubicacion = geoJsonHelper.validar(request.ubicacion(), "ubicacion", GeoJsonHelper.POINT);
            puntoRepository.update(id, request.nombre(), request.tipo(), ubicacion);
            return obtener(id);
        });
    }

    public void eliminar(Long id, AuthUser usuario) {
        editable(id, usuario);
        if (puntoRepository.delete(id) == 0) {
            throw new NotFoundException(MSG_NO_ENCONTRADO);
        }
    }

    /** El punto, si existe, el usuario puede operar sobre su recinto y no es una salida de emergencia. */
    private PuntoServicio editable(Long id, AuthUser usuario) {
        PuntoServicio punto = puntoRepository.findById(id).orElseThrow(() -> new NotFoundException(MSG_NO_ENCONTRADO));
        verificarDueno(punto.idRecinto(), usuario, MSG_NO_ENCONTRADO);
        if ("SALIDA_EMERGENCIA".equals(punto.tipo())) {
            throw new ConflictException(MSG_SALIDA);
        }
        return punto;
    }

    /** 404 con el mensaje dado si un productor no tiene festivales en el recinto. El administrador siempre puede. */
    private void verificarDueno(Long idRecinto, AuthUser usuario, String mensajeNoEncontrado) {
        if (usuario.esAdmin()) {
            return;
        }
        if (!puntoRepository.productorTieneFestivalEnRecinto(usuario.idUsuario(), idRecinto)) {
            throw new NotFoundException(mensajeNoEncontrado);
        }
    }

    private static PuntoServicioResponse toResponse(PuntoServicio punto) {
        return new PuntoServicioResponse(punto.idPunto(), punto.idRecinto(), punto.nombre(), punto.tipo(),
                punto.ubicacion());
    }
}
