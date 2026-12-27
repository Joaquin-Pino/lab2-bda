// Nombre y color de cada capa del plano. La clave es properties.tipo o, si no tiene, properties.capa
export const CAPAS = {
  recinto: { nombre: 'Perímetro', color: '#343a40' },
  GENERAL: { nombre: 'Zona General', color: '#3a86ff' },
  VIP: { nombre: 'Zona VIP', color: '#8338ec' },
  BACKSTAGE: { nombre: 'Zona Backstage', color: '#fb8500' },
  via: { nombre: 'Vía de evacuación', color: '#2b9348' },
  escenario: { nombre: 'Escenario', color: '#1d3557' },
  COMIDA: { nombre: 'Comida', color: '#ffb703' },
  PRIMEROS_AUXILIOS: { nombre: 'Primeros auxilios', color: '#d00000' },
  SALIDA_EMERGENCIA: { nombre: 'Salida de emergencia', color: '#2b9348' }
};

export const infoCapa = ({ tipo, capa }) => CAPAS[tipo] ?? CAPAS[capa] ?? { nombre: capa, color: '#6c757d' };

// Estilo por defecto de cada elemento (opciones de Leaflet)
export const estiloCapa = (feature) => {
  const { capa } = feature.properties;
  const { color } = infoCapa(feature.properties);
  switch (capa) {
    case 'recinto': return { color, weight: 2, dashArray: '6 6', fill: false };
    case 'via': return { color, weight: 4, dashArray: '8 6' };
    case 'escenario': return { color, weight: 2, fillOpacity: 0.7 };
    case 'punto': return { color: '#fff', weight: 2, fillColor: color, fillOpacity: 1, radius: 7 };
    default: return { color, weight: 2, fillOpacity: 0.25 };
  }
};
