import { useEffect, useState } from 'react';
import { mensajeError } from '../../http-common.js';
import recintoService from '../../services/recinto.service.js';
import escenarioService from '../../services/escenario.service.js';
import MapaRecinto from '../../components/MapaRecinto.jsx';
import LeyendaPlano from '../../components/LeyendaPlano.jsx';
import DibujarPoligono from '../../components/DibujarPoligono.jsx';

const ESCENARIO_NUEVO = { id: null, nombre: '', capacidad: '', area: null, teniaArea: false };

// Editor de escenarios: se dibujan en el mapa del recinto. La base de datos rechaza los que
// se superponen con otro escenario o bloquean una vía de evacuación (trigger de montaje)
function Escenarios() {
  const [recintos, setRecintos] = useState([]);
  const [idRecinto, setIdRecinto] = useState('');
  const [datos, setDatos] = useState(null); // { plano, escenarios } del recinto elegido
  const [escenario, setEscenario] = useState(null); // escenario del formulario; null = solo se mira
  const [guardando, setGuardando] = useState(false);
  const [errorMensaje, setErrorMensaje] = useState('');

  // Se piden las dos cosas juntas: /plano dibuja el mapa, pero la lista sale de /escenarios,
  // porque el plano omite los escenarios que no tienen área
  const cargar = (id) => Promise.all([
    recintoService.obtenerPlano(id),
    escenarioService.listarPorRecinto(id)
  ]).then(([plano, escenarios]) => ({ plano: plano.data, escenarios: escenarios.data }));

  useEffect(() => {
    recintoService.listarRecintos()
      .then(({ data }) => setRecintos(data))
      .catch(error => setErrorMensaje(mensajeError(error, "No se pudieron cargar los recintos.")));
  }, []);

  useEffect(() => {
    if (!idRecinto) return;
    let vigente = true; // evita mostrar los datos de un recinto que ya no está elegido
    cargar(idRecinto)
      .then(resultado => { if (vigente) setDatos(resultado); })
      .catch(error => { if (vigente) setErrorMensaje(mensajeError(error, "No se pudo cargar el recinto.")); });
    return () => { vigente = false; };
  }, [idRecinto]);

  const plano = datos?.plano;
  const escenarios = datos?.escenarios ?? [];

  const handleRecinto = (e) => {
    setIdRecinto(e.target.value);
    setDatos(null);
    setEscenario(null);
    setErrorMensaje('');
  };

  const abrirFormulario = (valores) => {
    setErrorMensaje('');
    setEscenario(valores);
  };

  const editar = (e) => abrirFormulario({
    id: e.id_escenario, nombre: e.nombre, capacidad: e.capacidad_maxima, area: e.area, teniaArea: Boolean(e.area)
  });

  const cambiar = (campo) => (e) => {
    const { value } = e.target;
    setEscenario(actual => ({ ...actual, [campo]: value }));
  };

  const recargar = () => cargar(idRecinto).then(setDatos);

  // Si falla (por ejemplo, el 409 del trigger) no se toca el formulario: lo escrito y lo dibujado se conservan
  const handleGuardar = (e) => {
    e.preventDefault();
    setErrorMensaje('');
    setGuardando(true);
    const escenarioData = {
      id_recinto: Number(idRecinto),
      nombre: escenario.nombre,
      capacidad_maxima: Number(escenario.capacidad),
      area: escenario.area
    };
    (escenario.id
      ? escenarioService.editarEscenario(escenario.id, escenarioData)
      : escenarioService.crearEscenario(escenarioData))
      .then(() => { setEscenario(null); return recargar(); })
      .catch(error => setErrorMensaje(mensajeError(error, "No se pudo guardar el escenario.")))
      .finally(() => setGuardando(false));
  };

  const handleEliminar = ({ id_escenario, nombre }) => {
    if (!window.confirm(`¿Está seguro de eliminar el escenario "${nombre}"?`)) return;
    setErrorMensaje('');
    escenarioService.eliminarEscenario(id_escenario)
      .then(recargar)
      .catch(error => {
        // 409: el escenario tiene presentaciones programadas
        setErrorMensaje(error.response?.status === 409
          ? `No se puede eliminar el escenario "${nombre}" porque tiene presentaciones programadas.`
          : mensajeError(error, "No se pudo eliminar el escenario."));
      });
  };

  const seleccionarEnMapa = ({ properties }) => {
    if (properties.capa !== 'escenario') return;
    const elegido = escenarios.find(e => e.id_escenario === properties.id);
    if (elegido) editar(elegido);
  };

  // El escenario en edición lo dibuja DibujarPoligono: se quita del plano para no verlo dos veces
  const planoVisible = plano && escenario?.id
    ? { ...plano, features: plano.features.filter(f => !(f.properties.capa === 'escenario' && f.properties.id === escenario.id)) }
    : plano;

  // La API no permite quitar el área: si se borró para redibujarla, hay que dibujar la nueva
  const faltaRedibujar = escenario?.teniaArea && !escenario.area;

  return (
    <>
      <h2 className="mb-3">Escenarios</h2>

      <select
        className="form-select mb-3"
        style={{ maxWidth: '400px' }}
        value={idRecinto}
        onChange={handleRecinto}
        disabled={guardando}
        aria-label="Recinto"
      >
        <option value="">Seleccionar recinto</option>
        {recintos.map(r => <option key={r.id_recinto} value={r.id_recinto}>{r.nombre}</option>)}
      </select>

      {errorMensaje && !escenario && <div className="alert alert-danger">{errorMensaje}</div>}
      {idRecinto && !datos && !errorMensaje && <p className="text-muted">Cargando…</p>}

      {datos && (
        <div className="row g-3 mb-4">
          <div className="col-lg-8">
            <MapaRecinto
              key={idRecinto}
              plano={planoVisible}
              onSeleccionar={escenario ? undefined : seleccionarEnMapa}
            >
              {escenario && (
                <DibujarPoligono
                  key={escenario.id ?? 'nuevo'}
                  valor={escenario.area}
                  onCambio={(area) => setEscenario(actual => ({ ...actual, area }))}
                />
              )}
            </MapaRecinto>
            <LeyendaPlano />
          </div>

          <div className="col-lg-4">
            {escenario ? (
              <form onSubmit={handleGuardar} className="card p-3">
                <h5>{escenario.id ? 'Editar escenario' : 'Nuevo escenario'}</h5>
                <p className="text-muted small">
                  {escenario.area
                    ? 'Arrastra los vértices en el mapa para ajustar la forma.'
                    : 'Haz clic en el mapa para marcar cada vértice y termina haciendo clic en el primero.'}
                  {' '}Mantén presionada la tecla Alt para que un vértice no se pegue a los bordes cercanos:
                  los escenarios no pueden ni siquiera tocarse.
                </p>
                {errorMensaje && <div className="alert alert-danger">{errorMensaje}</div>}
                <div className="mb-3">
                  <label className="form-label" htmlFor="escenario-nombre">Nombre</label>
                  <input id="escenario-nombre" type="text" className="form-control" maxLength={120} value={escenario.nombre} onChange={cambiar('nombre')} required />
                </div>
                <div className="mb-3">
                  <label className="form-label" htmlFor="escenario-capacidad">Capacidad máxima</label>
                  <input id="escenario-capacidad" type="number" min="1" step="1" className="form-control" value={escenario.capacidad} onChange={cambiar('capacidad')} required />
                </div>
                {!escenario.area && !escenario.teniaArea && (
                  <p className="text-muted small">El área es opcional: se puede guardar sin ubicación en el plano.</p>
                )}
                <button type="submit" className="btn btn-primary mb-2" disabled={faltaRedibujar || guardando}>Guardar</button>
                {escenario.area && (
                  <button type="button" className="btn btn-outline-secondary mb-2" onClick={() => setEscenario({ ...escenario, area: null })}>
                    Dibujar de nuevo
                  </button>
                )}
                <button type="button" className="btn btn-link" onClick={() => abrirFormulario(null)}>Cancelar</button>
              </form>
            ) : (
              <>
                <button className="btn btn-primary btn-sm mb-3" onClick={() => abrirFormulario(ESCENARIO_NUEVO)}>Nuevo escenario</button>
                {escenarios.length === 0 ? (
                  <p className="text-muted">Este recinto no tiene escenarios.</p>
                ) : (
                  <ul className="list-group">
                    {escenarios.map(e => (
                      <li key={e.id_escenario} className="list-group-item">
                        <strong>{e.nombre}</strong>
                        <div className="text-muted small">
                          {e.capacidad_maxima.toLocaleString('es-CL')} personas
                          {!e.area && ' · sin ubicación en el plano'}
                        </div>
                        <div className="d-flex gap-2 mt-1">
                          <button className="btn btn-outline-primary btn-sm" onClick={() => editar(e)}>Editar</button>
                          <button className="btn btn-outline-danger btn-sm" onClick={() => handleEliminar(e)}>Eliminar</button>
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

export default Escenarios;
