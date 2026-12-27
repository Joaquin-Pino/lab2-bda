import http from "../http-common";

// zonaData: { id_recinto, nombre, tipo, capacidad, area } con area como Polygon GeoJSON
const crearZona = (zonaData) => http.post("/zonas", zonaData);

const editarZona = (idZona, zonaData) => http.put(`/zonas/${idZona}`, zonaData);

const eliminarZona = (idZona) => http.delete(`/zonas/${idZona}`);

export default { crearZona, editarZona, eliminarZona };
