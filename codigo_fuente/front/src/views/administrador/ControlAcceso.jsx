import { useEffect, useRef, useState } from 'react';
import festivalService from '../../services/festival.service.js';
import accesoService from '../../services/acceso.service.js';
import recintoService from '../../services/recinto.service.js';
import { mensajeError } from '../../http-common.js';
import MapaRecinto from '../../components/MapaRecinto.jsx';
import LeyendaPlano from '../../components/LeyendaPlano.jsx';
import PuntoLector from '../../components/PuntoLector.jsx';
import { estiloCapa } from '../../utils/capasPlano.js';

// Color de la tarjeta de resultado según el resultado devuelto por el backend
const CLASE_RESULTADO = {
  VALIDO: 'success',
  YA_USADO: 'warning',
  FECHA_INCORRECTA: 'warning',
};

const RECINTO = 'recinto';
const ZONA = 'zona';

function ControlAcceso() {
  const [modo, setModo] = useState(RECINTO); // dónde está el lector: en la entrada del recinto o en una zona
  const [festivales, setFestivales] = useState([]);
  const [idFestival, setIdFestival] = useState('');
  const [codigo, setCodigo] = useState('');
  const [plano, setPlano] = useState(null);
  const [idZona, setIdZona] = useState('');
  const [punto, setPunto] = useState(null); // ubicación del lector, [lon, lat]
  const [resultado, setResultado] = useState(null);
  const [historial, setHistorial] = useState([]);
  const [error, setError] = useState('');
  const [enviando, setEnviando] = useState(false);
  const inputRef = useRef(null);

  const enZona = modo === ZONA;
  const idRecinto = festivales.find(f => String(f.id_festival) === idFestival)?.id_recinto;
  const zonas = plano?.features.filter(f => f.properties.capa === 'zona').map(f => f.properties) ?? [];
  const zona = zonas.find(z => String(z.id) === idZona);

  useEffect(() => {
    festivalService.listar()
      .then(r => {
        setFestivales(r.data);
        if (r.data.length > 0) setIdFestival(String(r.data[0].id_festival));
      })
      .catch(e => setError(mensajeError(e)));
  }, []);

  // El plano solo hace falta para el ingreso a zonas
  useEffect(() => {
    if (!enZona || !idRecinto) return;
    let vigente = true; // evita mostrar el plano de un festival que ya no está elegido
    recintoService.obtenerPlano(idRecinto)
      .then(({ data }) => { if (vigente) setPlano(data); })
      .catch(e => { if (vigente) setError(mensajeError(e, 'No se pudo cargar el plano.')); });
    return () => { vigente = false; };
  }, [enZona, idRecinto]);

  const limpiarResultado = () => {
    setResultado(null);
    setError('');
  };

  const cambiarModo = (nuevo) => {
    if (nuevo === modo) return;
    setModo(nuevo);
    limpiarResultado();
  };

  const cambiarFestival = (e) => {
    const nuevo = festivales.find(f => String(f.id_festival) === e.target.value);
    setIdFestival(e.target.value);
    // Dos festivales pueden usar el mismo recinto: en ese caso el plano ya cargado sirve
    if (nuevo?.id_recinto !== idRecinto) {
      setPlano(null);
      setIdZona('');
      setPunto(null);
    }
    limpiarResultado();
  };

  // El primer clic en una zona la elige; después, los clics solo mueven el lector (incluso fuera de ella)
  const elegirEnMapa = ({ properties }) => {
    if (!idZona && properties.capa === 'zona') setIdZona(String(properties.id));
  };

  const registrar = (lectura) => {
    setResultado(lectura);
    setHistorial(h => [{ ...lectura, hora: new Date() }, ...h].slice(0, 10));
    setCodigo('');
  };

  const validarRecinto = (codigoLimpio) =>
    accesoService.validar(codigoLimpio, Number(idFestival)).then(({ data }) => registrar({
      codigo: codigoLimpio,
      lugar: 'Recinto',
      clase: CLASE_RESULTADO[data.resultado] ?? 'danger',
      mensaje: data.mensaje,
      nombreTipo: data.nombre_tipo,
      fecha: data.fecha_uso,
      etiquetaFecha: data.valido ? 'Ingreso' : 'Usado el'
    }));

  const ingresarZona = (codigoLimpio) => {
    const lectura = { codigo: codigoLimpio, lugar: zona.nombre };
    return accesoService.ingresarZona(codigoLimpio, zona.id, punto)
      .then(({ data }) => registrar({
        ...lectura,
        clase: 'success',
        mensaje: data.mensaje,
        nombreTipo: data.nombre_tipo,
        fecha: data.fecha,
        etiquetaFecha: 'Ingreso'
      }))
      .catch(e => {
        // 409 = rechazado por la base; 404 = el código no existe. Ambos son lecturas con resultado
        if (![404, 409].includes(e.response?.status)) throw e;
        registrar({ ...lectura, clase: 'danger', mensaje: mensajeError(e) });
      });
  };

  const listo = idFestival && (!enZona || (zona && punto));

  const manejarEnvio = (e) => {
    e.preventDefault();
    const codigoLimpio = codigo.trim();
    if (!codigoLimpio || !listo) return;
    setEnviando(true);
    setError('');
    (enZona ? ingresarZona(codigoLimpio) : validarRecinto(codigoLimpio))
      .catch(e => {
        setResultado(null);
        setError(mensajeError(e));
      })
      .finally(() => {
        setEnviando(false);
        inputRef.current?.focus();
      });
  };

  // La zona elegida se destaca y las demás se atenúan
  const estilo = (feature) => {
    const base = estiloCapa(feature);
    if (!zona || feature.properties.capa !== 'zona') return base;
    return feature.properties.id === zona.id
      ? { ...base, weight: 4, fillOpacity: 0.5 }
      : { ...base, weight: 1, fillOpacity: 0.1 };
  };

  return (
    <div className="mt-4" style={{ maxWidth: enZona ? undefined : 720 }}>
      <h2 className="mb-4">Control de acceso</h2>

      <ul className="nav nav-tabs mb-3">
        {[[RECINTO, 'Ingreso al recinto'], [ZONA, 'Ingreso a una zona']].map(([clave, nombre]) => (
          <li key={clave} className="nav-item">
            <button type="button" className={`nav-link ${modo === clave ? 'active' : ''}`}
                    aria-current={modo === clave ? 'page' : undefined} onClick={() => cambiarModo(clave)}>
              {nombre}
            </button>
          </li>
        ))}
      </ul>

      <div className="row g-4">
        <div className={enZona ? 'col-lg-5' : 'col-12'}>
          <form onSubmit={manejarEnvio} className="card shadow-sm p-3 mb-4">
            <div className="mb-3">
              <label className="form-label" htmlFor="festival">Festival donde está el lector</label>
              <select id="festival" className="form-select" value={idFestival} onChange={cambiarFestival} required>
                {festivales.map(f => (
                  <option key={f.id_festival} value={f.id_festival}>{f.nombre}</option>
                ))}
              </select>
            </div>
            {enZona && (
              <>
                <div className="mb-3">
                  <label className="form-label" htmlFor="zona">Zona</label>
                  <select id="zona" className="form-select" value={idZona}
                          onChange={e => { setIdZona(e.target.value); limpiarResultado(); }} required>
                    <option value="">Elegir aquí o en el mapa</option>
                    {zonas.map(z => <option key={z.id} value={z.id}>{z.nombre}</option>)}
                  </select>
                </div>
                <p className="small text-muted">
                  {punto
                    ? `Lector en lat ${punto[1].toFixed(5)}, lon ${punto[0].toFixed(5)}. Haz clic en el mapa para moverlo.`
                    : 'Haz clic en el mapa para marcar dónde está el lector.'}
                </p>
              </>
            )}
            <div className="mb-3">
              <label className="form-label" htmlFor="codigo">Código del ticket</label>
              <input id="codigo" ref={inputRef} className="form-control" value={codigo} maxLength={40}
                     onChange={e => setCodigo(e.target.value)} autoFocus autoComplete="off" required />
            </div>
            <button type="submit" className="btn btn-dark" disabled={enviando || !listo}>
              {enviando ? 'Validando...' : enZona ? 'Registrar ingreso a la zona' : 'Validar ticket'}
            </button>
          </form>

          {error && <div className="alert alert-danger">{error}</div>}

          {resultado && (
            <div className={`alert alert-${resultado.clase} shadow-sm`} role="status">
              <h4 className="alert-heading">{resultado.mensaje}</h4>
              <div>Código: <code>{resultado.codigo}</code></div>
              {enZona && <div>Zona: {resultado.lugar}</div>}
              {resultado.nombreTipo && <div>Tipo de entrada: {resultado.nombreTipo}</div>}
              {resultado.fecha && (
                <div>{resultado.etiquetaFecha}: {new Date(resultado.fecha).toLocaleString()}</div>
              )}
            </div>
          )}
        </div>

        {enZona && (
          <div className="col-lg-7">
            {!plano && !error && <p className="text-muted">Cargando plano…</p>}
            {plano && zonas.length === 0 && (
              <div className="alert alert-info">El recinto de este festival no tiene zonas en su plano.</div>
            )}
            {zonas.length > 0 && (
              <>
                <MapaRecinto key={idRecinto} plano={plano} estilo={estilo}
                             onSeleccionar={elegirEnMapa} onClicMapa={setPunto}>
                  {punto && <PuntoLector punto={punto} />}
                </MapaRecinto>
                <LeyendaPlano />
              </>
            )}
          </div>
        )}
      </div>

      {historial.length > 0 && (
        <>
          <h5 className="mt-4">Últimas lecturas</h5>
          <table className="table table-sm">
            <thead>
              <tr><th>Hora</th><th>Lugar</th><th>Código</th><th>Resultado</th></tr>
            </thead>
            <tbody>
              {historial.map((h, i) => (
                <tr key={i}>
                  <td>{h.hora.toLocaleTimeString()}</td>
                  <td>{h.lugar}</td>
                  <td><code>{h.codigo}</code></td>
                  <td>{h.mensaje}</td>
                </tr>
              ))}
            </tbody>
          </table>
        </>
      )}
    </div>
  );
}

export default ControlAcceso;