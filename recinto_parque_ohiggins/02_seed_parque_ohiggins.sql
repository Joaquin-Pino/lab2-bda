/* Plano del recinto Parque O'Higgins (Santiago) para el lab 2.
Se ejecuta DESPUÉS de festivales.sql (lab 1) y de 01_modelo_espacial.sql.

- El perímetro es el contorno real del parque, tomado de OpenStreetMap (way 14817188,
  © colaboradores de OpenStreetMap, licencia ODbL) y simplificado con tolerancia de 1,5 m.
- Escenarios, zonas, puntos de servicio y vías son un diseño ficticio del grupo, ubicado sobre
  áreas abiertas reales del parque (la Elipse y las explanadas sur y oriente) sin pisar edificios.
- Coordenadas en SRID 4326, orden [lon, lat] (GeoJSON). Distancias en metros: ::geography o 32719.
- Reutiliza el recinto "Parque Central Santiago" del seed del lab 1 (con sus festivales Cordillera
  y Verano) y lo renombra; los otros dos recintos quedan sin plano.
*/
\set ON_ERROR_STOP on

-- Recinto: nombre real y perímetro
UPDATE recinto
SET nombre = 'Parque O''Higgins',
    direccion = 'Parque O''Higgins, Santiago, Región Metropolitana',
    perimetro = ST_GeomFromText('POLYGON((-70.663604 -33.458922,-70.663452 -33.45875,-70.663446 -33.4587,-70.663402 -33.458655,-70.660806 -33.458488,-70.660623 -33.458583,-70.66035 -33.458645,-70.660316 -33.458687,-70.660275 -33.458692,-70.660223 -33.458639,-70.660058 -33.458595,-70.659807 -33.45842,-70.657847 -33.458284,-70.657771 -33.458346,-70.657827 -33.460006,-70.657945 -33.460092,-70.658037 -33.460241,-70.658254 -33.460312,-70.658477 -33.460502,-70.65852 -33.460616,-70.658509 -33.460716,-70.658473 -33.460782,-70.658305 -33.460911,-70.658129 -33.46093,-70.657957 -33.460851,-70.657423 -33.460924,-70.657399 -33.461045,-70.657346 -33.461951,-70.657108 -33.464388,-70.657011 -33.464387,-70.656956 -33.465104,-70.656981 -33.465166,-70.657029 -33.465206,-70.657129 -33.465223,-70.657179 -33.465189,-70.657251 -33.465232,-70.657161 -33.465341,-70.656979 -33.465449,-70.656896 -33.465576,-70.656877 -33.466313,-70.656935 -33.466412,-70.65817 -33.466429,-70.658254 -33.466496,-70.65821 -33.467805,-70.656858 -33.46776,-70.656863 -33.467883,-70.656935 -33.468057,-70.657225 -33.468464,-70.657277 -33.468592,-70.65731 -33.469896,-70.657401 -33.469966,-70.659212 -33.470063,-70.659396 -33.469809,-70.659962 -33.469833,-70.660114 -33.470108,-70.663052 -33.470274,-70.663251 -33.470105,-70.663411 -33.46704,-70.663506 -33.464241,-70.663735 -33.458926,-70.663604 -33.458922))', 4326)
WHERE nombre = 'Parque Central Santiago';

-- Escenarios: los dos del lab 1 reciben su polígono y se agrega uno nuevo
UPDATE escenario SET area = ST_GeomFromText('POLYGON((-70.662448 -33.469375,-70.66191 -33.469382,-70.661906 -33.469156,-70.662443 -33.469149,-70.662448 -33.469375))', 4326)
WHERE nombre = 'Escenario Alternativo' AND id_recinto = (SELECT id_recinto FROM recinto WHERE nombre = 'Parque O''Higgins');
UPDATE escenario SET area = ST_GeomFromText('POLYGON((-70.660918 -33.459701,-70.660273 -33.459709,-70.660269 -33.459484,-70.660914 -33.459475,-70.660918 -33.459701))', 4326)
WHERE nombre = 'Escenario Principal' AND id_recinto = (SELECT id_recinto FROM recinto WHERE nombre = 'Parque O''Higgins');
INSERT INTO escenario (id_recinto, nombre, capacidad_maxima, area)
SELECT id_recinto, 'Escenario Oriente', 3000, ST_GeomFromText('POLYGON((-70.658712 -33.468162,-70.658443 -33.468166,-70.658434 -33.46767,-70.658703 -33.467666,-70.658712 -33.468162))', 4326)
FROM recinto WHERE nombre = 'Parque O''Higgins';

-- Zonas de acceso (los permisos por tipo de entrada los carga la Persona 3)
INSERT INTO zona (id_recinto, nombre, tipo, capacidad, area)
SELECT r.id_recinto, v.nombre, v.tipo, v.capacidad, ST_GeomFromText(v.wkt, 4326)
FROM (VALUES
    ('Backstage Principal', 'BACKSTAGE', 300, 'POLYGON((-70.660967 -33.459429,-70.660214 -33.459439,-70.660206 -33.459034,-70.660959 -33.459024,-70.660967 -33.459429))'),
    ('Backstage Sur', 'BACKSTAGE', 200, 'POLYGON((-70.662542 -33.469779,-70.661832 -33.469789,-70.661825 -33.469428,-70.662535 -33.469419,-70.662542 -33.469779))'),
    ('General Elipse', 'GENERAL', 20000, 'POLYGON((-70.660533 -33.464891,-70.658973 -33.464912,-70.658898 -33.460945,-70.660178 -33.460387,-70.660447 -33.460383,-70.660533 -33.464891))'),
    ('General Oriente', 'GENERAL', 3000, 'POLYGON((-70.659533 -33.468873,-70.65878 -33.468883,-70.658742 -33.466899,-70.659495 -33.466889,-70.659533 -33.468873))'),
    ('General Sur', 'GENERAL', 9000, 'POLYGON((-70.663196 -33.469094,-70.662765 -33.4691,-70.662758 -33.468739,-70.661575 -33.468755,-70.661582 -33.469116,-70.660829 -33.469126,-70.660796 -33.467413,-70.663163 -33.467381,-70.663196 -33.469094))'),
    ('VIP Elipse', 'VIP', 2500, 'POLYGON((-70.661038 -33.46033,-70.660177 -33.460342,-70.660166 -33.459756,-70.661027 -33.459744,-70.661038 -33.46033))'),
    ('VIP Sur', 'VIP', 1200, 'POLYGON((-70.662765 -33.4691,-70.661582 -33.469116,-70.661575 -33.468755,-70.662758 -33.468739,-70.662765 -33.4691))')
) AS v(nombre, tipo, capacidad, wkt)
JOIN recinto r ON r.nombre = 'Parque O''Higgins';

