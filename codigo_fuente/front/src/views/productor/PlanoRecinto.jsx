import { useEffect, useState } from 'react';
import { mensajeError } from '../../http-common.js';
import recintoService from '../../services/recinto.service.js';
import zonaService from '../../services/zona.service.js';
import MapaRecinto from '../../components/MapaRecinto.jsx';
import LeyendaPlano from '../../components/LeyendaPlano.jsx';
import DibujarPoligono from '../../components/DibujarPoligono.jsx';
import { infoCapa } from '../../utils/capasPlano.js';

const ZONA_NUEVA = { id: null, nombre: '', tipo: 'GENERAL', capacidad: '', area: null };

// Plano del recinto: muestra todas las capas y permite crear, editar y eliminar zonas de acceso
function PlanoRecinto() {
  const [recintos, setRecintos] = useState([]);
  const [idRecinto, setIdRecinto] = useState('');
  const [plano, setPlano] = useState(null);
  const [zona, setZona] = useState(null); // zona del formulario; null = solo se mira el plano
  const [guardando, setGuardando] = useState(false);
  const [errorMensaje, setErrorMensaje] = useState('');

  useEffect(() => {
    recintoService.listarRecintos()
      .then(({ data }) => setRecintos(data))
      .catch(error => setErrorMensaje(mensajeError(error, "No se pudieron cargar los recintos.")));
  }, []);

  useEffect(() => {
    if (!idRecinto) return;
    let vigente = true; // evita mostrar el plano de un recinto que ya no está elegido
    recintoService.obtenerPlano(idRecinto)
      .then(({ data }) => { if (vigente) setPlano(data); })
      .catch(error => { if (vigente) setErrorMensaje(mensajeError(error, "No se pudo cargar el plano.")); });
    return () => { vigente = false; };
  }, [idRecinto]);

  const zonas = plano?.features.filter(f => f.properties.capa === 'zona') ?? [];

  const handleRecinto = (e) => {
    setIdRecinto(e.target.value);
    setPlano(null);
    setZona(null);
    setErrorMensaje('');
  };

  const abrirFormulario = (datos) => {
    setErrorMensaje('');
    setZona(datos);
  };

  const editar = ({ properties, geometry }) => abrirFormulario({
    id: properties.id, nombre: properties.nombre, tipo: properties.tipo, capacidad: properties.capacidad, area: geometry
  });

  const cambiar = (campo) => (e) => {
    const { value } = e.target;
    setZona(actual => ({ ...actual, [campo]: value }));
  };

  const recargar = () => recintoService.obtenerPlano(idRecinto).then(({ data }) => setPlano(data));

  const handleGuardar = (e) => {
    e.preventDefault();
    setErrorMensaje('');
    setGuardando(true);
    const { id, ...datos } = zona;
    const zonaData = { ...datos, capacidad: Number(datos.capacidad), id_recinto: Number(idRecinto) };
    (id ? zonaService.editarZona(id, zonaData) : zonaService.crearZona(zonaData))
      .then(() => { setZona(null); return recargar(); })
      .catch(error => setErrorMensaje(mensajeError(error, "No se pudo guardar la zona.")))
      .finally(() => setGuardando(false));
  };

  const handleEliminar = ({ properties }) => {
    if (!window.confirm(`¿Está seguro de eliminar la zona "${properties.nombre}"?`)) return;
    setErrorMensaje('');
    zonaService.eliminarZona(properties.id)
      .then(recargar)
      .catch(error => {
        // 409: la zona ya tiene ingresos registrados
        setErrorMensaje(error.response?.status === 409
          ? `No se puede eliminar la zona "${properties.nombre}" porque ya tiene ingresos registrados.`
          : mensajeError(error, "No se pudo eliminar la zona."));
      });
  };

  // La zona en edición la dibuja DibujarPoligono: se quita del plano para no verla dos veces
  const planoVisible = plano && zona?.id
    ? { ...plano, features: plano.features.filter(f => !(f.properties.capa === 'zona' && f.properties.id === zona.id)) }
    : plano;

  return (
    <>
      <h2 className="mb-3">Plano del recinto</h2>

      <select
        className="form-select mb-3"
        style={{ maxWidth: '400px' }}
        value={idRecinto}
        onChange={handleRecinto}
        aria-label="Recinto"
      >
        <option value="">Seleccionar recinto</option>
        {recintos.map(r => <option key={r.id_recinto} value={r.id_recinto}>{r.nombre}</option>)}
      </select>

      {errorMensaje && <div className="alert alert-danger">{errorMensaje}</div>}
      {plano?.features.length === 0 && (
        <div className="alert alert-info">Este recinto todavía no tiene plano. Puedes empezar dibujando una zona.</div>
      )}

      {plano && (
        <div className="row g-3 mb-4">
          <div className="col-lg-8">
            <MapaRecinto
              key={idRecinto}
              plano={planoVisible}
              onSeleccionar={zona ? undefined : (f) => { if (f.properties.capa === 'zona') editar(f); }}
            >
              {zona && (
                <DibujarPoligono
                  key={zona.id ?? 'nueva'}
                  valor={zona.area}
                  onCambio={(area) => setZona(actual => ({ ...actual, area }))}
                />
              )}
            </MapaRecinto>
            <LeyendaPlano />
          </div>

          <div className="col-lg-4">
            {zona ? (
              <form onSubmit={handleGuardar} className="card p-3">
                <h5>{zona.id ? 'Editar zona' : 'Nueva zona'}</h5>
                <p className="text-muted small">
                  {zona.area
                    ? 'Arrastra los vértices en el mapa para ajustar la forma.'
                    : 'Haz clic en el mapa para marcar cada vértice y termina haciendo clic en el primero.'}
                </p>
                <div className="mb-3">
                  <label className="form-label" htmlFor="zona-nombre">Nombre</label>
                  <input id="zona-nombre" type="text" className="form-control" maxLength={120} value={zona.nombre} onChange={cambiar('nombre')} required />
                </div>
                <div className="mb-3">
                  <label className="form-label" htmlFor="zona-tipo">Tipo</label>
                  <select id="zona-tipo" className="form-select" value={zona.tipo} onChange={cambiar('tipo')}>
                    <option value="GENERAL">General</option>
                    <option value="VIP">VIP</option>
                    <option value="BACKSTAGE">Backstage</option>
                  </select>
                </div>
                <div className="mb-3">
                  <label className="form-label" htmlFor="zona-capacidad">Capacidad</label>
                  <input id="zona-capacidad" type="number" min="1" step="1" className="form-control" value={zona.capacidad} onChange={cambiar('capacidad')} required />
                </div>
                <button type="submit" className="btn btn-primary mb-2" disabled={!zona.area || guardando}>Guardar</button>
                {zona.area && (
                  <button type="button" className="btn btn-outline-secondary mb-2" onClick={() => setZona({ ...zona, area: null })}>
                    Dibujar de nuevo
                  </button>
                )}
                <button type="button" className="btn btn-link" onClick={() => abrirFormulario(null)}>Cancelar</button>
              </form>
            ) : (
              <>
                <button className="btn btn-primary btn-sm mb-3" onClick={() => abrirFormulario(ZONA_NUEVA)}>Nueva zona</button>
                {zonas.length === 0 ? (
                  <p className="text-muted">Este recinto no tiene zonas.</p>
                ) : (
                  <ul className="list-group">
                    {zonas.map(z => (
                      <li key={z.properties.id} className="list-group-item">
                        <strong>{z.properties.nombre}</strong>
                        <div className="text-muted small">
                          {infoCapa(z.properties).nombre} · {z.properties.capacidad.toLocaleString('es-CL')} personas
                        </div>
                        <div className="d-flex gap-2 mt-1">
                          <button className="btn btn-outline-primary btn-sm" onClick={() => editar(z)}>Editar</button>
                          <button className="btn btn-outline-danger btn-sm" onClick={() => handleEliminar(z)}>Eliminar</button>
                        </div>
                      </li>
                    ))}
                  </ul>
                )}
              </>
            )}
          </div>
        </div>
      )}
    </>
  );
}

export default PlanoRecinto;
