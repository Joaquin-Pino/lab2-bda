package cl.grupo3.lab1.repository;

import java.util.List;

import cl.grupo3.lab1.dto.PermisoZonaResponse;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

/** Permisos de zona por tipo de entrada (tabla tipo_entrada_zona). */
@Repository
public class PermisoZonaRepository {

    private final NamedParameterJdbcTemplate jdbc;

    public PermisoZonaRepository(NamedParameterJdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    /** Todas las zonas del recinto del festival, marcando las que abre el tipo de entrada. */
    public List<PermisoZonaResponse> findByTipoEntrada(Long idTipoEntrada) {
        String sql = """
                SELECT z.id_zona, z.nombre, z.tipo, tz.id_zona IS NOT NULL AS permitida
                FROM tipo_entrada te
                JOIN festival f ON f.id_festival = te.id_festival
                JOIN zona z ON z.id_recinto = f.id_recinto
                LEFT JOIN tipo_entrada_zona tz
                       ON tz.id_tipo_entrada = te.id_tipo_entrada AND tz.id_zona = z.id_zona
                WHERE te.id_tipo_entrada = :id
                ORDER BY z.nombre
                """;
        return jdbc.query(sql, new MapSqlParameterSource("id", idTipoEntrada),
                (rs, i) -> new PermisoZonaResponse(rs.getLong("id_zona"), rs.getString("nombre"),
                        rs.getString("tipo"), rs.getBoolean("permitida")));
    }

    public void deleteByTipoEntrada(Long idTipoEntrada) {
        jdbc.update("DELETE FROM tipo_entrada_zona WHERE id_tipo_entrada = :id",
                new MapSqlParameterSource("id", idTipoEntrada));
    }

    public void insert(Long idTipoEntrada, Long idZona) {
        String sql = """
                INSERT INTO tipo_entrada_zona (id_tipo_entrada, id_zona)
                VALUES (:idTipoEntrada, :idZona)
                ON CONFLICT DO NOTHING
                """;
        jdbc.update(sql, new MapSqlParameterSource()
                .addValue("idTipoEntrada", idTipoEntrada)
                .addValue("idZona", idZona));
    }
}