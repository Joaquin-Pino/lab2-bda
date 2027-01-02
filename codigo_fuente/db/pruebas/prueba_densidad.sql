/* Pruebas de mv_densidad_zona y su refresco.
Requiere una base cargada con init_all.sql.
Uso:
  docker exec -i festivales-db psql -U festivales_user -d festivales -v ON_ERROR_STOP=1 < codigo_fuente/db/pruebas/prueba_densidad.sql
*/
\set ON_ERROR_STOP on
\pset tuples_only on
\pset format unaligned

CREATE TEMP TABLE resultado (n SERIAL, ok BOOLEAN, caso TEXT);

CREATE FUNCTION pg_temp.verificar(p_caso TEXT, p_ok BOOLEAN) RETURNS VOID AS $$
    INSERT INTO resultado (ok, caso) VALUES (COALESCE(p_ok, FALSE), p_caso);
$$ LANGUAGE sql;

SELECT pg_temp.verificar(
    'la vista contiene accesos de demostración',
    (SELECT count(*) > 0 FROM mv_densidad_zona)
);

SELECT pg_temp.verificar(
    'la clave única permite refresco concurrente',
    EXISTS (
        SELECT 1
        FROM pg_indexes
        WHERE schemaname = current_schema()
          AND indexname = 'uq_mv_densidad_zona_hora'
          AND indexdef ILIKE '%UNIQUE%'
    )
);

SELECT fn_refrescar_densidad_zona();
SELECT pg_temp.verificar('el refresco concurrente termina', TRUE);

SELECT pg_temp.verificar(
    'cantidad agregada coincide con ingreso_zona',
    (SELECT d.cantidad_ingresos = (
                SELECT count(*)
                FROM ingreso_zona iz
                JOIN ticket tk ON tk.id_ticket = iz.id_ticket
                JOIN tipo_entrada te ON te.id_tipo_entrada = tk.id_tipo_entrada
                WHERE te.id_festival = d.id_festival
                  AND iz.id_zona = d.id_zona
                  AND date_trunc('hour', iz.fecha AT TIME ZONE 'America/Santiago') = d.hora
            )
     FROM mv_densidad_zona d
     ORDER BY d.cantidad_ingresos DESC
     LIMIT 1)
);

SELECT pg_temp.verificar(
    'densidad y porcentaje usan área real y capacidad de zona',
    (SELECT abs(d.ingresos_por_100m2
                - round(d.cantidad_ingresos::numeric * 100 / ST_Area(z.area::geography)::numeric, 2)) < 0.01
            AND abs(d.porcentaje_capacidad
                - round(d.cantidad_ingresos::numeric * 100 / z.capacidad, 2)) < 0.01
     FROM mv_densidad_zona d
     JOIN zona z ON z.id_zona = d.id_zona
     ORDER BY d.cantidad_ingresos DESC
     LIMIT 1)
);

SELECT pg_temp.verificar(
    'la demostración contiene los cinco niveles de densidad',
    (SELECT array_agg(nivel ORDER BY nivel) = ARRAY['ALTO', 'BAJO', 'MEDIO', 'MUY_ALTO', 'MUY_BAJO']
     FROM (SELECT DISTINCT nivel FROM mv_densidad_zona) niveles)
);

SELECT pg_temp.verificar(
    'hay un periodo con medición para todas las zonas del recinto de demo',
    EXISTS (
        SELECT 1
        FROM mv_densidad_zona d
        JOIN festival f ON f.id_festival = d.id_festival
        WHERE f.nombre = 'Festival Cordillera'
        GROUP BY d.id_festival, d.hora, f.id_recinto
        HAVING count(DISTINCT d.id_zona) = (
            SELECT count(*) FROM zona z WHERE z.id_recinto = f.id_recinto
        )
    )
);

SELECT CASE WHEN ok THEN 'OK     ' ELSE 'FALLA  ' END || caso
FROM resultado
ORDER BY n;
SELECT 'RESUMEN: ' || count(*) FILTER (WHERE ok) || ' OK, '
       || count(*) FILTER (WHERE NOT ok) || ' FALLA'
FROM resultado;
