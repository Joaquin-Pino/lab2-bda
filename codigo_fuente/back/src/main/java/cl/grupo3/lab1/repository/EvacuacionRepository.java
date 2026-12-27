package cl.grupo3.lab1.repository;

import java.math.BigDecimal;

import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

/** Evacuación de un recinto. El cálculo está en fn_evacuacion, aquí solo se arma el GeoJSON. */
@Repository
public class EvacuacionRepository {

    private static final String SQL_EVACUACION = """
            WITH datos AS MATERIALIZED (
                SELECT * FROM fn_evacuacion(:id, :maxM)
            ),
            capas AS (
                SELECT 1 AS orden, t.id, ST_AsGeoJSON(t.*, 'geom')::jsonb AS feature
                FROM (SELECT 'zona' AS capa, id_zona AS id, nombre_zona AS nombre, tipo_zona AS tipo,
                             id_salida, nombre_salida, distancia_min_m, distancia_max_m,
                             CAST(:maxM AS numeric) AS max_m, alerta, area AS geom
                      FROM datos) t
                UNION ALL
                SELECT 2, t.id, ST_AsGeoJSON(t.*, 'geom')::jsonb
                FROM (SELECT 'ruta_evacuacion' AS capa, id_zona AS id, id_salida, nombre_salida,
                             distancia_min_m, distancia_max_m, alerta, linea AS geom
                      FROM datos
                      WHERE linea IS NOT NULL) t   -- sin salida de emergencia no hay línea
            )
            SELECT jsonb_build_object(
                       'type', 'FeatureCollection',
                       'features', COALESCE(jsonb_agg(feature ORDER BY orden, id), '[]'::jsonb))::text
            FROM capas
            """;

    private final NamedParameterJdbcTemplate jdbc;

    public EvacuacionRepository(NamedParameterJdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    /** FeatureCollection como texto */
    public String findEvacuacion(Long idRecinto, BigDecimal maxM) {
        MapSqlParameterSource parametros = new MapSqlParameterSource("id", idRecinto)
                .addValue("maxM", maxM);
        return jdbc.queryForObject(SQL_EVACUACION, parametros, String.class);
    }
}