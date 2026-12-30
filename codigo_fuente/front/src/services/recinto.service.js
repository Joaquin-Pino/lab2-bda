import http from "../http-common";

const listarRecintos = () => http.get("/recintos");

// Plano completo en GeoJSON (FeatureCollection); sin features si el recinto no tiene plano
const obtenerPlano = (idRecinto) => http.get(`/recintos/${idRecinto}/plano`);

// Escenario, comida y primeros auxilios más cercanos a (lat, lon). FeatureCollection con una feature por categoría;
// properties.distancia_m son metros y properties.punto_cercano el punto más cercano del elemento ([lon, lat]).
// Sin features si el recinto no tiene plano. 400 si lat o lon están fuera de rango.
const obtenerCercanos = (idRecinto, lat, lon) => http.get(`/recintos/${idRecinto}/cercanos`, { params: { lat, lon } });

export default { listarRecintos, obtenerPlano, obtenerCercanos };
