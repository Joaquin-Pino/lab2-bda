import { useEffect, useLayoutEffect, useRef } from 'react';
import { useMap } from 'react-leaflet';
import L from '../utils/leaflet.js';

const OPCIONES = { allowSelfIntersection: false, snapDistance: 10 };

/**
 * Dibuja o edita un polígono. Va dentro de <MapaRecinto>.
 *
 * - valor: Polygon GeoJSON o null. Con null se dibuja uno nuevo; con un polígono se editan sus vértices.
 * - onCambio: (polygon) => {} con el Polygon GeoJSON en [lon, lat], listo para enviar a la API.
 *
 * Para volver a dibujar desde cero, basta con pasar valor = null.
 */
function DibujarPoligono({ valor, onCambio, color = '#d63384' }) {
  const map = useMap();
  const capaRef = useRef(null);
  const emitidoRef = useRef(null); // último polígono informado desde aquí
  const recienDibujadoRef = useRef(null);
  const onCambioRef = useRef(onCambio);

  useEffect(() => { onCambioRef.current = onCambio; }, [onCambio]);

  // Al desmontar. Es useLayoutEffect para limpiar antes de que MapContainer destruya el mapa
  useLayoutEffect(() => () => {
    map.pm.disableDraw();
    capaRef.current?.remove();
    capaRef.current = null;
    emitidoRef.current = null;
  }, [map]);

  useEffect(() => {
    // El cambio salió de esta misma capa: ya está dibujada, y rehacerla cortaría el arrastre
    if (valor && valor === emitidoRef.current) return;

    capaRef.current?.remove();
    capaRef.current = null;

    if (valor) {
      const [poligono] = L.geoJSON(valor, { style: { color, weight: 3 } }).getLayers();
      poligono.on('pm:edit', () => {
        emitidoRef.current = poligono.toGeoJSON().geometry;
        onCambioRef.current(emitidoRef.current);
      });
      poligono.addTo(map);
      // Al abrir uno existente se acerca el mapa: las zonas chicas no se pueden editar desde lejos
      if (valor !== recienDibujadoRef.current) map.fitBounds(poligono.getBounds().pad(0.3), { maxZoom: 18.5 });
      poligono.pm.enable(OPCIONES);
      capaRef.current = poligono;
      return;
    }

    const alCrear = ({ layer }) => {
      layer.remove(); // se vuelve a dibujar como editable cuando llega por `valor`
      recienDibujadoRef.current = layer.toGeoJSON().geometry;
      onCambioRef.current(recienDibujadoRef.current);
    };
    map.pm.setLang('es');
    map.pm.enableDraw('Polygon', { ...OPCIONES, pathOptions: { color }, templineStyle: { color }, hintlineStyle: { color, dashArray: '5 5' } });
    map.on('pm:create', alCrear);
    return () => {
      map.off('pm:create', alCrear);
      map.pm.disableDraw();
    };
  }, [map, valor, color]);

  return null;
}

export default DibujarPoligono;