-- Puntos de servicio: comida, primeros auxilios y salidas de emergencia (2 m dentro del perímetro)
INSERT INTO punto_servicio (id_recinto, nombre, tipo, ubicacion)
SELECT r.id_recinto, v.nombre, v.tipo, ST_GeomFromText(v.wkt, 4326)
FROM (VALUES
    ('Comida Elipse Oriente', 'COMIDA', 'POINT(-70.659004 -33.462567)'),
    ('Comida Elipse Poniente', 'COMIDA', 'POINT(-70.660426 -33.46381)'),
    ('Comida Oriente', 'COMIDA', 'POINT(-70.659391 -33.467071)'),
    ('Comida Sur Oriente', 'COMIDA', 'POINT(-70.660914 -33.467952)'),
    ('Comida Sur Poniente', 'COMIDA', 'POINT(-70.663066 -33.467923)'),
    ('Comida VIP Elipse', 'COMIDA', 'POINT(-70.66025 -33.460206)'),
    ('Primeros Auxilios Elipse', 'PRIMEROS_AUXILIOS', 'POINT(-70.658987 -33.461665)'),
    ('Primeros Auxilios Oriente', 'PRIMEROS_AUXILIOS', 'POINT(-70.659423 -33.468739)'),
    ('Primeros Auxilios Sur', 'PRIMEROS_AUXILIOS', 'POINT(-70.663085 -33.468915)'),
    ('Salida Norte', 'SALIDA_EMERGENCIA', 'POINT(-70.660585 -33.45861)'),
    ('Salida Oriente', 'SALIDA_EMERGENCIA', 'POINT(-70.657417 -33.461106)'),
    ('Salida Poniente', 'SALIDA_EMERGENCIA', 'POINT(-70.663453 -33.465165)'),
    ('Salida Sur', 'SALIDA_EMERGENCIA', 'POINT(-70.663044 -33.470255)'),
    ('Salida Suroriente', 'SALIDA_EMERGENCIA', 'POINT(-70.660579 -33.470116)')
) AS v(nombre, tipo, wkt)
JOIN recinto r ON r.nombre = 'Parque O''Higgins';

-- Vías de evacuación: cada una termina en una salida
INSERT INTO via_evacuacion (id_recinto, nombre, ancho_m, trazado)
SELECT r.id_recinto, v.nombre, v.ancho_m, ST_GeomFromText(v.wkt, 4326)
FROM (VALUES
    ('Vía Elipse Norte', 6, 'LINESTRING(-70.6604 -33.460745,-70.661092 -33.460375,-70.661119 -33.458931,-70.660585 -33.45861)'),
    ('Vía Elipse Oriente', 6, 'LINESTRING(-70.6589 -33.461053,-70.657417 -33.461106)'),
    ('Vía Elipse Poniente', 6, 'LINESTRING(-70.660536 -33.465072,-70.662043 -33.465096,-70.663453 -33.465165)'),
    ('Vía Oriente', 6, 'LINESTRING(-70.659208 -33.468787,-70.660192 -33.469585,-70.660579 -33.470116)'),
    ('Vía Sur', 6, 'LINESTRING(-70.662965 -33.468286,-70.662935 -33.469548,-70.663044 -33.470255)')
) AS v(nombre, ancho_m, wkt)
JOIN recinto r ON r.nombre = 'Parque O''Higgins';

-- Verificación: si alguien edita una coordenada y la saca del parque, la carga falla aquí
DO $$
DECLARE v_malos TEXT;
BEGIN
    WITH r AS (SELECT id_recinto, perimetro FROM recinto WHERE nombre = 'Parque O''Higgins'),
    todo AS (
        SELECT 'escenario ' || nombre AS n, area AS g FROM escenario WHERE id_recinto = (SELECT id_recinto FROM r)
        UNION ALL SELECT 'zona ' || nombre, area FROM zona WHERE id_recinto = (SELECT id_recinto FROM r)
        UNION ALL SELECT 'punto ' || nombre, ubicacion FROM punto_servicio WHERE id_recinto = (SELECT id_recinto FROM r)
        UNION ALL SELECT 'vía ' || nombre, trazado FROM via_evacuacion WHERE id_recinto = (SELECT id_recinto FROM r))
    SELECT string_agg(n, ', ') INTO v_malos FROM todo
    WHERE g IS NULL OR NOT ST_IsValid(g) OR NOT ST_Covers((SELECT perimetro FROM r), g);
    IF v_malos IS NOT NULL THEN
        RAISE EXCEPTION 'Plano Parque O''Higgins: geometrías inválidas o fuera del perímetro: %', v_malos;
    END IF;
END $$;
