package cl.grupo3.lab1.service;

import java.util.Map;

import cl.grupo3.lab1.dto.AccesoResponse;
import cl.grupo3.lab1.dto.IngresoZonaRequest;
import cl.grupo3.lab1.dto.IngresoZonaResponse;
import cl.grupo3.lab1.dto.ValidarAccesoRequest;
import cl.grupo3.lab1.exception.NotFoundException;
import cl.grupo3.lab1.repository.AccesoRepository;
import cl.grupo3.lab1.repository.ZonaRepository;
import cl.grupo3.lab1.repository.FestivalRepository;
import cl.grupo3.lab1.security.AuthUser;
import org.springframework.stereotype.Service;

/**
 * Control de acceso. Solo el dueño del festival o el admin lee tickets de ese festival (si no, 404).
 * Que el ticket sea inválido no es un error HTTP: se responde 200 con el resultado para que el lector lo muestre.
 */
@Service
public class AccesoService {

    private static final Map<String, String> MENSAJES = Map.of(
            "VALIDO", "Acceso permitido",
            "YA_USADO", "Ticket ya utilizado",
            "ANULADO", "Ticket anulado",
            "INEXISTENTE", "El código no existe",
            "OTRO_FESTIVAL", "El ticket es de otro festival",
            "FECHA_INCORRECTA", "El ticket no es válido para hoy");

    private final AccesoRepository accesoRepository;
    private final FestivalRepository festivalRepository;
    private final ZonaRepository zonaRepository;
    private final TransactionRunner transactionRunner;

    public AccesoService(AccesoRepository accesoRepository, FestivalRepository festivalRepository,
                ZonaRepository zonaRepository, TransactionRunner transactionRunner) {
        this.accesoRepository = accesoRepository;
        this.festivalRepository = festivalRepository;
        this.zonaRepository = zonaRepository;
        this.transactionRunner = transactionRunner;
    }

    public AccesoResponse validar(ValidarAccesoRequest request, AuthUser usuario) {
        return transactionRunner.run(() -> {
            festivalRepository.findById(request.idFestival())
                    .filter(f -> usuario.puedeOperarSobre(f.idUsuarioProductor()))
                    .orElseThrow(() -> new NotFoundException(FestivalService.MSG_NO_ENCONTRADO));
            AccesoRepository.Lectura lectura = accesoRepository.validar(request.codigoUnico().trim(),
                    request.idFestival(), usuario.idUsuario());
            var ticket = lectura.idTicket() == null ? null : accesoRepository.findTicket(lectura.idTicket()).orElse(null);
            return new AccesoResponse(lectura.resultado(), "VALIDO".equals(lectura.resultado()),
                    MENSAJES.get(lectura.resultado()), lectura.idTicket(),
                    ticket == null ? null : ticket.nombreTipo(), ticket == null ? null : ticket.fechaUso());
        });
    }

    /**
     * Ingreso a una zona del recinto. Aquí solo se busca el ticket y la zona: si puede entrar lo decide el trigger
     * trg_validar_ingreso_zona, y su RAISE EXCEPTION sale como 409 con el motivo (PgErrorMapper).
     */
    public IngresoZonaResponse ingresarZona(IngresoZonaRequest request, AuthUser usuario) {
        return transactionRunner.run(() -> {
            Long idTicket = accesoRepository.findIdTicket(request.codigo().trim())
                    .orElseThrow(() -> new NotFoundException(MENSAJES.get("INEXISTENTE")));
            var zona = zonaRepository.findById(request.idZona())
                    .orElseThrow(() -> new NotFoundException(ZonaService.MSG_NO_ENCONTRADA));
            var ingreso = accesoRepository.insertIngresoZona(idTicket, zona.idZona(), usuario.idUsuario(),
                    request.lon(), request.lat());
            String nombreTipo = accesoRepository.findTicket(idTicket)
                    .map(AccesoRepository.TicketLeido::nombreTipo).orElse(null);
            return new IngresoZonaResponse(true, MENSAJES.get("VALIDO"), ingreso.idIngreso(), idTicket, nombreTipo,
                    zona.idZona(), zona.nombre(), ingreso.fecha());
        });
    }
}
