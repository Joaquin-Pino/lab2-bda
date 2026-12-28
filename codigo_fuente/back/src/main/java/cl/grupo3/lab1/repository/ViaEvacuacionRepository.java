package cl.grupo3.lab1.repository;

import java.math.BigDecimal;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

import cl.grupo3.lab1.model.ViaEvacuacion;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

/** SQL del CRUD de vías de evacuación, el trazado entra y sale en GeoJSON. */
@Repository
public class ViaEvacuacionRepository {

    private static final String SELECT_BASE = """
            SELECT id_via, id_recinto, nombre, ancho_m, ST_AsGeoJSON(trazado) AS trazado
            FROM via_evacuacion
            """;

    private final NamedParameterJdbcTemplate jdbc;

    public ViaEvacuacionRepository(NamedParameterJdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    /** idRecinto null = todas las vías. */
    public List<ViaEvacuacion> findAll(Long idRecinto) {
        String sql = SELECT_BASE + """
                WHERE CAST(:idRecinto AS bigint) IS NULL OR id_recinto = CAST(:idRecinto AS bigint)
                ORDER BY id_recinto, nombre, id_via
                """;
        return jdbc.query(sql, new MapSqlParameterSource("idRecinto", idRecinto), ViaEvacuacionRepository::mapRow);
    }

    public Optional<ViaEvacuacion> findById(Long id) {
        return jdbc.query(SELECT_BASE + "WHERE id_via = :id", new MapSqlParameterSource("id", id),
                ViaEvacuacionRepository::mapRow).stream().findFirst();
    }

    /** Si la línea pasa por un escenario, lo rechaza trg_validar_via_montaje. */
    public Long insert(Long idRecinto, String nombre, BigDecimal anchoM, String trazadoGeoJson) {
        String sql = """
                INSERT INTO via_evacuacion (id_recinto, nombre, ancho_m, trazado)
                VALUES (:idRecinto, :nombre, :ancho, ST_GeomFromGeoJSON(:trazado))
                RETURNING id_via
                """;
        var params = new MapSqlParameterSource()
                .addValue("idRecinto", idRecinto)
                .addValue("nombre", nombre)
                .addValue("ancho", anchoM)
                .addValue("trazado", trazadoGeoJson);
        return jdbc.queryForObject(sql, params, Long.class);
    }

    /** Devuelve filas afectadas (0 = no existe). El recinto no cambia. */
    public int update(Long id, String nombre, BigDecimal anchoM, String trazadoGeoJson) {
        String sql = """
                UPDATE via_evacuacion
                SET nombre = :nombre,
                    ancho_m = :ancho,
                    trazado = ST_GeomFromGeoJSON(:trazado)
                WHERE id_via = :id
                """;
        var params = new MapSqlParameterSource()
                .addValue("id", id)
                .addValue("nombre", nombre)
                .addValue("ancho", anchoM)
                .addValue("trazado", trazadoGeoJson);
        return jdbc.update(sql, params);
    }

    public int delete(Long id) {
        return jdbc.update("DELETE FROM via_evacuacion WHERE id_via = :id", new MapSqlParameterSource("id", id));
    }

    private static ViaEvacuacion mapRow(ResultSet rs, int i) throws SQLException {
        return new ViaEvacuacion(rs.getLong("id_via"), rs.getLong("id_recinto"), rs.getString("nombre"),
                rs.getBigDecimal("ancho_m"), rs.getString("trazado"));
    }
}
