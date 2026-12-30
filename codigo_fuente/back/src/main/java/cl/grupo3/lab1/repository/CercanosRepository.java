package cl.grupo3.lab1.repository;

import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

/** Elementos más cercanos a un asistente. fn_cercanos calcula todo y PostGIS arma el GeoJSON: el backend solo lo entrega. */
@Repository
public class CercanosRepository {

    /**
     * Una feature por categoría (escenario, comida, primeros auxilios), siempre en ese orden.
     * La geometría es la del elemento; punto_cercano es el punto del elemento más cercano al asistente
     * (para dibujar la línea). properties.capa y properties.tipo siguen la convención del plano.
     */
    private static final String SQL_CERCANOS = """
            SELECT jsonb_build_object(
                       'type', 'FeatureCollection',
                       'features', COALESCE(jsonb_agg(
                           jsonb_build_object(
                               'type', 'Feature',
                               'geometry', ST_AsGeoJSON(c.geom)::jsonb,
                               'properties', jsonb_build_object(
                                   'capa', CASE WHEN c.categoria = 'ESCENARIO' THEN 'escenario' ELSE 'punto' END,
                                   'categoria', c.categoria,
                                   'id', c.id,
                                   'nombre', c.nombre,
                                   'tipo', c.tipo,
                                   'distancia_m', c.distancia_m,
                                   'punto_cercano', ST_AsGeoJSON(c.punto_cercano)::jsonb))
                           ORDER BY CASE c.categoria WHEN 'ESCENARIO' THEN 1 WHEN 'COMIDA' THEN 2 ELSE 3 END),
                           '[]'::jsonb))::text
            FROM fn_cercanos(:lat, :lon, :idRecinto) c
            """;

    private final NamedParameterJdbcTemplate jdbc;

    public CercanosRepository(NamedParameterJdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    /** FeatureCollection como texto; sin features si el recinto no tiene plano. */
    public String findCercanos(Long idRecinto, double lat, double lon) {
        var params = new MapSqlParameterSource()
                .addValue("idRecinto", idRecinto)
                .addValue("lat", lat)
                .addValue("lon", lon);
        return jdbc.queryForObject(SQL_CERCANOS, params, String.class);
    }
}
