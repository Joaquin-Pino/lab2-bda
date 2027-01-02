package cl.grupo3.lab1.repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

/** Consultas de densidad y GeoJSON; los agregados y niveles se calculan en PostgreSQL. */
@Repository
public class DensidadRepository {

    private static final String SQL_PERIODOS = """
            SELECT DISTINCT f.id_festival, f.nombre AS festival_nombre,
                   to_char(d.hora, 'YYYY-MM-DD"T"HH24:00') AS hora
            FROM mv_densidad_zona d
            JOIN festival f ON f.id_festival = d.id_festival
            WHERE (:esAdmin OR f.id_usuario_productor = :idUsuario)
            ORDER BY hora, festival_nombre
            """;

    private static final String SQL_TIENE_ACCESO = """
            SELECT EXISTS (
                SELECT 1
                FROM festival f
                WHERE f.id_festival = :idFestival
                  AND (:esAdmin OR f.id_usuario_productor = :idUsuario)
            )
            """;

    private static final String SQL_FEATURES = """
            WITH datos AS (
                SELECT z.id_zona,
                       z.nombre,
                       z.tipo,
                       z.area AS geom,
                       round(ST_Area(z.area::geography)::numeric, 2) AS area_m2,
                       z.capacidad,
                       COALESCE(d.cantidad_ingresos, 0)::bigint AS cantidad_ingresos,
                       COALESCE(d.ingresos_por_100m2, 0)::numeric AS ingresos_por_100m2,
                       COALESCE(d.porcentaje_capacidad, 0)::numeric AS porcentaje_capacidad
                FROM festival f
                JOIN zona z ON z.id_recinto = f.id_recinto
                LEFT JOIN mv_densidad_zona d
                       ON d.id_festival = f.id_festival
                      AND d.id_zona = z.id_zona
                      AND d.hora = CAST(:hora AS timestamp)
                WHERE f.id_festival = :idFestival
                  AND (:esAdmin OR f.id_usuario_productor = :idUsuario)
            ),
            features AS (
                SELECT 'zona' AS capa,
                       id_zona AS id,
                       nombre,
                       tipo,
                       geom,
                       area_m2,
                       capacidad,
                       cantidad_ingresos,
                       ingresos_por_100m2,
                       porcentaje_capacidad,
                       CASE
                           WHEN porcentaje_capacidad < 25 THEN 'MUY_BAJO'
                           WHEN porcentaje_capacidad < 50 THEN 'BAJO'
                           WHEN porcentaje_capacidad < 80 THEN 'MEDIO'
                           WHEN porcentaje_capacidad < 90 THEN 'ALTO'
                           ELSE 'MUY_ALTO'
                       END AS nivel,
                       to_char(CAST(:hora AS timestamp), 'YYYY-MM-DD"T"HH24:00') AS hora
                FROM datos
            )
            SELECT jsonb_build_object(
                       'type', 'FeatureCollection',
                       'features', COALESCE(
                           jsonb_agg(ST_AsGeoJSON(features.*, 'geom')::jsonb
                                     ORDER BY cantidad_ingresos DESC, id),
                           '[]'::jsonb))
            FROM features
            """;

    private final NamedParameterJdbcTemplate jdbc;

    public DensidadRepository(NamedParameterJdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public List<Map<String, Object>> findPeriodos(Long idUsuario, boolean esAdmin) {
        return jdbc.queryForList(
                SQL_PERIODOS,
                new MapSqlParameterSource("idUsuario", idUsuario).addValue("esAdmin", esAdmin));
    }

    public boolean tieneAccesoFestival(Long idFestival, Long idUsuario, boolean esAdmin) {
        Boolean permitido = jdbc.queryForObject(
                SQL_TIENE_ACCESO,
                new MapSqlParameterSource("idFestival", idFestival)
                        .addValue("idUsuario", idUsuario)
                        .addValue("esAdmin", esAdmin),
                Boolean.class);
        return Boolean.TRUE.equals(permitido);
    }

    public String findDensidad(Long idFestival, LocalDateTime hora, Long idUsuario, boolean esAdmin) {
        return jdbc.queryForObject(
                SQL_FEATURES,
                new MapSqlParameterSource("idFestival", idFestival)
                        .addValue("hora", hora)
                        .addValue("idUsuario", idUsuario)
                        .addValue("esAdmin", esAdmin),
                String.class);
    }

    public void refrescar() {
        jdbc.getJdbcTemplate().execute("SELECT fn_refrescar_densidad_zona()");
    }
}
