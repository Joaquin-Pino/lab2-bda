/* Control de zonas: ingreso de tickets a las zonas del recinto.
Se ejecuta DESPUÉS de 01_modelo_espacial.sql y 02_seed_parque_ohiggins.sql.

Contiene:
-trg_validar_ingreso_zona: impide registrar un ingreso si el ticket no puede entrar a la zona o si el lector no está dentro de ella (ST_Contains).
-Seed de permisos (tipo_entrada_zona) del Festival Cordillera.
*/
\set ON_ERROR_STOP on


-- 1. TRIGGER: validación de ingreso a zonas

/* Rechaza el ingreso con un mensaje si:
    1. El ticket está anulado o su orden no está pagada.
    2. El ticket todavía no ingresa al recinto (sp_validar_acceso lo deja UTILIZADO).
    3. La zona es de un recinto distinto al del festival del ticket.
    4. El ticket no es válido para el día del ingreso.
    5. El tipo de entrada no tiene permiso para la zona (tipo_entrada_zona).
    6. El punto del lector no está dentro del polígono de la zona.
*/
CREATE OR REPLACE FUNCTION fn_validar_ingreso_zona()
RETURNS TRIGGER AS $$
DECLARE
    t RECORD; -- ticket con su orden, tipo de entrada y festival
    z RECORD; -- zona a la que quiere ingresar
    v_dia DATE := fn_dia_festival(NEW.fecha);
BEGIN
    SELECT tk.estado, tk.id_tipo_entrada, o.estado AS estado_orden,
           te.nombre_tipo, te.fecha AS fecha_entrada,
           f.id_recinto, f.fecha_inicio, f.fecha_fin
    INTO t
    FROM ticket tk
    JOIN orden_compra o  ON o.id_orden = tk.id_orden
    JOIN tipo_entrada te ON te.id_tipo_entrada = tk.id_tipo_entrada
    JOIN festival f      ON f.id_festival = te.id_festival
    WHERE tk.id_ticket = NEW.id_ticket;

    -- Ticket inexistente: se deja pasar para que lo rechace la clave foránea
    IF NOT FOUND THEN
        RETURN NEW;
    END IF;

    SELECT nombre, id_recinto, area INTO z FROM zona WHERE id_zona = NEW.id_zona;

    IF NOT FOUND THEN
        RETURN NEW; -- zona inexistente: también la rechaza la clave foránea
    END IF;

    IF t.estado = 'CANCELADO' OR t.estado_orden <> 'PAGADA' THEN
        RAISE EXCEPTION 'El ticket está anulado';
    END IF;

    IF t.estado <> 'UTILIZADO' THEN
        RAISE EXCEPTION 'El ticket todavía no ingresa al recinto';
    END IF;

    IF t.id_recinto <> z.id_recinto THEN
        RAISE EXCEPTION 'El ticket es de un festival de otro recinto';
    END IF;

    -- fecha_entrada NULL = abono para todo el festival
    IF v_dia NOT BETWEEN t.fecha_inicio AND t.fecha_fin OR t.fecha_entrada <> v_dia THEN
        RAISE EXCEPTION 'El ticket no es válido para ese día';
    END IF;

    IF NOT EXISTS (
        SELECT 1
        FROM tipo_entrada_zona tz
        WHERE tz.id_tipo_entrada = t.id_tipo_entrada AND tz.id_zona = NEW.id_zona
    ) THEN
        RAISE EXCEPTION 'La entrada "%" no tiene permiso para la zona "%"', t.nombre_tipo, z.nombre;
    END IF;

    -- ST_Contains no cuenta el borde: un punto justo sobre el límite se rechaza
    IF NOT ST_Contains(z.area, NEW.ubicacion) THEN
        RAISE EXCEPTION 'El lector está fuera de la zona "%"', z.nombre;
    END IF;

    RETURN NEW;
END;
$$ LANGUAGE plpgsql;

DROP TRIGGER IF EXISTS trg_validar_ingreso_zona ON ingreso_zona;
CREATE TRIGGER trg_validar_ingreso_zona
BEFORE INSERT ON ingreso_zona
FOR EACH ROW
EXECUTE FUNCTION fn_validar_ingreso_zona();


-- 2. SEED: zonas que abre cada tipo de entrada

-- Solo el Festival Cordillera: es el único con entradas en un recinto con plano.
-- Un tipo de entrada sin filas aquí no abre ninguna zona.
INSERT INTO tipo_entrada_zona (id_tipo_entrada, id_zona)
SELECT te.id_tipo_entrada, z.id_zona
FROM (VALUES
    ('General Día Actual', 'GENERAL'),
    ('Pase Completo',      'GENERAL'),
    ('Pase Completo',      'VIP'),
    ('Pase Backstage',     'GENERAL'),
    ('Pase Backstage',     'VIP'),
    ('Pase Backstage',     'BACKSTAGE'),
    ('Meet & Greet',       'GENERAL'),
    ('Meet & Greet',       'VIP'),
    ('Meet & Greet',       'BACKSTAGE')
) AS p(tipo_entrada, tipo_zona)
JOIN festival f      ON f.nombre = 'Festival Cordillera'
JOIN tipo_entrada te ON te.id_festival = f.id_festival AND te.nombre_tipo = p.tipo_entrada
JOIN zona z          ON z.id_recinto = f.id_recinto AND z.tipo = p.tipo_zona
ON CONFLICT DO NOTHING;
