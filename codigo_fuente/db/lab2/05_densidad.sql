-- Densidad horaria de accesos por zona. Se ejecuta después de 04_control_zonas.sql.
\set ON_ERROR_STOP on

DROP MATERIALIZED VIEW IF EXISTS mv_densidad_zona;

-- El seed de demostración necesita un ticket usado para cada tipo de zona.
DO $$
DECLARE
    v_festival BIGINT := (SELECT id_festival FROM festival WHERE nombre = 'Festival Cordillera');
    v_admin BIGINT := (SELECT id_usuario FROM usuario WHERE email = 'admin1@festivales.cl');
    v_codigo VARCHAR;
    v_resultado VARCHAR;
    v_id_ticket BIGINT;
BEGIN
    IF v_festival IS NULL OR v_admin IS NULL THEN
        RAISE EXCEPTION 'No se encontró el festival o administrador de demostración para la densidad';
    END IF;

    IF NOT EXISTS (
        SELECT 1
        FROM ticket tk
        JOIN tipo_entrada te ON te.id_tipo_entrada = tk.id_tipo_entrada
        WHERE te.id_festival = v_festival
          AND te.nombre_tipo = 'Pase Completo'
          AND tk.estado = 'UTILIZADO'
    ) THEN
        SELECT tk.codigo_unico INTO v_codigo
        FROM ticket tk
        JOIN tipo_entrada te ON te.id_tipo_entrada = tk.id_tipo_entrada
        WHERE te.id_festival = v_festival AND te.nombre_tipo = 'Pase Completo'
          AND tk.estado = 'VIGENTE'
        ORDER BY tk.id_ticket
        LIMIT 1;
        IF v_codigo IS NULL THEN
            RAISE EXCEPTION 'No hay un Pase Completo vigente para generar accesos de densidad';
        END IF;
        CALL sp_validar_acceso(v_codigo, v_festival, v_admin, v_resultado, v_id_ticket);
    END IF;

    IF NOT EXISTS (
        SELECT 1
        FROM ticket tk
        JOIN tipo_entrada te ON te.id_tipo_entrada = tk.id_tipo_entrada
        WHERE te.id_festival = v_festival
          AND te.nombre_tipo = 'Pase Backstage'
          AND tk.estado = 'UTILIZADO'
    ) THEN
        SELECT tk.codigo_unico INTO v_codigo
        FROM ticket tk
        JOIN tipo_entrada te ON te.id_tipo_entrada = tk.id_tipo_entrada
        WHERE te.id_festival = v_festival AND te.nombre_tipo = 'Pase Backstage'
          AND tk.estado = 'VIGENTE'
        ORDER BY tk.id_ticket
        LIMIT 1;
        IF v_codigo IS NULL THEN
            RAISE EXCEPTION 'No hay un Pase Backstage vigente para generar accesos de densidad';
        END IF;
        CALL sp_validar_acceso(v_codigo, v_festival, v_admin, v_resultado, v_id_ticket);
    END IF;
END $$;

