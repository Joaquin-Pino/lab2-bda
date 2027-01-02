import { useEffect } from 'react';
import { GeoJSON, MapContainer, Pane, TileLayer, Tooltip, useMap, useMapEvents } from 'react-leaflet';
import L from '../utils/leaflet.js';
import { estiloCapa, infoCapa } from '../utils/capasPlano.js';

const CENTRO_SANTIAGO = [-33.4642, -70.6606];

// Orden de dibujo: los números mayores quedan encima. Todos bajo 400, donde Leaflet dibuja lo editable
const NIVEL_CAPA = { recinto: 310, zona: 320, via: 330, escenario: 340, punto: 350 };
const PANE_TOOLTIP = 'mapa-tooltips';

// Encuadra el mapa cuando cambia la extensión del plano (no en cada edición)
function AjustarVista({ plano }) {
  const map = useMap();
  const limites = L.geoJSON(plano).getBounds();
  const extension = limites.isValid() ? limites.toBBoxString() : null;

  useEffect(() => {
    if (!extension) return;
    const [oeste, sur, este, norte] = extension.split(',').map(Number);
    map.fitBounds([[sur, oeste], [norte, este]], { padding: [10, 10] });
  }, [map, extension]);

  return null;
}

// Entrega el clic en el orden de la API: [lon, lat]
function ClicMapa({ onClic }) {
  useMapEvents({ click: ({ latlng }) => onClic([latlng.wrap().lng, latlng.lat]) });
  return null;
}

/**
 * Mapa común del recinto. Es el único lugar que pasa de [lon, lat] (API) a [lat, lon] (Leaflet).
 *
 * - plano: FeatureCollection con properties.capa e id, como GET /recintos/{id}/plano.
 * - estilo: (feature) => opciones de Leaflet; reemplaza el color por capa (ej. densidad o alertas).
 * - onSeleccionar: (feature) => {} al hacer clic en un elemento.
 * - onClicMapa: ([lon, lat]) => {} al hacer clic en cualquier punto (ej. simular el GPS).
 * - children: otros componentes de react-leaflet, como <DibujarPoligono />.
 */
function MapaRecinto({
  plano,
  estilo = estiloCapa,
  onSeleccionar,
  onClicMapa,
  renderTooltip,
  alto = 520,
  children
}) {
  const features = plano?.features ?? [];

  return (
    <MapContainer center={CENTRO_SANTIAGO} zoom={15} zoomSnap={0.5} style={{ height: alto }} className="border rounded">
      <TileLayer
        url="https://tile.openstreetmap.org/{z}/{x}/{y}.png"
        maxZoom={19}
        attribution='&copy; colaboradores de <a href="https://www.openstreetmap.org/copyright">OpenStreetMap</a>'
      />
      {plano && <AjustarVista plano={plano} />}
      {onClicMapa && <ClicMapa onClic={onClicMapa} />}

      <Pane name={PANE_TOOLTIP} style={{ zIndex: 750, pointerEvents: 'none' }} />
      {Object.entries(NIVEL_CAPA).map(([capa, zIndex]) => (
        <Pane key={capa} name={`capa-${capa}`} style={{ zIndex }}>
          {features.filter(f => f.properties.capa === capa).map(feature => (
            // <GeoJSON> no redibuja si cambia su geometría: por eso va dentro de la key
            <GeoJSON
              key={`${feature.properties.id}-${JSON.stringify(feature.geometry)}-${JSON.stringify(feature.properties)}`}
              data={feature}
              style={estilo}
              // snapIgnore: al dibujar, los vértices se ajustan a bordes de zonas y escenarios, no a los puntos
              pointToLayer={(punto, latlng) => L.circleMarker(latlng, { ...estilo(punto), pane: `capa-${capa}`, snapIgnore: true })}
              eventHandlers={{ click: () => onSeleccionar?.(feature) }}
            >
              {capa !== 'recinto' && (
                <Tooltip pane={PANE_TOOLTIP} sticky>
                  {renderTooltip ? renderTooltip(feature) : (
                    <>
                      <strong>{feature.properties.nombre}</strong><br />
                      {infoCapa(feature.properties).nombre}
                      {feature.properties.capacidad && ` · ${feature.properties.capacidad.toLocaleString('es-CL')} personas`}
                    </>
                  )}
                </Tooltip>
              )}
            </GeoJSON>
          ))}
        </Pane>
      ))}
      {children}
    </MapContainer>
  );
}

export default MapaRecinto;
