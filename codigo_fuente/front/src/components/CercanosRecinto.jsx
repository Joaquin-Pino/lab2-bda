import { useEffect, useState } from 'react';
import { GeoJSON, Tooltip } from 'react-leaflet';
import { mensajeError } from '../http-common.js';
import recintoService from '../services/recinto.service.js';
import { formatearDistancia } from '../utils/formato.js';
import { infoCapa } from '../utils/capasPlano.js';
import MapaRecinto from './MapaRecinto.jsx';
import LeyendaPlano from './LeyendaPlano.jsx';
import PuntoLector from './PuntoLector.jsx';

const SIMULAR = 'Puedes hacer clic en el mapa para simular tu ubicación.';

// Motivos de error de navigator.geolocation (GeolocationPositionError.code)
const ERROR_GPS = {
  1: `No diste permiso para usar tu ubicación. ${SIMULAR}`,
  2: `No se pudo determinar tu ubicación. ${SIMULAR}`,
  3: `Tu ubicación tardó demasiado en responder. ${SIMULAR}`,
};

const TITULO_CATEGORIA = {
  ESCENARIO: 'Escenario más cercano',
  COMIDA: 'Comida más cercana',
  PRIMEROS_AUXILIOS: 'Primeros auxilios más cercanos',
};

// Si lo más cercano está a más de esto, la ubicación probablemente no está en el recinto
const LEJOS_M = 2000;

// Línea de la ubicación al punto más cercano de un resultado, en el orden de la API ([lon, lat])
const lineaHasta = (ubicacion, { properties }) => ({
  type: 'Feature',
  geometry: { type: 'LineString', coordinates: [ubicacion, properties.punto_cercano.coordinates] },
});

/**
 * "¿Qué tengo cerca?" de un recinto: mapa con el plano y, a partir de una ubicación, lo más cercano
 * (escenario, comida y primeros auxilios). La ubicación es el GPS del navegador o un clic en el mapa.
 */
