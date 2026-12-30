/* Pruebas de fn_cercanos (Persona 2). Solo lee: no modifica datos.
Requiere la base cargada con init_all.sql (recinto "Parque O'Higgins" con su plano).

Uso (con el contenedor del compose levantado):
  docker exec -i festivales-db psql -U festivales_user -d festivales -v ON_ERROR_STOP=1 < codigo_fuente/db/pruebas/prueba_cercanos.sql

La última línea es "RESUMEN: N OK, M FALLA". Las distancias esperadas se calculan aquí, de forma independiente
(UTM 19S y fuerza bruta sobre todas las filas), así que siguen valiendo cuando se refine el plano.
*/
\set ON_ERROR_STOP on
\pset tuples_only on
\pset format unaligned

CREATE TEMP TABLE resultado (n SERIAL, ok BOOLEAN, caso TEXT);

CREATE FUNCTION pg_temp.verificar(p_caso TEXT, p_ok BOOLEAN) RETURNS VOID AS $$
    INSERT INTO resultado (ok, caso) VALUES (COALESCE(p_ok, FALSE), p_caso);
$$ LANGUAGE sql;

-- Recintos de prueba
CREATE TEMP TABLE ctx AS
SELECT (SELECT id_recinto FROM recinto WHERE nombre = 'Parque O''Higgins') AS parque,
       (SELECT id_recinto FROM recinto WHERE id_recinto NOT IN (SELECT id_recinto FROM escenario WHERE area IS NOT NULL)
         ORDER BY id_recinto LIMIT 1) AS sin_plano;

-- 1. Devuelve una fila por categoría
SELECT pg_temp.verificar('devuelve las 3 categorías',
    (SELECT array_agg(categoria::text ORDER BY categoria) = ARRAY['COMIDA','ESCENARIO','PRIMEROS_AUXILIOS']
     FROM fn_cercanos(-33.4625, -70.6595, (SELECT parque FROM ctx))));

-- 2. Centro de la Elipse: el escenario más cercano y su distancia coinciden con el cálculo en UTM 19S (tolerancia 1 m)
SELECT pg_temp.verificar('escenario más cercano al centro de la Elipse, distancia = UTM 19S',
    (SELECT c.id = m.id_escenario AND abs(c.distancia_m - m.d) < 1
     FROM fn_cercanos(-33.4625, -70.6595, (SELECT parque FROM ctx)) c,
          LATERAL (SELECT e.id_escenario,
                          ST_Distance(ST_Transform(e.area, 32719),
                                      ST_Transform(ST_SetSRID(ST_MakePoint(-70.6595, -33.4625), 4326), 32719)) AS d
                   FROM escenario e
                   WHERE e.id_recinto = (SELECT parque FROM ctx) AND e.area IS NOT NULL
                   ORDER BY d LIMIT 1) m
     WHERE c.categoria = 'ESCENARIO'));

-- 3. La distancia viene en metros y no en grados (el escenario más cercano está a decenas o cientos de metros)
SELECT pg_temp.verificar('distancia en metros, no en grados',
    (SELECT distancia_m > 10 FROM fn_cercanos(-33.4625, -70.6595, (SELECT parque FROM ctx)) WHERE categoria = 'ESCENARIO'));

-- 4. Comida y primeros auxilios: coinciden con la búsqueda por fuerza bruta sobre todas las filas
SELECT pg_temp.verificar('comida más cercana = fuerza bruta',
    (SELECT c.id = m.id_punto AND abs(c.distancia_m - m.d) < 0.1
     FROM fn_cercanos(-33.4625, -70.6595, (SELECT parque FROM ctx)) c,
          LATERAL (SELECT id_punto, ST_Distance(ubicacion::geography, ST_SetSRID(ST_MakePoint(-70.6595, -33.4625), 4326)::geography) AS d
                   FROM punto_servicio WHERE id_recinto = (SELECT parque FROM ctx) AND tipo = 'COMIDA'
                   ORDER BY d LIMIT 1) m
     WHERE c.categoria = 'COMIDA'));

SELECT pg_temp.verificar('primeros auxilios más cercano = fuerza bruta',
    (SELECT c.id = m.id_punto AND abs(c.distancia_m - m.d) < 0.1
     FROM fn_cercanos(-33.4625, -70.6595, (SELECT parque FROM ctx)) c,
          LATERAL (SELECT id_punto, ST_Distance(ubicacion::geography, ST_SetSRID(ST_MakePoint(-70.6595, -33.4625), 4326)::geography) AS d
                   FROM punto_servicio WHERE id_recinto = (SELECT parque FROM ctx) AND tipo = 'PRIMEROS_AUXILIOS'
                   ORDER BY d LIMIT 1) m
     WHERE c.categoria = 'PRIMEROS_AUXILIOS'));

-- 5. Desde otro lugar del parque (sur) cambian los más cercanos, no es un resultado fijo
SELECT pg_temp.verificar('desde el sur el escenario más cercano es otro',
    (SELECT (SELECT id FROM fn_cercanos(-33.4690, -70.6620, (SELECT parque FROM ctx)) WHERE categoria = 'ESCENARIO')
         <> (SELECT id FROM fn_cercanos(-33.4600, -70.6605, (SELECT parque FROM ctx)) WHERE categoria = 'ESCENARIO')));

