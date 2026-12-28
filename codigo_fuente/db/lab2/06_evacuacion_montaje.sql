/* Evacuación y validación de montaje.
Se ejecuta DESPUÉS de 01_modelo_espacial.sql y 02_seed_parque_ohiggins.sql.

Contiene:
   - fn_evacuacion: salida más cercana a cada zona y alerta si queda demasiado lejos (default 150m).
   - trg_validar_montaje: impide un escenario sobre otro escenario o sobre una vía de evacuación.
   - trg_validar_via_montaje: impide trazar una vía sobre un escenario.

Las columnas están en SRID 4326 (grados). Para trabajar en metros se usa ST_Transform(geom, 32719) o ::geography.
*/
\set ON_ERROR_STOP on

-- ======================================================================
-- 1. FUNCIÓN fn_evacuacion
-- ======================================================================

/* Devuelve una fila por cada zona del recinto, con:
    - Identificador, nombre, tipo de la zona.
    - Identificador y nombre de la salida.
    - distancia_min_m: metros desde el borde de la zona más cercano a la salida (la persona mejor ubicada).
    - distancia_max_m: metros desde el punto de la zona más lejano a la salida (la persona peor ubicada).
    - alerta: TRUE si distancia_max_m supera p_max_m, o si el recinto no tiene salidas.
    - linea: segmento entre la zona y su salida, para dibujarlo en el mapa.
*/
CREATE OR REPLACE FUNCTION fn_evacuacion(p_id_recinto BIGINT, p_max_m NUMERIC DEFAULT 150)
RETURNS TABLE (
    id_zona         BIGINT,
    nombre_zona     VARCHAR,
    tipo_zona       VARCHAR,
    id_salida       BIGINT,
    nombre_salida   VARCHAR,
    distancia_min_m NUMERIC,
    distancia_max_m NUMERIC,
    alerta          BOOLEAN,
    area            geometry,
    linea           geometry
)
LANGUAGE sql
STABLE -- función de solo lectura
AS $$
    SELECT z.id_zona,
           z.nombre,
           z.tipo,
           s.id_punto,
           s.nombre,
           -- Distancia mínima y máxima
           round(ST_Distance(zm.geom, s.geom)::numeric, 1),
           round(ST_MaxDistance(zm.geom, s.geom)::numeric, 1),
           -- Alerta: si el recinto no tiene salida, retorna NULL y se convierte a TRUE
           COALESCE(ST_MaxDistance(zm.geom, s.geom) > p_max_m, TRUE),
           z.area,
           -- La línea se calcula en metros y transforma a 4326 para el GEOJson
           ST_Transform(ST_ShortestLine(zm.geom, s.geom), 4326)
    FROM zona z

    -- Para cada zona, agrega como zm la misma forma en metros
    CROSS JOIN LATERAL (
        SELECT ST_Transform(z.area, 32719) AS geom
    ) zm

    -- Para cada zona, agrega la salida más cercana como s. LEFT JOIN para que no desaparezca la zona
    -- si el recinto no tiene saldias
    LEFT JOIN LATERAL (
        SELECT p.id_punto, p.nombre, ST_Transform(p.ubicacion, 32719) AS geom
        FROM punto_servicio p
        WHERE p.id_recinto = z.id_recinto
          AND p.tipo = 'SALIDA_EMERGENCIA'
        -- <-> da la distancia entre ambos, de más cercana a más lejana, se deja la primera
        ORDER BY ST_Transform(p.ubicacion, 32719) <-> zm.geom
        LIMIT 1
    ) s ON TRUE -- ON TRUE, ya que el filtro se hace en la subconsulta

    WHERE z.id_recinto = p_id_recinto
    ORDER BY z.nombre;
$$;

-- ======================================================================
-- 2. TRIGGER: validación de montaje de escenarios
-- ======================================================================

/* Rechaza un escenario cuyo polígono se superponga con otro escenario del mismo recinto
o con el corredor de una vía de evacuación.
*/
CREATE OR REPLACE FUNCTION fn_validar_montaje()
RETURNS TRIGGER AS $$
DECLARE
    v_nombre VARCHAR; -- nombre de escenario o vía
BEGIN
    -- Si el area del polígono no es nula o no es inválida, continuar
    IF NEW.area IS NULL OR NOT ST_IsValid(NEW.area) THEN
        RETURN NEW;
    END IF;

    -- No superponerse con otro escenario del recinto
    SELECT e.nombre
    INTO v_nombre
    FROM escenario e
    WHERE e.id_recinto = NEW.id_recinto
      AND e.id_escenario <> NEW.id_escenario -- no compararse consigo mismo
      AND ST_Intersects(e.area, NEW.area)
    ORDER BY e.nombre
    LIMIT 1;

    -- Si la consulta anterior encontró una fila
    IF FOUND THEN
        RAISE EXCEPTION 'El escenario se superpone con el escenario "%"', v_nombre;
    END IF;

    -- No superponerse con una vía de evacuación.
    SELECT v.nombre
    INTO v_nombre
    FROM via_evacuacion v
    WHERE v.id_recinto = NEW.id_recinto
      -- La vía es una línea sin ancho, por lo que con ST_Buffer se expande a su ancho real,
      -- como crece hacía ambos lados, dividimos el tamaño a la mitad, para que crezca igual a ambos lados
      AND ST_Intersects(ST_Buffer(v.trazado::geography, v.ancho_m / 2), NEW.area::geography)
    ORDER BY v.nombre
    LIMIT 1;

    -- Si la consulta anterior encontró una fila
    IF FOUND THEN
        RAISE EXCEPTION 'El escenario bloquea la vía de evacuación "%"', v_nombre;
    END IF;

    RETURN NEW;
END;
$$ LANGUAGE plpgsql;

DROP TRIGGER IF EXISTS trg_validar_montaje ON escenario;
CREATE TRIGGER trg_validar_montaje
-- Antes de guardar o solo cuando se actualice el polígono o recinto, una vez por cada fila
BEFORE INSERT OR UPDATE OF area, id_recinto ON escenario
FOR EACH ROW
EXECUTE FUNCTION fn_validar_montaje();

-- ======================================================================
-- 3. TRIGGER: validación de vías de evacuación
-- ======================================================================

/* Rechaza una vía cuya línea se superponga con el polígono de un escenario. Evita poder saltarse
la regla del trigger anterior al trazar la vía encima después de crear un escenario.
*/
CREATE OR REPLACE FUNCTION fn_validar_via_montaje()
RETURNS TRIGGER AS $$
DECLARE
    v_nombre VARCHAR;
BEGIN
    SELECT e.nombre
    INTO v_nombre
    FROM escenario e
    WHERE e.id_recinto = NEW.id_recinto
      AND ST_Intersects(ST_Buffer(NEW.trazado::geography, NEW.ancho_m / 2), e.area::geography)
    ORDER BY e.nombre
    LIMIT 1;

    IF FOUND THEN
        RAISE EXCEPTION 'La vía de evacuación pasa por el escenario "%"', v_nombre;
    END IF;

    RETURN NEW;
END;
$$ LANGUAGE plpgsql;

-- ancho_m se incluye porque ensanchar una vía también puede hacerla chocar
DROP TRIGGER IF EXISTS trg_validar_via_montaje ON via_evacuacion;
CREATE TRIGGER trg_validar_via_montaje
BEFORE INSERT OR UPDATE OF trazado, ancho_m, id_recinto ON via_evacuacion
FOR EACH ROW
EXECUTE FUNCTION fn_validar_via_montaje();