function CercanosRecinto({ idRecinto }) {
  const [plano, setPlano] = useState(null);
  const [error, setError] = useState('');
  const [ubicacion, setUbicacion] = useState(null); // [lon, lat], el orden de la API
  const [buscandoGps, setBuscandoGps] = useState(false);
  const [errorUbicacion, setErrorUbicacion] = useState('');
  const [respuesta, setRespuesta] = useState(null); // { para: ubicación consultada, features, error } de /cercanos

  useEffect(() => {
    let vigente = true;
    recintoService.obtenerPlano(idRecinto)
      .then(({ data }) => { if (vigente) setPlano(data); })
      .catch(err => { if (vigente) setError(mensajeError(err, "No se pudo cargar el mapa del recinto.")); });
    return () => { vigente = false; };
  }, [idRecinto]);

  // Cada vez que cambia la ubicación se vuelve a buscar. Si llega una respuesta vieja, se descarta
  useEffect(() => {
    if (!ubicacion) return;
    let vigente = true;
    const [lon, lat] = ubicacion;
    recintoService.obtenerCercanos(idRecinto, lat, lon)
      .then(({ data }) => { if (vigente) setRespuesta({ para: ubicacion, features: data.features }); })
      .catch(err => {
        if (vigente) {
          setRespuesta({ para: ubicacion, features: [], error: mensajeError(err, "No se pudieron buscar los lugares cercanos.") });
        }
      });
    return () => { vigente = false; };
  }, [idRecinto, ubicacion]);

  const elegirUbicacion = (punto) => {
    setErrorUbicacion('');
    setUbicacion(punto);
  };

  const usarMiUbicacion = () => {
    if (!navigator.geolocation) {
      setErrorUbicacion(`Tu navegador no permite obtener la ubicación. ${SIMULAR}`);
      return;
    }
    setErrorUbicacion('');
    setBuscandoGps(true);
    navigator.geolocation.getCurrentPosition(
      ({ coords }) => {
        setBuscandoGps(false);
        elegirUbicacion([coords.longitude, coords.latitude]);
      },
      (err) => {
        setBuscandoGps(false);
        setErrorUbicacion(ERROR_GPS[err.code] ?? `No se pudo obtener tu ubicación. ${SIMULAR}`);
      },
      { enableHighAccuracy: true, timeout: 10000 }
    );
  };

  if (error) return <div className="alert alert-warning">{error}</div>;
  if (!plano) return <p className="text-muted">Cargando mapa...</p>;
  // Un recinto sin plano devuelve un FeatureCollection vacío: no hay nada que mostrar ni buscar
  if (plano.features.length === 0) {
    return <p className="text-muted">Este recinto todavía no tiene plano.</p>;
  }

  // Solo se muestran resultados de la ubicación actual: así una línea nunca sale con datos de otro punto
  const actual = respuesta?.para === ubicacion ? respuesta : null;
  const consultando = ubicacion !== null && actual === null;
  const resultados = actual?.features ?? [];
  const errorCercanos = actual?.error ?? '';
  const lejos = resultados.length > 0 && Math.min(...resultados.map(f => f.properties.distancia_m)) > LEJOS_M;

  return (
    <>
      <div className="d-flex flex-wrap align-items-center gap-3 mb-2">
        <button className="btn btn-outline-primary btn-sm" onClick={usarMiUbicacion} disabled={buscandoGps}>
          {buscandoGps ? 'Buscando...' : 'Usar mi ubicación'}
        </button>
        <span className="text-muted small">o haz clic en el mapa para simular dónde estás.</span>
      </div>
      {errorUbicacion && <div className="alert alert-warning py-2">{errorUbicacion}</div>}
      {errorCercanos && <div className="alert alert-danger py-2">{errorCercanos}</div>}
      {lejos && (
        <div className="alert alert-info py-2">
          Estás lejos del recinto: lo más cercano está a {formatearDistancia(Math.min(...resultados.map(f => f.properties.distancia_m)))}.
        </div>
      )}

      <MapaRecinto plano={plano} alto={420} onClicMapa={elegirUbicacion}>
        {ubicacion && <PuntoLector punto={ubicacion} />}
        {/* Una línea por resultado, con su distancia. No intercepta clics: el mapa sigue simulando el GPS */}
        {resultados.filter(f => f.properties.distancia_m > 0).map(f => (
          <GeoJSON
            key={`${f.properties.categoria}-${f.properties.id}-${ubicacion.join()}`}
            data={lineaHasta(ubicacion, f)}
            style={{ color: infoCapa(f.properties).color, weight: 3, dashArray: '6 6', interactive: false }}
          >
            <Tooltip permanent direction="center">{formatearDistancia(f.properties.distancia_m)}</Tooltip>
          </GeoJSON>
        ))}
      </MapaRecinto>
      <LeyendaPlano />

      {ubicacion && (
        <div className="mt-3">
          <h5>Lo más cercano {consultando && <span className="spinner-border spinner-border-sm ms-2" />}</h5>
          {resultados.length === 0 && !consultando && !errorCercanos && (
            <p className="text-muted">No hay lugares cercanos para mostrar.</p>
          )}
          <ul className="list-group">
            {resultados.map(({ properties }) => (
              <li key={properties.categoria} className="list-group-item d-flex align-items-center gap-3">
                <span
                  className="rounded-circle d-inline-block flex-shrink-0"
                  style={{ width: 14, height: 14, background: infoCapa(properties).color }}
                />
                <div className="flex-grow-1">
                  <div className="small text-muted">{TITULO_CATEGORIA[properties.categoria] ?? properties.categoria}</div>
                  <strong>{properties.nombre}</strong>
                </div>
                <span>
                  {properties.distancia_m === 0 ? 'Estás aquí' : formatearDistancia(properties.distancia_m)}
                </span>
              </li>
            ))}
          </ul>
        </div>
      )}
    </>
  );
}

export default CercanosRecinto;
