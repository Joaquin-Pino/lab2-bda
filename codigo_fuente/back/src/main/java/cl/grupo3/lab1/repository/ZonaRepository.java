package cl.grupo3.lab1.repository;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

import cl.grupo3.lab1.model.Zona;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

/** SQL del CRUD de zonas de acceso (sin ORM). El área entra y sale en GeoJSON. */
@Repository
public class ZonaRepository {

    private static final String SELECT_BASE = """
            SELECT id_zona, id_recinto, nombre, tipo, capacidad, ST_AsGeoJSON(area) AS area
            FROM zona
            """;

    private final NamedParameterJdbcTemplate jdbc;

    public ZonaRepository(NamedParameterJdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    /** idRecinto null = todas las zonas. */
    public List<Zona> findAll(Long idRecinto) {
        String sql = SELECT_BASE + """
                WHERE CAST(:idRecinto AS bigint) IS NULL OR id_recinto = CAST(:idRecinto AS bigint)
                ORDER BY id_recinto, nombre
                """;
        return jdbc.query(sql, new MapSqlParameterSource("idRecinto", idRecinto), ZonaRepository::mapRow);
    }

    public Optional<Zona> findById(Long id) {
        return jdbc.query(SELECT_BASE + "WHERE id_zona = :id", new MapSqlParameterSource("id", id),
                ZonaRepository::mapRow).stream().findFirst();
    }

    public Long insert(Long idRecinto, String nombre, String tipo, Integer capacidad, String areaGeoJson) {
        String sql = """
                INSERT INTO zona (id_recinto, nombre, tipo, capacidad, area)
                VALUES (:idRecinto, :nombre, :tipo, :capacidad, ST_GeomFromGeoJSON(:area))
                RETURNING id_zona
                """;
        var params = new MapSqlParameterSource()
                .addValue("idRecinto", idRecinto)
                .addValue("nombre", nombre)
                .addValue("tipo", tipo)
                .addValue("capacidad", capacidad)
                .addValue("area", areaGeoJson);
        return jdbc.queryForObject(sql, params, Long.class);
    }

    /** Devuelve filas afectadas (0 = no existe). El recinto no cambia. */
    public int update(Long id, String nombre, String tipo, Integer capacidad, String areaGeoJson) {
        String sql = """
                UPDATE zona
                SET nombre = :nombre,
                    tipo = :tipo,
                    capacidad = :capacidad,
                    area = ST_GeomFromGeoJSON(:area)
                WHERE id_zona = :id
                """;
        var params = new MapSqlParameterSource()
                .addValue("id", id)
                .addValue("nombre", nombre)
                .addValue("tipo", tipo)
                .addValue("capacidad", capacidad)
                .addValue("area", areaGeoJson);
        return jdbc.update(sql, params);
    }

    /** Sus permisos se borran en cascada; si tiene ingresos registrados falla la FK (23503 -> 409). */
    public int delete(Long id) {
        return jdbc.update("DELETE FROM zona WHERE id_zona = :id", new MapSqlParameterSource("id", id));
    }

    private static Zona mapRow(ResultSet rs, int i) throws SQLException {
        return new Zona(rs.getLong("id_zona"), rs.getLong("id_recinto"), rs.getString("nombre"),
                rs.getString("tipo"), rs.getInt("capacidad"), rs.getString("area"));
    }
}
