import http from "../http-common";

// FeatureCollection con las capas "zona" (con su alerta) y "ruta_evacuacion" (línea a la salida)
const obtenerEvacuacion = (idRecinto, maxM) =>
  http.get(`/recintos/${idRecinto}/evacuacion`, { params: { max_m: maxM } });

export default { obtenerEvacuacion };