-- Datos sintéticos en horas de shows, con más flujo en algunas zonas para demostrar los cinco niveles.
WITH objetivos AS (
    SELECT *
    FROM (VALUES
        ('General Elipse',       2000),
        ('General Oriente',       900),
        ('General Sur',          5000),
        ('VIP Elipse',           2050),
        ('VIP Sur',              1100),
        ('Backstage Principal',    70),
        ('Backstage Sur',          60)
    ) AS v(nombre, cantidad)
),
referencias AS (
    SELECT
        f.id_festival,
        z.id_zona,
        z.nombre,
        z.tipo,
        z.area,
        p.id_presentacion,
        p.fecha_hora_inicio,
        o.cantidad,
        CASE WHEN z.tipo = 'BACKSTAGE' THEN backstage.id_ticket ELSE completo.id_ticket END AS id_ticket,
        admin.id_usuario AS id_usuario_lector
    FROM festival f
    JOIN zona z ON z.id_recinto = f.id_recinto
    JOIN objetivos o ON o.nombre = z.nombre
    JOIN presentacion p ON p.id_festival = f.id_festival
    JOIN usuario admin ON admin.email = 'admin1@festivales.cl'
    LEFT JOIN LATERAL (
        SELECT tk.id_ticket
        FROM ticket tk
        JOIN tipo_entrada te ON te.id_tipo_entrada = tk.id_tipo_entrada
        WHERE te.id_festival = f.id_festival
          AND te.nombre_tipo = 'Pase Completo'
          AND tk.estado = 'UTILIZADO'
        ORDER BY tk.id_ticket
        LIMIT 1
    ) completo ON TRUE
    LEFT JOIN LATERAL (
        SELECT tk.id_ticket
        FROM ticket tk
        JOIN tipo_entrada te ON te.id_tipo_entrada = tk.id_tipo_entrada
        WHERE te.id_festival = f.id_festival
          AND te.nombre_tipo = 'Pase Backstage'
          AND tk.estado = 'UTILIZADO'
        ORDER BY tk.id_ticket
        LIMIT 1
    ) backstage ON TRUE
    WHERE f.nombre = 'Festival Cordillera'
      AND (p.fecha_hora_inicio AT TIME ZONE 'America/Santiago')::date = fn_dia_festival(now())
      AND EXTRACT(HOUR FROM p.fecha_hora_inicio AT TIME ZONE 'America/Santiago') IN (18, 20)
),
eventos AS (
    SELECT
        r.id_ticket,
        r.id_zona,
        r.id_usuario_lector,
        ((date_trunc('hour', r.fecha_hora_inicio AT TIME ZONE 'America/Santiago')
          + ((punto.path[1] - 1) % 3600) * interval '1 second') AT TIME ZONE 'America/Santiago') AS fecha,
        punto.geom AS ubicacion
    FROM referencias r
    CROSS JOIN LATERAL ST_DumpPoints(
        ST_GeneratePoints(r.area, r.cantidad, (r.id_zona * 100 + r.id_presentacion)::integer)
    ) AS punto
)
INSERT INTO ingreso_zona (id_ticket, id_zona, id_usuario_lector, ubicacion, fecha)
SELECT e.id_ticket, e.id_zona, e.id_usuario_lector, e.ubicacion, e.fecha
FROM eventos e
WHERE e.id_ticket IS NOT NULL
  AND NOT EXISTS (
      SELECT 1
      FROM ingreso_zona existente
      WHERE existente.id_ticket = e.id_ticket
        AND existente.id_zona = e.id_zona
        AND existente.fecha = e.fecha
        AND ST_Equals(existente.ubicacion, e.ubicacion)
  );

CREATE MATERIALIZED VIEW mv_densidad_zona AS
WITH agregados AS (
    SELECT f.id_festival,
           z.id_zona,
           date_trunc('hour', iz.fecha AT TIME ZONE 'America/Santiago') AS hora,
           count(*)::bigint AS cantidad_ingresos,
           ST_Area(z.area::geography) AS area_m2,
           z.capacidad
    FROM ingreso_zona iz
    JOIN ticket tk ON tk.id_ticket = iz.id_ticket
    JOIN tipo_entrada te ON te.id_tipo_entrada = tk.id_tipo_entrada
    JOIN festival f ON f.id_festival = te.id_festival
    JOIN zona z ON z.id_zona = iz.id_zona AND z.id_recinto = f.id_recinto
    GROUP BY f.id_festival, z.id_zona,
             date_trunc('hour', iz.fecha AT TIME ZONE 'America/Santiago'),
             z.area, z.capacidad
),
metricas AS (
    SELECT id_festival,
           id_zona,
           hora,
           cantidad_ingresos,
           area_m2,
           capacidad,
           round(cantidad_ingresos::numeric * 100 / NULLIF(area_m2::numeric, 0), 2) AS ingresos_por_100m2,
           round(cantidad_ingresos * 100.0 / capacidad, 2) AS porcentaje_capacidad
    FROM agregados
)
SELECT id_festival,
       id_zona,
       hora,
       cantidad_ingresos,
       area_m2,
       capacidad,
       ingresos_por_100m2,
       porcentaje_capacidad,
       CASE
           WHEN porcentaje_capacidad < 25 THEN 'MUY_BAJO'
           WHEN porcentaje_capacidad < 50 THEN 'BAJO'
           WHEN porcentaje_capacidad < 80 THEN 'MEDIO'
           WHEN porcentaje_capacidad < 90 THEN 'ALTO'
           ELSE 'MUY_ALTO'
       END AS nivel
FROM metricas;

CREATE UNIQUE INDEX uq_mv_densidad_zona_hora
    ON mv_densidad_zona (id_festival, id_zona, hora);

CREATE OR REPLACE FUNCTION fn_refrescar_densidad_zona()
RETURNS void
LANGUAGE plpgsql
AS $$
BEGIN
    REFRESH MATERIALIZED VIEW CONCURRENTLY mv_densidad_zona;
END;
$$;