-- 6. Dentro de un escenario la distancia es 0 (se prueba con un punto interno de cada escenario con plano)
SELECT pg_temp.verificar('dentro de un escenario, distancia 0 (' || e.nombre || ')',
    (SELECT c.distancia_m = 0 AND c.id = e.id_escenario
     FROM fn_cercanos(ST_Y(ST_PointOnSurface(e.area)), ST_X(ST_PointOnSurface(e.area)), e.id_recinto) c
     WHERE c.categoria = 'ESCENARIO'))
FROM escenario e
WHERE e.id_recinto = (SELECT parque FROM ctx) AND e.area IS NOT NULL
ORDER BY e.id_escenario;

-- 7. Sobre un puesto de comida la distancia es 0 y es el elegido
SELECT pg_temp.verificar('sobre un puesto de comida, distancia 0',
    (SELECT c.distancia_m = 0 AND c.id = s.id_punto
     FROM fn_cercanos(ST_Y(s.ubicacion), ST_X(s.ubicacion), s.id_recinto) c
     WHERE c.categoria = 'COMIDA'))
FROM (SELECT * FROM punto_servicio WHERE tipo = 'COMIDA' AND id_recinto = (SELECT parque FROM ctx) ORDER BY id_punto LIMIT 1) s;

-- 8. Las salidas de emergencia no cuentan como comida ni como primeros auxilios
SELECT pg_temp.verificar('pegado a una salida de emergencia no se devuelve la salida',
    (SELECT bool_and(c.tipo <> 'SALIDA_EMERGENCIA')
     FROM fn_cercanos(ST_Y(s.ubicacion), ST_X(s.ubicacion), s.id_recinto) c))
FROM (SELECT * FROM punto_servicio WHERE tipo = 'SALIDA_EMERGENCIA' AND id_recinto = (SELECT parque FROM ctx) ORDER BY id_punto LIMIT 1) s;

-- 9. Un punto lejos del parque igual da resultados, con distancias grandes
SELECT pg_temp.verificar('punto lejano: 3 filas y distancias de más de 1 km',
    (SELECT count(*) = 3 AND bool_and(distancia_m > 1000)
     FROM fn_cercanos(-33.30, -70.50, (SELECT parque FROM ctx))));

-- 10. punto_cercano: para un punto fuera de un escenario cae sobre su borde, a la misma distancia
SELECT pg_temp.verificar('punto_cercano del escenario queda sobre el escenario y a la distancia informada',
    (SELECT ST_Intersects(c.geom, c.punto_cercano)
        AND abs(ST_Distance(c.punto_cercano::geography, ST_SetSRID(ST_MakePoint(-70.6595, -33.4625), 4326)::geography) - c.distancia_m) < 0.5
     FROM fn_cercanos(-33.4625, -70.6595, (SELECT parque FROM ctx)) c WHERE c.categoria = 'ESCENARIO'));

-- 11. Recinto sin plano: no devuelve filas de escenario
SELECT pg_temp.verificar('recinto sin plano: sin filas',
    (SELECT count(*) = 0 FROM fn_cercanos(-33.4625, -70.6595, (SELECT sin_plano FROM ctx))));

-- 12. Recinto inexistente: sin filas
SELECT pg_temp.verificar('recinto inexistente: sin filas',
    (SELECT count(*) = 0 FROM fn_cercanos(-33.4625, -70.6595, -1)));

-- 13. Coordenadas fuera de rango: error (el backend las rechaza antes con 400)
DO $$
DECLARE
    v_falla BOOLEAN;
    caso RECORD;
BEGIN
    FOR caso IN SELECT * FROM (VALUES (91.0::float8, 0.0::float8, 'lat > 90'), (-91.0, 0.0, 'lat < -90'),
                                      (0.0, 181.0, 'lon > 180'), (0.0, -181.0, 'lon < -180'),
                                      (NULL, 0.0, 'lat nula')) v(lat, lon, texto)
    LOOP
        v_falla := FALSE;
        BEGIN
            PERFORM * FROM fn_cercanos(caso.lat, caso.lon, 1);
        EXCEPTION WHEN OTHERS THEN
            v_falla := TRUE;
        END;
        PERFORM pg_temp.verificar('coordenadas fuera de rango rechazadas: ' || caso.texto, v_falla);
    END LOOP;
END $$;

-- 14. Lat y lon no están invertidas: con lat/lon cambiados el punto cae en otro lugar del mundo y las distancias son enormes
SELECT pg_temp.verificar('el orden es (lat, lon): invertirlos da distancias de más de 1000 km',
    (SELECT bool_and(distancia_m > 1000000)
     FROM fn_cercanos(-70.6595, -33.4625, (SELECT parque FROM ctx))));

-- Salida
SELECT CASE WHEN ok THEN 'OK     ' ELSE 'FALLA  ' END || caso FROM resultado ORDER BY n;
SELECT 'RESUMEN: ' || count(*) FILTER (WHERE ok) || ' OK, ' || count(*) FILTER (WHERE NOT ok) || ' FALLA' FROM resultado;
