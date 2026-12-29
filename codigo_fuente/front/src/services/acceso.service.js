import http from "../http-common";

// Valida un ticket y, si es válido, lo marca como UTILIZADO (solo PRODUCTOR dueño o ADMIN).
// Un ticket inválido no es error HTTP: responde 200 con { resultado, valido, mensaje, ... }
const validar = (codigoUnico, idFestival) =>
  http.post("/acceso/validar", { codigo_unico: codigoUnico, id_festival: idFestival });

// Registra el ingreso de un ticket a una zona del recinto (solo ADMIN). punto es [lon, lat].
// Si se rechaza responde 409 (o 404 si el código no existe) con el motivo en { error }
const ingresarZona = (codigo, idZona, [lon, lat]) =>
  http.post("/accesos/zona", { codigo, id_zona: idZona, lat, lon });
export default { validar, ingresarZona};
