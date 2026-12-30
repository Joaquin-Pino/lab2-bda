package cl.grupo3.lab1.repository;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

import cl.grupo3.lab1.model.PuntoServicio;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

/** SQL del CRUD de puntos de servicio (sin ORM). La ubicación entra y sale en GeoJSON. */
@Repository
public class PuntoServicioRepository {

    private static final String SELECT_BASE = """
            SELECT id_punto, id_recinto, nombre, tipo, ST_AsGeoJSON(ubicacion) AS ubicacion
            FROM punto_servicio
            """;

    private final NamedParameterJdbcTemplate jdbc;

    public PuntoServicioRepository(NamedParameterJdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    /** idRecinto o tipo null = sin ese filtro. */
    public List<PuntoServicio> findAll(Long idRecinto, String tipo) {
        String sql = SELECT_BASE + """
                WHERE (CAST(:idRecinto AS bigint) IS NULL OR id_recinto = CAST(:idRecinto AS bigint))
                  AND (CAST(:tipo AS varchar) IS NULL OR tipo = CAST(:tipo AS varchar))
                ORDER BY id_recinto, tipo, nombre
                """;
        var params = new MapSqlParameterSource()
                .addValue("idRecinto", idRecinto)
                .addValue("tipo", tipo);
        return jdbc.query(sql, params, PuntoServicioRepository::mapRow);
    }

    public Optional<PuntoServicio> findById(Long id) {
        return jdbc.query(SELECT_BASE + "WHERE id_punto = :id", new MapSqlParameterSource("id", id),
                PuntoServicioRepository::mapRow).stream().findFirst();
    }

    /** Regla de dueño: un productor opera sobre un recinto si tiene al menos un festival en él. */
    public boolean productorTieneFestivalEnRecinto(Long idUsuario, Long idRecinto) {
        String sql = """
                SELECT EXISTS (SELECT 1 FROM festival
                               WHERE id_usuario_productor = :idUsuario AND id_recinto = :idRecinto)
                """;
        var params = new MapSqlParameterSource()
                .addValue("idUsuario", idUsuario)
                .addValue("idRecinto", idRecinto);
        return Boolean.TRUE.equals(jdbc.queryForObject(sql, params, Boolean.class));
    }

    public Long insert(Long idRecinto, String nombre, String tipo, String ubicacionGeoJson) {
        String sql = """
                INSERT INTO punto_servicio (id_recinto, nombre, tipo, ubicacion)
                VALUES (:idRecinto, :nombre, :tipo, ST_GeomFromGeoJSON(:ubicacion))
                RETURNING id_punto
                """;
        var params = new MapSqlParameterSource()
                .addValue("idRecinto", idRecinto)
                .addValue("nombre", nombre)
                .addValue("tipo", tipo)
                .addValue("ubicacion", ubicacionGeoJson);
        return jdbc.queryForObject(sql, params, Long.class);
    }

    /** Devuelve filas afectadas (0 = no existe). El recinto no cambia. */
    public int update(Long id, String nombre, String tipo, String ubicacionGeoJson) {
        String sql = """
                UPDATE punto_servicio
                SET nombre = :nombre,
                    tipo = :tipo,
                    ubicacion = ST_GeomFromGeoJSON(:ubicacion)
                WHERE id_punto = :id
                """;
        var params = new MapSqlParameterSource()
                .addValue("id", id)
                .addValue("nombre", nombre)
                .addValue("tipo", tipo)
                .addValue("ubicacion", ubicacionGeoJson);
        return jdbc.update(sql, params);
    }

    public int delete(Long id) {
        return jdbc.update("DELETE FROM punto_servicio WHERE id_punto = :id", new MapSqlParameterSource("id", id));
    }

    private static PuntoServicio mapRow(ResultSet rs, int i) throws SQLException {
        return new PuntoServicio(rs.getLong("id_punto"), rs.getLong("id_recinto"), rs.getString("nombre"),
                rs.getString("tipo"), rs.getString("ubicacion"));
    }
}
