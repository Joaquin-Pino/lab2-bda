import { GeoJSON } from 'react-leaflet';
import L from '../utils/leaflet.js';

/**
 * Marcador de una ubicación GPS simulada. Va dentro de <MapaRecinto>.
 * punto es [lon, lat]: <GeoJSON> lo pasa al orden de Leaflet.
 */
function PuntoLector({ punto }) {
  return (
    <GeoJSON
      key={punto.join()}
      data={{ type: 'Point', coordinates: punto }}
      pointToLayer={(_, latlng) => L.marker(latlng, { interactive: false })}
    />
  );
}

export default PuntoLector;