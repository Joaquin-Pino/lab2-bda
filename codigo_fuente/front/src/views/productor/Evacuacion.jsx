import { useEffect, useState } from 'react';
import { GeoJSON, Pane, Tooltip } from 'react-leaflet';
import { mensajeError } from '../../http-common.js';
import recintoService from '../../services/recinto.service.js';
import evacuacionService from '../../services/evacuacion.service.js';
import MapaRecinto from '../../components/MapaRecinto.jsx';
import { CAPAS, estiloCapa } from '../../utils/capasPlano.js';

const COLOR_ALERTA = '#d00000';
const COLOR_NORMA = '#2b9348';

const colorSegun = (alerta) => (alerta ? COLOR_ALERTA : COLOR_NORMA);
const metros = (valor) => (valor == null ? '—' : `${valor.toLocaleString('es-CL')} m`);

// Plan de evacuación: qué zonas quedan demasiado lejos de una salida de emergencia
function Evacuacion() {
  const [recintos, setRecintos] = useState([]);
  const [idRecinto, setIdRecinto] = useState('');
  const [maxM, setMaxM] = useState('150');
  const [plano, setPlano] = useState(null);           // todas las capas del recinto (GET /plano)
  const [evacuacion, setEvacuacion] = useState(null); // alertas y rutas (GET /evacuacion)
  const [errorMensaje, setErrorMensaje] = useState('');

  const maxValido = Number(maxM) > 0;

  useEffect(() => {
    recintoService.listarRecintos()
      .then(({ data }) => setRecintos(data))
      .catch(error => setErrorMensaje(mensajeError(error, "No se pudieron cargar los recintos.")));
  }, []);

  // El plano solo depende del recinto
  useEffect(() => {
    if (!idRecinto) return;
    let vigente = true; // evita mostrar la respuesta de una selección anterior
    recintoService.obtenerPlano(idRecinto)
      .then(({ data }) => { if (vigente) setPlano(data); })
      .catch(error => { if (vigente) setErrorMensaje(mensajeError(error, "No se pudo cargar el plano.")); });
    return () => { vigente = false; };
  }, [idRecinto]);

  // Las alertas dependen del recinto y de la distancia máxima
  useEffect(() => {
    if (!idRecinto || !maxValido) return;
    let vigente = true;
    evacuacionService.obtenerEvacuacion(idRecinto, maxM)
      .then(({ data }) => {
        if (!vigente) return;
        setEvacuacion(data);
        setErrorMensaje('');
      })
      .catch(error => { if (vigente) setErrorMensaje(mensajeError(error, "No se pudo calcular la evacuación.")); });
    return () => { vigente = false; };
  }, [idRecinto, maxM, maxValido]);

  const handleRecinto = (e) => {
    setIdRecinto(e.target.value);
    setPlano(null);
    setEvacuacion(null);
    setErrorMensaje('');
  };

  const features = evacuacion?.features ?? [];
  const zonas = features.filter(f => f.properties.capa === 'zona').map(f => f.properties);
  const rutas = features.filter(f => f.properties.capa === 'ruta_evacuacion');
  const enAlerta = zonas.filter(z => z.alerta).length;
  const sinSalidas = zonas.length > 0 && rutas.length === 0;
  // Primero las zonas en alerta y, dentro de cada grupo, las más lejanas
  const zonasOrdenadas = [...zonas].sort((a, b) =>
    b.alerta - a.alerta || (b.distancia_max_m ?? 0) - (a.distancia_max_m ?? 0));

  // El color de las zonas se busca por id en la respuesta actual: MapaRecinto no vuelve a leer las
  // properties del plano cuando la geometría no cambia, pero sí aplica de nuevo esta función
  const alertas = new Map(zonas.map(z => [z.id, z.alerta]));
  const estilo = (feature) => {
    const base = estiloCapa(feature);
    const { capa, id } = feature.properties;
    if (capa !== 'zona' || !alertas.has(id)) return base;
    return { ...base, color: colorSegun(alertas.get(id)), fillOpacity: 0.4 };
  };

  const cargando = idRecinto && maxValido && (!plano || !evacuacion) && !errorMensaje;

  return (
    <>
      <h2 className="mb-3">Evacuación</h2>

      <div className="row g-3 mb-3" style={{ maxWidth: '620px' }}>
        <div className="col-sm-8">
          <label className="form-label" htmlFor="evacuacion-recinto">Recinto</label>
          <select id="evacuacion-recinto" className="form-select" value={idRecinto} onChange={handleRecinto}>
            <option value="">Seleccionar recinto</option>
            {recintos.map(r => <option key={r.id_recinto} value={r.id_recinto}>{r.nombre}</option>)}
          </select>
        </div>
        <div className="col-sm-4">
          <label className="form-label" htmlFor="evacuacion-max">Distancia máxima (m)</label>
          <input
            id="evacuacion-max"
            type="number"
            min="1"
            step="any"
            className={`form-control ${maxValido ? '' : 'is-invalid'}`}
            value={maxM}
            onChange={(e) => setMaxM(e.target.value)}
          />
          {!maxValido && <div className="invalid-feedback">Debe ser mayor que 0.</div>}
        </div>
      </div>

      {errorMensaje && <div className="alert alert-danger">{errorMensaje}</div>}
      {cargando && <p className="text-muted">Cargando…</p>}
      {plano?.features.length === 0 && <div className="alert alert-info">Este recinto todavía no tiene plano.</div>}

      {plano && plano.features.length > 0 && evacuacion && (
        <>
          {zonas.length === 0 ? (
            <div className="alert alert-info">Este recinto no tiene zonas que evaluar.</div>
          ) : (
            <div className={`alert ${enAlerta ? 'alert-danger' : 'alert-success'}`}>
              <strong>{enAlerta} de {zonas.length} zonas en alerta</strong>
              {' '}con un máximo de {metros(zonas[0].max_m)}.
              {sinSalidas && ' El recinto no tiene salidas de emergencia.'}
            </div>
          )}

          <MapaRecinto key={idRecinto} plano={plano} estilo={estilo}>
            {/* MapaRecinto no conoce la capa "ruta_evacuacion": las líneas se dibujan aparte */}
            <Pane name="rutas-evacuacion" style={{ zIndex: 345 }}>
              {rutas.map(ruta => {
                const p = ruta.properties;
                return (
                  <GeoJSON
                    key={`${p.id}-${JSON.stringify(ruta.geometry)}`}
                    data={ruta}
                    style={{ color: colorSegun(p.alerta), weight: 3 }}
                  >
                    <Tooltip sticky>
                      <strong>{zonas.find(z => z.id === p.id)?.nombre}</strong> → {p.nombre_salida}<br />
                      Borde más cercano: {metros(p.distancia_min_m)}<br />
                      Peor punto: {metros(p.distancia_max_m)}
                    </Tooltip>
                  </GeoJSON>
                );
              })}
            </Pane>
          </MapaRecinto>

          <div className="d-flex flex-wrap gap-3 mt-2 small">
            {[
              ['Zona en alerta y su ruta', COLOR_ALERTA],
              ['Zona dentro de la norma y su ruta', COLOR_NORMA],
              [CAPAS.SALIDA_EMERGENCIA.nombre, CAPAS.SALIDA_EMERGENCIA.color],
              [CAPAS.escenario.nombre, CAPAS.escenario.color]
            ].map(([nombre, color]) => (
              <span key={nombre} className="d-inline-flex align-items-center gap-1">
                <span className="rounded-circle d-inline-block" style={{ width: 12, height: 12, background: color }} />
                {nombre}
              </span>
            ))}
            <span>Línea punteada: vía de evacuación</span>
          </div>
          <p className="text-muted small mt-2">
            La línea parte del borde de la zona más cercano a la salida, pero la alerta usa el peor punto:
            la persona más alejada de la zona. Las distancias son en línea recta.
          </p>

          {zonas.length > 0 && (
            <div className="table-responsive mb-4">
              <table className="table table-sm align-middle">
                <thead>
                  <tr>
                    <th>Zona</th>
                    <th>Salida más cercana</th>
                    <th className="text-end">Borde más cercano</th>
                    <th className="text-end">Peor punto</th>
                    <th>Estado</th>
                  </tr>
                </thead>
                <tbody>
                  {zonasOrdenadas.map(z => (
                    <tr key={z.id}>
                      <td>{z.nombre}</td>
                      <td>{z.nombre_salida ?? 'Sin salida'}</td>
                      <td className="text-end">{metros(z.distancia_min_m)}</td>
                      <td className="text-end">{metros(z.distancia_max_m)}</td>
                      <td>
                        <span className={`badge ${z.alerta ? 'text-bg-danger' : 'text-bg-success'}`}>
                          {z.alerta ? 'En alerta' : 'Dentro de la norma'}
                        </span>
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          )}
        </>
      )}
    </>
  );
}

export default Evacuacion;
