import { useEffect, useState } from 'react';
import { mensajeError } from '../http-common.js';
import recintoService from '../services/recinto.service.js';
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

  useEffect(() => {
    let vigente = true;
    recintoService.obtenerPlano(idRecinto)
      .then(({ data }) => { if (vigente) setPlano(data); })
      .catch(err => { if (vigente) setError(mensajeError(err, "No se pudo cargar el mapa del recinto.")); });
    return () => { vigente = false; };
  }, [idRecinto]);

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

  return (
    <>
      <div className="d-flex flex-wrap align-items-center gap-3 mb-2">
        <button className="btn btn-outline-primary btn-sm" onClick={usarMiUbicacion} disabled={buscandoGps}>
          {buscandoGps ? 'Buscando...' : 'Usar mi ubicación'}
        </button>
        <span className="text-muted small">o haz clic en el mapa para simular dónde estás.</span>
      </div>
      {errorUbicacion && <div className="alert alert-warning py-2">{errorUbicacion}</div>}

      <MapaRecinto plano={plano} alto={420} onClicMapa={elegirUbicacion}>
        {ubicacion && <PuntoLector punto={ubicacion} />}
      </MapaRecinto>
      <LeyendaPlano />
    </>
  );
}

export default CercanosRecinto;
