import http from '../http-common.js';

const obtenerPeriodos = () => http.get('/reportes/densidad/periodos');

const obtenerDensidad = (idFestival, hora) =>
  http.get('/reportes/densidad', { params: { id_festival: idFestival, hora } });

const refrescar = () => http.post('/reportes/densidad/refrescar');

export default { obtenerPeriodos, obtenerDensidad, refrescar };
