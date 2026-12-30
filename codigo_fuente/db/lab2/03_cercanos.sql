/* ¿Qué tengo cerca? Escenario, puesto de comida y punto de primeros auxilios más cercanos a un asistente.
Se ejecuta DESPUÉS de 01_modelo_espacial.sql y 02_seed_parque_ohiggins.sql.

Contiene:
   - fn_cercanos: uno por categoría (escenario, comida, primeros auxilios), con la distancia en metros.
*/
\set ON_ERROR_STOP on

-- 1. FUNCIÓN fn_cercanos

/* Devuelve como máximo 3 filas, una por categoría. Si el recinto no tiene elementos de una categoría
   (por ejemplo, escenarios sin polígono), esa fila no aparece.
    - categoria: ESCENARIO, COMIDA o PRIMEROS_AUXILIOS.
    - id, nombre y tipo del elemento más cercano (tipo = categoría).
    - distancia_m: metros hasta el elemento (::geography, nunca grados). 0 si el asistente está dentro del escenario.
    - geom: geometría del elemento, para dibujarlo.
    - punto_cercano: punto del elemento más cercano al asistente (el borde, si es un escenario), donde termina la línea del mapa.

   Cómo se elige: el operador <-> usa el índice GIST y trae los candidatos más cercanos. <-> mide en grados,
   así que no es exacto en metros: se toman 5 candidatos y se ordena el resultado final por distancia real en metros.

   Parámetros en el orden de la API: lat, lon (la consulta se arma con [lon, lat] en PostGIS).
*/
CREATE OR REPLACE FUNCTION fn_cercanos(p_lat DOUBLE PRECISION, p_lon DOUBLE PRECISION, p_id_recinto BIGINT)
RETURNS TABLE (
    categoria     VARCHAR,
    id            BIGINT,
    nombre        VARCHAR,
    tipo          VARCHAR,
    distancia_m   NUMERIC,
    geom          geometry,
    punto_cercano geometry
) AS $$
DECLARE
    v_punto geometry;
BEGIN
    IF p_lat IS NULL OR p_lon IS NULL OR p_lat NOT BETWEEN -90 AND 90 OR p_lon NOT BETWEEN -180 AND 180 THEN
        RAISE EXCEPTION 'Coordenadas fuera de rango: lat debe estar entre -90 y 90, y lon entre -180 y 180';
    END IF;

    v_punto := ST_SetSRID(ST_MakePoint(p_lon, p_lat), 4326);

    RETURN QUERY
    SELECT 'ESCENARIO'::VARCHAR, c.id_escenario, c.nombre, 'ESCENARIO'::VARCHAR,
           ROUND(ST_Distance(c.area::geography, v_punto::geography)::NUMERIC, 1),
           c.area, ST_ClosestPoint(c.area, v_punto)
    FROM (
        SELECT e.id_escenario, e.nombre, e.area
        FROM escenario e
        WHERE e.id_recinto = p_id_recinto AND e.area IS NOT NULL
        ORDER BY e.area <-> v_punto
        LIMIT 5
    ) c
    ORDER BY ST_Distance(c.area::geography, v_punto::geography)
    LIMIT 1;

    RETURN QUERY
    SELECT p.categoria, p.id_punto, p.nombre, p.tipo,
           ROUND(ST_Distance(p.ubicacion::geography, v_punto::geography)::NUMERIC, 1),
           p.ubicacion, ST_ClosestPoint(p.ubicacion, v_punto)
    FROM (
        SELECT 'COMIDA'::VARCHAR AS categoria, s.id_punto, s.nombre, s.tipo, s.ubicacion
        FROM punto_servicio s
        WHERE s.id_recinto = p_id_recinto AND s.tipo = 'COMIDA'
        ORDER BY s.ubicacion <-> v_punto
        LIMIT 5
    ) p
    ORDER BY ST_Distance(p.ubicacion::geography, v_punto::geography)
    LIMIT 1;

    RETURN QUERY
    SELECT p.categoria, p.id_punto, p.nombre, p.tipo,
           ROUND(ST_Distance(p.ubicacion::geography, v_punto::geography)::NUMERIC, 1),
           p.ubicacion, ST_ClosestPoint(p.ubicacion, v_punto)
    FROM (
        SELECT 'PRIMEROS_AUXILIOS'::VARCHAR AS categoria, s.id_punto, s.nombre, s.tipo, s.ubicacion
        FROM punto_servicio s
        WHERE s.id_recinto = p_id_recinto AND s.tipo = 'PRIMEROS_AUXILIOS'
        ORDER BY s.ubicacion <-> v_punto
        LIMIT 5
    ) p
    ORDER BY ST_Distance(p.ubicacion::geography, v_punto::geography)
    LIMIT 1;
END;
$$ LANGUAGE plpgsql STABLE;
