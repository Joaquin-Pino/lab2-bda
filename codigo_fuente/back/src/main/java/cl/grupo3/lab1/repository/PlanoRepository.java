package cl.grupo3.lab1.repository;

import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

/** Plano de un recinto. PostGIS arma el GeoJSON completo: el backend solo lo entrega. */
@Repository
public class PlanoRepository {

    /** Cada columna que no es la geometría queda en properties. El orden es el de dibujo (lo último queda encima). */
    private static final String SQL_PLANO = """
            WITH capas AS (
                SELECT 1 AS orden, t.id, ST_AsGeoJSON(t.*, 'geom')::jsonb AS feature
                FROM (SELECT 'recinto' AS capa, id_recinto AS id, nombre, perimetro AS geom
                      FROM recinto WHERE id_recinto = :id AND perimetro IS NOT NULL) t
                UNION ALL
                SELECT 2, t.id, ST_AsGeoJSON(t.*, 'geom')::jsonb
                FROM (SELECT 'zona' AS capa, id_zona AS id, nombre, tipo, capacidad, area AS geom
                      FROM zona WHERE id_recinto = :id) t
                UNION ALL
                SELECT 3, t.id, ST_AsGeoJSON(t.*, 'geom')::jsonb
                FROM (SELECT 'via' AS capa, id_via AS id, nombre, ancho_m, trazado AS geom
                      FROM via_evacuacion WHERE id_recinto = :id) t
                UNION ALL
                SELECT 4, t.id, ST_AsGeoJSON(t.*, 'geom')::jsonb
                FROM (SELECT 'escenario' AS capa, id_escenario AS id, nombre, capacidad_maxima AS capacidad, area AS geom
                      FROM escenario WHERE id_recinto = :id AND area IS NOT NULL) t
                UNION ALL
                SELECT 5, t.id, ST_AsGeoJSON(t.*, 'geom')::jsonb
                FROM (SELECT 'punto' AS capa, id_punto AS id, nombre, tipo, ubicacion AS geom
                      FROM punto_servicio WHERE id_recinto = :id) t
            )
            SELECT jsonb_build_object(
                       'type', 'FeatureCollection',
                       'features', COALESCE(jsonb_agg(feature ORDER BY orden, id), '[]'::jsonb))::text
            FROM capas
            """;

    private final NamedParameterJdbcTemplate jdbc;

    public PlanoRepository(NamedParameterJdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    /** FeatureCollection como texto; sin features si el recinto no tiene plano. */
    public String findPlano(Long idRecinto) {
        return jdbc.queryForObject(SQL_PLANO, new MapSqlParameterSource("id", idRecinto), String.class);
    }
}
