import { CAPAS } from '../utils/capasPlano.js';

// Colores del plano, para mostrar debajo de <MapaRecinto />
function LeyendaPlano() {
  return (
    <div className="d-flex flex-wrap gap-3 mt-2 small">
      {Object.entries(CAPAS).map(([clave, { nombre, color }]) => (
        <span key={clave} className="d-inline-flex align-items-center gap-1">
          <span className="rounded-circle d-inline-block" style={{ width: 12, height: 12, background: color }} />
          {nombre}
        </span>
      ))}
    </div>
  );
}

export default LeyendaPlano;
