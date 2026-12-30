import { useEffect, useState } from 'react';
import { mensajeError } from '../http-common.js';
import recintoService from '../services/recinto.service.js';
import MapaRecinto from './MapaRecinto.jsx';
import LeyendaPlano from './LeyendaPlano.jsx';

/**
 * "¿Qué tengo cerca?" de un recinto: mapa con el plano y, a partir de una ubicación, lo más cercano
 * (escenario, comida y primeros auxilios).
 */
function CercanosRecinto({ idRecinto }) {
  const [plano, setPlano] = useState(null);
  const [error, setError] = useState('');

  useEffect(() => {
    let vigente = true;
    recintoService.obtenerPlano(idRecinto)
      .then(({ data }) => { if (vigente) setPlano(data); })
      .catch(err => { if (vigente) setError(mensajeError(err, "No se pudo cargar el mapa del recinto.")); });
    return () => { vigente = false; };
  }, [idRecinto]);

  if (error) return <div className="alert alert-warning">{error}</div>;
  if (!plano) return <p className="text-muted">Cargando mapa...</p>;
  // Un recinto sin plano devuelve un FeatureCollection vacío: no hay nada que mostrar ni buscar
  if (plano.features.length === 0) {
    return <p className="text-muted">Este recinto todavía no tiene plano.</p>;
  }

  return (
    <>
      <MapaRecinto plano={plano} alto={420} />
      <LeyendaPlano />
    </>
  );
}

export default CercanosRecinto;
