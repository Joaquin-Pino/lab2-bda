import http from "../http-common";

const listarRecintos = () => http.get("/recintos");

// Plano completo en GeoJSON (FeatureCollection); sin features si el recinto no tiene plano
const obtenerPlano = (idRecinto) => http.get(`/recintos/${idRecinto}/plano`);

export default { listarRecintos, obtenerPlano };
