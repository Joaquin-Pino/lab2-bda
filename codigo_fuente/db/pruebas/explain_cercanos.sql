/* EXPLAIN ANALYZE de la búsqueda KNN de fn_cercanos, para la diapositiva.
Con las pocas filas del seed el planificador prefiere Seq Scan (leer la tabla entera es más barato que usar el índice).
Se desactiva el Seq Scan solo en esta sesión para mostrar que el operador <-> sí usa el índice GIST.

Uso:
  docker exec -i festivales-db psql -U festivales_user -d festivales < codigo_fuente/db/pruebas/explain_cercanos.sql
*/
SET enable_seqscan = off;

-- Puesto de comida más cercano al centro de la Elipse: usa idx_punto_ubicacion
EXPLAIN (ANALYZE, COSTS OFF, TIMING OFF)
SELECT id_punto, nombre
FROM punto_servicio
WHERE id_recinto = (SELECT id_recinto FROM recinto WHERE nombre = 'Parque O''Higgins') AND tipo = 'COMIDA'
ORDER BY ubicacion <-> ST_SetSRID(ST_MakePoint(-70.6595, -33.4625), 4326)
LIMIT 5;

-- Escenario más cercano: usa idx_escenario_area
EXPLAIN (ANALYZE, COSTS OFF, TIMING OFF)
SELECT id_escenario, nombre
FROM escenario
WHERE id_recinto = (SELECT id_recinto FROM recinto WHERE nombre = 'Parque O''Higgins') AND area IS NOT NULL
ORDER BY area <-> ST_SetSRID(ST_MakePoint(-70.6595, -33.4625), 4326)
LIMIT 5;
