-- Punto de entrada de Docker (docker-entrypoint-initdb.d): carga la base del lab 1 y luego la capa espacial, en orden
\i /db/festivales.sql
\i /db/lab2/01_modelo_espacial.sql
\i /db/lab2/02_seed_parque_ohiggins.sql
\i /db/lab2/03_cercanos.sql
\i /db/lab2/04_control_zonas.sql
\i /db/lab2/05_densidad.sql
\i /db/lab2/06_evacuacion_montaje.sql
