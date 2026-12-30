package cl.grupo3.lab1.service;

import cl.grupo3.lab1.exception.BadRequestException;
import cl.grupo3.lab1.repository.CercanosRepository;
import org.springframework.stereotype.Service;

/** "¿Qué tengo cerca?": escenario, comida y primeros auxilios más cercanos a una ubicación. */
@Service
public class CercanosService {

    private final RecintoService recintoService;
    private final CercanosRepository cercanosRepository;

    public CercanosService(RecintoService recintoService, CercanosRepository cercanosRepository) {
        this.recintoService = recintoService;
        this.cercanosRepository = cercanosRepository;
    }

    /** FeatureCollection GeoJSON con distancia_m en properties. 400 si lat/lon están fuera de rango; 404 si no existe el recinto. */
    public String obtenerCercanos(Long idRecinto, double lat, double lon) {
        if (!Double.isFinite(lat) || lat < -90 || lat > 90) {
            throw new BadRequestException("lat: debe estar entre -90 y 90");
        }
        if (!Double.isFinite(lon) || lon < -180 || lon > 180) {
            throw new BadRequestException("lon: debe estar entre -180 y 180");
        }
        recintoService.obtener(idRecinto);
        return cercanosRepository.findCercanos(idRecinto, lat, lon);
    }
}
