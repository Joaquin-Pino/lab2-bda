import http from "../http-common";

// Escenarios de un recinto
const listarPorRecinto = (idRecinto) => http.get("/escenarios", { params: { id_recinto: idRecinto } });

// escenarioData: { id_recinto, nombre, capacidad_maxima, area } con area como Polygon GeoJSON u omitida (null)
const crearEscenario = (escenarioData) => http.post("/escenarios", escenarioData);

const editarEscenario = (idEscenario, escenarioData) => http.put(`/escenarios/${idEscenario}`, escenarioData);

const eliminarEscenario = (idEscenario) => http.delete(`/escenarios/${idEscenario}`);

export default { listarPorRecinto, crearEscenario, editarEscenario, eliminarEscenario };
