/* Modelo espacial del lab 2 
Se ejecuta DESPUÉS de festivales.sql (lab 1). SRID 4326 en todas las columnas, orden [lon, lat].
*/
\set ON_ERROR_STOP on

CREATE EXTENSION IF NOT EXISTS postgis;

-- Permite re-ejecutar el script (festivales.sql ya recrea recinto y escenario sin sus columnas espaciales)
DROP TABLE IF EXISTS ingreso_zona, tipo_entrada_zona, via_evacuacion, punto_servicio, zona CASCADE;

ALTER TABLE recinto   ADD COLUMN perimetro geometry(Polygon,4326)
  CONSTRAINT ck_recinto_perimetro_valido CHECK (ST_IsValid(perimetro));
ALTER TABLE escenario ADD COLUMN area geometry(Polygon,4326)  -- NULL = escenario de un recinto sin plano
  CONSTRAINT ck_escenario_area_valida CHECK (ST_IsValid(area));

CREATE TABLE zona (
  id_zona    BIGSERIAL PRIMARY KEY,
  id_recinto BIGINT NOT NULL REFERENCES recinto(id_recinto) ON DELETE CASCADE,
  nombre     VARCHAR(120) NOT NULL,
  tipo       VARCHAR(20)  NOT NULL CHECK (tipo IN ('GENERAL','VIP','BACKSTAGE')),
  area       geometry(Polygon,4326) NOT NULL CONSTRAINT ck_zona_area_valida CHECK (ST_IsValid(area)),
  capacidad  INT NOT NULL CHECK (capacidad > 0),
  UNIQUE (id_recinto, nombre)
);

CREATE TABLE punto_servicio (
  id_punto   BIGSERIAL PRIMARY KEY,
  id_recinto BIGINT NOT NULL REFERENCES recinto(id_recinto) ON DELETE CASCADE,
  nombre     VARCHAR(120) NOT NULL,
  tipo       VARCHAR(30)  NOT NULL CHECK (tipo IN ('COMIDA','PRIMEROS_AUXILIOS','SALIDA_EMERGENCIA')),
  ubicacion  geometry(Point,4326) NOT NULL
);

CREATE TABLE via_evacuacion (
  id_via     BIGSERIAL PRIMARY KEY,
  id_recinto BIGINT NOT NULL REFERENCES recinto(id_recinto) ON DELETE CASCADE,
  nombre     VARCHAR(120) NOT NULL,
  trazado    geometry(LineString,4326) NOT NULL,
  ancho_m    NUMERIC(5,1) NOT NULL DEFAULT 4 CHECK (ancho_m > 0)
);

-- Permisos de acceso (lógica: Persona 3)
CREATE TABLE tipo_entrada_zona (
  id_tipo_entrada BIGINT REFERENCES tipo_entrada(id_tipo_entrada) ON DELETE CASCADE,
  id_zona         BIGINT REFERENCES zona(id_zona) ON DELETE CASCADE,
  PRIMARY KEY (id_tipo_entrada, id_zona)
);

-- Ingresos a zonas (los escribe la Persona 3, los agrega la Persona 4)
CREATE TABLE ingreso_zona (
  id_ingreso        BIGSERIAL PRIMARY KEY,
  id_ticket         BIGINT NOT NULL REFERENCES ticket(id_ticket) ON DELETE CASCADE,
  id_zona           BIGINT NOT NULL REFERENCES zona(id_zona),
  id_usuario_lector BIGINT REFERENCES usuario(id_usuario) ON DELETE SET NULL,
  ubicacion         geometry(Point,4326) NOT NULL,
  fecha             TIMESTAMPTZ NOT NULL DEFAULT now()
);

-- Índices GIST obligatorios en toda columna espacial
CREATE INDEX idx_recinto_perimetro ON recinto        USING GIST (perimetro);
CREATE INDEX idx_escenario_area    ON escenario      USING GIST (area);
CREATE INDEX idx_zona_area         ON zona           USING GIST (area);
CREATE INDEX idx_punto_ubicacion   ON punto_servicio USING GIST (ubicacion);
CREATE INDEX idx_via_trazado       ON via_evacuacion USING GIST (trazado);
CREATE INDEX idx_ingreso_ubicacion ON ingreso_zona   USING GIST (ubicacion);
