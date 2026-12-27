package cl.grupo3.lab1.repository;

import java.util.List;
import java.util.Set;

import cl.grupo3.lab1.exception.BadRequestException;
import com.fasterxml.jackson.databind.JsonNode;
import org.postgresql.util.PSQLException;
import org.springframework.dao.DataAccessException;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Component;

/**
 * Entrada de geometrías GeoJSON, compartida por todos los módulos espaciales. La validación la hace PostGIS.
 *
 * <pre>
 * // Escribir: validar en el servicio y usar el texto devuelto en el SQL con ST_GeomFromGeoJSON(:area)
 * String area = geoJsonHelper.validar(request.area(), "area", GeoJsonHelper.POLYGON);
 * // Leer: ST_AsGeoJSON(area) en el SELECT y un campo String con @JsonRawValue en el DTO de respuesta
 * </pre>
 *
 * Coordenadas siempre en [lon, lat] (SRID 4326).
 */
@Component
public class GeoJsonHelper {

    public static final String POINT = "Point";
    public static final String LINE_STRING = "LineString";
    public static final String POLYGON = "Polygon";

    /** Errores con que PostGIS rechaza un GeoJSON que no puede leer (los demás, como una caída de la BD, siguen siendo 500). */
    private static final Set<String> SQLSTATE_GEOJSON_ILEGIBLE = Set.of("XX000", "22023", "22P02");

    private static final String SQL_REVISAR = """
            SELECT CASE
                     WHEN ST_IsEmpty(g) THEN 'la geometría está vacía'
                     WHEN ST_SRID(g) <> 4326 THEN 'las coordenadas deben estar en WGS84 (SRID 4326)'
                     WHEN ST_NDims(g) <> 2 THEN 'las coordenadas deben ser [lon, lat], sin altura'
                     WHEN ST_XMin(g) < -180 OR ST_XMax(g) > 180 OR ST_YMin(g) < -90 OR ST_YMax(g) > 90
                       THEN 'coordenadas fuera de rango, el orden es [lon, lat]'
                     WHEN NOT ST_IsValid(g) THEN 'la geometría no es válida (por ejemplo, sus bordes se cruzan)'
                   END
            FROM (SELECT ST_GeomFromGeoJSON(:geojson) AS g) AS entrada
            """;

    private final NamedParameterJdbcTemplate jdbc;

    public GeoJsonHelper(NamedParameterJdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    /**
     * Devuelve la geometría como texto, lista para ST_GeomFromGeoJSON. Lanza 400 si falta, no es del tipo
     * esperado o PostGIS no la acepta.
     *
     * @param campo nombre del campo en el JSON, para el mensaje de error
     */
    public String validar(JsonNode geometria, String campo, String tipoEsperado) {
        if (geometria == null || geometria.isNull()) {
            throw new BadRequestException(campo + ": es obligatorio");
        }
        if (!tipoEsperado.equals(geometria.path("type").asText())) {
            throw new BadRequestException(campo + ": debe ser una geometría GeoJSON de tipo " + tipoEsperado);
        }
        String geojson = geometria.toString();
        String problema = revisar(geojson, campo);
        if (problema != null) {
            throw new BadRequestException(campo + ": " + problema);
        }
        return geojson;
    }

    /** null = sin problemas. */
    private String revisar(String geojson, String campo) {
        try {
            List<String> filas = jdbc.queryForList(SQL_REVISAR, new MapSqlParameterSource("geojson", geojson), String.class);
            return filas.getFirst();
        } catch (DataAccessException ex) {
            if (ex.getMostSpecificCause() instanceof PSQLException causa
                    && SQLSTATE_GEOJSON_ILEGIBLE.contains(String.valueOf(causa.getSQLState()))) {
                throw new BadRequestException(campo + ": GeoJSON inválido");
            }
            throw ex;
        }
    }
}
