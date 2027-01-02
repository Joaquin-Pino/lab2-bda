import { useEffect, useState } from 'react';
import {
  BarChart, Bar, XAxis, YAxis, CartesianGrid, Tooltip, Legend, ResponsiveContainer,
  PieChart, Pie, Cell
} from 'recharts';
import { Navigate } from 'react-router-dom';
import MapaRecinto from '../../components/MapaRecinto.jsx';
import { useAuth } from '../../context/AuthContext.jsx';
import densidadService from '../../services/densidad.service.js';
import reporteService from '../../services/reporte.service.js';

const COLORES_DENSIDAD = {
  MUY_BAJO: '#1565c0',
  BAJO: '#43a047',
  MEDIO: '#fdd835',
  ALTO: '#fb8c00',
  MUY_ALTO: '#e53935'
};

const NIVELES_DENSIDAD = [
  { nivel: 'MUY_BAJO', etiqueta: 'Muy bajo (<25%)' },
  { nivel: 'BAJO', etiqueta: 'Bajo (25-<50%)' },
  { nivel: 'MEDIO', etiqueta: 'Medio (50-<80%)' },
  { nivel: 'ALTO', etiqueta: 'Alto (80-<90%)' },
  { nivel: 'MUY_ALTO', etiqueta: 'Muy alto (>=90%)' }
];

const formatoNumero = (valor) => Number(valor ?? 0).toLocaleString('es-CL', {
  maximumFractionDigits: 2
});

const estiloDensidad = (feature) => {
  const color = COLORES_DENSIDAD[feature.properties.nivel] ?? '#6c757d';
  return { color, weight: 2, fillColor: color, fillOpacity: 0.7 };
};

function DashboardAdmin() {
  const [datos, setDatos] = useState([]);
  const [cargando, setCargando] = useState(true);
  const [periodosDensidad, setPeriodosDensidad] = useState([]);
  const [idFestivalDensidad, setIdFestivalDensidad] = useState('');
  const [diaDensidad, setDiaDensidad] = useState('');
  const [horaDensidad, setHoraDensidad] = useState('');
  const [planoDensidad, setPlanoDensidad] = useState(null);
  const [cargandoDensidad, setCargandoDensidad] = useState(false);
  const [refrescandoDensidad, setRefrescandoDensidad] = useState(false);
  const [errorDensidad, setErrorDensidad] = useState('');
  const [revisionDensidad, setRevisionDensidad] = useState(0);
  const { rol } = useAuth();

  useEffect(() => {
    reporteService.obtenerReporte()
      .then(response => setDatos(response.data))
      .catch(error => console.error('Error cargando reporte:', error))
      .finally(() => setCargando(false));
  }, []);

  useEffect(() => {
    let vigente = true;
    densidadService.obtenerPeriodos()
      .then(({ data }) => {
        if (!vigente) return;
        const ordenados = [...data].sort((a, b) => a.hora.localeCompare(b.hora));
        setPeriodosDensidad(ordenados);
        const ultimo = ordenados.at(-1);
        if (ultimo) {
          setCargandoDensidad(true);
          setIdFestivalDensidad(String(ultimo.id_festival));
          setDiaDensidad(ultimo.hora.slice(0, 10));
          setHoraDensidad(ultimo.hora);
        }
      })
      .catch(error => {
        if (vigente) {
          setErrorDensidad(error.response?.data?.error ?? 'No se pudieron cargar los periodos de densidad.');
        }
      });
    return () => { vigente = false; };
  }, []);

  useEffect(() => {
    if (!idFestivalDensidad || !horaDensidad) return undefined;
    let vigente = true;
    densidadService.obtenerDensidad(idFestivalDensidad, horaDensidad)
      .then(({ data }) => {
        if (vigente) {
          setPlanoDensidad(data);
          setErrorDensidad('');
        }
      })
      .catch(error => {
        if (vigente) {
          setErrorDensidad(error.response?.data?.error ?? 'No se pudo cargar el mapa de densidad.');
        }
      })
      .finally(() => {
        if (vigente) setCargandoDensidad(false);
      });
    return () => { vigente = false; };
  }, [idFestivalDensidad, horaDensidad, revisionDensidad]);

  const festivalesDensidad = [...new Map(
    periodosDensidad.map(periodo => [String(periodo.id_festival), {
      id: String(periodo.id_festival),
      nombre: periodo.festival_nombre
    }])
  ).values()];
  const periodosFestival = periodosDensidad.filter(
    periodo => String(periodo.id_festival) === idFestivalDensidad
  );
  const diasDensidad = [...new Set(periodosFestival.map(periodo => periodo.hora.slice(0, 10)))];
  const periodosDia = periodosFestival.filter(periodo => periodo.hora.slice(0, 10) === diaDensidad);
  const indiceHora = Math.max(0, periodosDia.findIndex(periodo => periodo.hora === horaDensidad));
  const featuresDensidad = planoDensidad?.features ?? [];
  const topZonas = featuresDensidad.slice(0, 5).map(feature => ({
    nombre: feature.properties.nombre,
    cantidad_ingresos: feature.properties.cantidad_ingresos
  }));
  const topZonasPorProporcion = [...featuresDensidad]
    .sort((a, b) => Number(b.properties.porcentaje_capacidad) - Number(a.properties.porcentaje_capacidad))
    .slice(0, 5)
    .map(feature => ({
      nombre: feature.properties.nombre,
      porcentaje_capacidad: feature.properties.porcentaje_capacidad,
      nivel: feature.properties.nivel
    }));

  const cambiarFestivalDensidad = (idFestival) => {
    const disponibles = periodosDensidad.filter(periodo => String(periodo.id_festival) === idFestival);
    const ultimo = disponibles.at(-1);
    setCargandoDensidad(true);
    setIdFestivalDensidad(idFestival);
    if (ultimo) {
      setDiaDensidad(ultimo.hora.slice(0, 10));
      setHoraDensidad(ultimo.hora);
    }
  };

  const cambiarDiaDensidad = (dia) => {
    const ultimo = periodosFestival.filter(periodo => periodo.hora.slice(0, 10) === dia).at(-1);
    setCargandoDensidad(true);
    setDiaDensidad(dia);
    if (ultimo) setHoraDensidad(ultimo.hora);
  };

  const manejarRefresco = () => {
    setCargando(true);
    reporteService.actualizarReporte()
      .then(response => setDatos(response.data))
      .catch(error => console.error('Error refrescando reporte:', error))
      .finally(() => setCargando(false));
  };

  const manejarRefrescoDensidad = () => {
    setRefrescandoDensidad(true);
    setCargandoDensidad(true);
    setErrorDensidad('');
    densidadService.refrescar()
      .then(() => setRevisionDensidad(revision => revision + 1))
      .catch(error => {
        setCargandoDensidad(false);
        setErrorDensidad(error.response?.data?.error ?? 'No se pudo refrescar la densidad.');
      })
      .finally(() => setRefrescandoDensidad(false));
  };

  const renderTooltipDensidad = ({ properties }) => (
    <>
      <strong>{properties.nombre}</strong><br />
      {formatoNumero(properties.cantidad_ingresos)} accesos registrados<br />
      {formatoNumero(properties.ingresos_por_100m2)} accesos por 100 m²<br />
      Capacidad: {formatoNumero(properties.capacidad)}<br />
      Presión horaria: {formatoNumero(properties.porcentaje_capacidad)}% ({properties.nivel.replace('_', ' ')})
    </>
  );

  if (rol === 'ASISTENTE') return <Navigate to="/festivales" replace />;
  if (rol === 'PRODUCTOR') return <Navigate to="/festivales-produccion" replace />;
  if (cargando) return <div className="text-center mt-5 spinner-border text-primary" role="status" />;

  const datosBarras = datos.map(d => ({
    nombreCompleto: `${d.festival_nombre} - ${d.tipo_entrada}`,
    recaudacion: d.recaudacion_total
  }));
  const totalAforo = datos.reduce((sum, d) => sum + d.aforo_total, 0);
  const totalVendidos = datos.reduce((sum, d) => sum + d.tickets_vendidos, 0);
  const totalDisponibles = totalAforo - totalVendidos;
  const datosAnillo = [
    { name: 'Tickets Vendidos', value: totalVendidos },
    { name: 'Disponibles', value: totalDisponibles }
  ];
  const coloresAnillo = ['#198754', '#dee2e6'];

  return (
    <div className="container mt-4">
      <div className="d-flex justify-content-between align-items-center mb-4">
        <h2>Dashboard de Reportes</h2>
        <button className="btn btn-dark" onClick={manejarRefresco} disabled={cargando}>
          Actualizar Datos
        </button>
      </div>

      <div className="row mb-4">
        <div className="col-lg-8 mb-3">
          <div className="card shadow h-100 p-3">
            <h5 className="mb-3">Recaudación por Tipo de Entrada</h5>
            <div style={{ width: '100%', height: 300 }}>
              <ResponsiveContainer>
                <BarChart data={datosBarras} margin={{ top: 10, right: 10, left: 10, bottom: 5 }}>
                  <CartesianGrid strokeDasharray="3 3" />
                  <XAxis dataKey="nombreCompleto" hide />
                  <YAxis />
                  <Tooltip formatter={value => `$${Number(value).toLocaleString('es-CL')}`} />
                  <Legend />
                  <Bar dataKey="recaudacion" fill="#0d6efd" name="Recaudación ($)" radius={[4, 4, 0, 0]} />
                </BarChart>
              </ResponsiveContainer>
            </div>
          </div>
        </div>

        <div className="col-lg-4 mb-3">
          <div className="card shadow h-100 p-3">
            <h5 className="mb-3">Ocupación Global</h5>
            <div style={{ width: '100%', height: 300 }}>
              <ResponsiveContainer>
                <PieChart>
                  <Pie data={datosAnillo} innerRadius={60} outerRadius={100} paddingAngle={5} dataKey="value">
                    {datosAnillo.map((entry, index) => (
                      <Cell key={`cell-${index}`} fill={coloresAnillo[index]} />
                    ))}
                  </Pie>
                  <Tooltip />
                  <Legend />
                </PieChart>
              </ResponsiveContainer>
            </div>
          </div>
        </div>
      </div>

      <div className="card shadow p-3 mb-5">
        <h5 className="mb-3">Detalle por Festival</h5>
        <div className="table-responsive">
          <table className="table table-hover align-middle">
            <thead className="table-dark">
              <tr>
                <th>Festival</th>
                <th>Tipo Entrada</th>
                <th>Aforo Total</th>
                <th>Vendidos</th>
                <th>Recaudación</th>
                <th style={{ width: '25%' }}>Ocupación</th>
              </tr>
            </thead>
            <tbody>
              {datos.map((fila, idx) => {
                let colorBarra = 'bg-primary';
                if (fila.porcentaje_ocupacion >= 90) colorBarra = 'bg-danger';
                else if (fila.porcentaje_ocupacion >= 60) colorBarra = 'bg-success';
                else if (fila.porcentaje_ocupacion < 30) colorBarra = 'bg-warning';
                return (
                  <tr key={idx}>
                    <td>{fila.festival_nombre}</td>
                    <td>{fila.tipo_entrada}</td>
                    <td>{fila.aforo_total.toLocaleString('es-CL')}</td>
                    <td>{fila.tickets_vendidos.toLocaleString('es-CL')}</td>
                    <td>${fila.recaudacion_total.toLocaleString('es-CL')}</td>
                    <td>
                      <div className="d-flex align-items-center">
                        <span className="me-2" style={{ width: '50px' }}>{fila.porcentaje_ocupacion}%</span>
                        <div className="progress flex-grow-1" style={{ height: '8px' }}>
                          <div className={`progress-bar ${colorBarra}`} style={{ width: `${fila.porcentaje_ocupacion}%` }} />
                        </div>
                      </div>
                    </td>
                  </tr>
                );
              })}
            </tbody>
          </table>
        </div>
      </div>

      <section className="mb-5" aria-labelledby="densidad-titulo">
        <div className="d-flex flex-wrap justify-content-between align-items-center gap-3 mb-3">
          <div>
            <h2 id="densidad-titulo" className="mb-1">Mapa de calor de densidad de asistentes</h2>
            <p className="text-muted mb-0">
              El porcentaje compara los accesos registrados en esa hora con la capacidad de cada zona.
            </p>
          </div>
          <button
            className="btn btn-outline-dark"
            onClick={manejarRefrescoDensidad}
            disabled={refrescandoDensidad}
          >
            {refrescandoDensidad ? 'Refrescando...' : 'Refrescar densidad'}
          </button>
        </div>

        {errorDensidad && <div className="alert alert-danger" role="alert">{errorDensidad}</div>}

        {festivalesDensidad.length === 0 ? (
          <div className="card shadow p-4 text-muted">
            No hay accesos de zona disponibles para mostrar el mapa de densidad.
          </div>
        ) : (
          <>
            <div className="card shadow p-3 mb-3">
              <div className="row g-3 align-items-end">
                <div className="col-md-4">
                  <label htmlFor="festival-densidad" className="form-label">Festival</label>
                  <select
                    id="festival-densidad"
                    className="form-select"
                    value={idFestivalDensidad}
                    onChange={event => cambiarFestivalDensidad(event.target.value)}
                  >
                    {festivalesDensidad.map(festival => (
                      <option key={festival.id} value={festival.id}>{festival.nombre}</option>
                    ))}
                  </select>
                </div>
                <div className="col-md-3">
                  <label htmlFor="dia-densidad" className="form-label">Día</label>
                  <select
                    id="dia-densidad"
                    className="form-select"
                    value={diaDensidad}
                    onChange={event => cambiarDiaDensidad(event.target.value)}
                  >
                    {diasDensidad.map(dia => <option key={dia} value={dia}>{dia}</option>)}
                  </select>
                </div>
                <div className="col-md-5">
                  <label htmlFor="hora-densidad" className="form-label d-flex justify-content-between">
                    <span>Hora</span>
                    <strong>{horaDensidad.slice(11, 16)}</strong>
                  </label>
                  <input
                    id="hora-densidad"
                    type="range"
                    className="form-range"
                    min="0"
                    max={Math.max(periodosDia.length - 1, 0)}
                    step="1"
                    value={indiceHora}
                    disabled={periodosDia.length < 2}
                    onChange={event => {
                      setCargandoDensidad(true);
                      setHoraDensidad(periodosDia[Number(event.target.value)].hora);
                    }}
                  />
                </div>
              </div>
            </div>

            <div className="row g-3">
              <div className="col-lg-8">
                <div className="card shadow p-3 h-100">
                  <div className="d-flex flex-wrap gap-3 mb-3" aria-label="Leyenda de densidad">
                    {NIVELES_DENSIDAD.map(({ nivel, etiqueta }) => (
                      <span key={nivel} className="d-inline-flex align-items-center gap-2 small">
                        <span
                          aria-hidden="true"
                          className="rounded"
                          style={{ width: 16, height: 16, backgroundColor: COLORES_DENSIDAD[nivel] }}
                        />
                        {etiqueta}
                      </span>
                    ))}
                  </div>
                  {cargandoDensidad ? (
                    <div className="text-center p-5">
                      <span className="spinner-border text-primary" role="status" />
                    </div>
                  ) : planoDensidad ? (
                    <MapaRecinto
                      plano={planoDensidad}
                      estilo={estiloDensidad}
                      renderTooltip={renderTooltipDensidad}
                      alto={500}
                    />
                  ) : (
                    <div className="text-center text-muted p-5">Selecciona un periodo con accesos.</div>
                  )}
                  <small className="text-muted mt-2">
                    Los registros representan accesos por hora, no ocupación simultánea ni personas únicas.
                  </small>
                </div>
              </div>
              <div className="col-lg-4">
                <div className="card shadow p-3 mb-3">
                  <h5 className="mb-3">5 zonas con más accesos</h5>
                  {planoDensidad && (
                    <div style={{ width: '100%', height: 250 }}>
                      <ResponsiveContainer>
                        <BarChart data={topZonas} layout="vertical" margin={{ top: 5, right: 12, left: 8, bottom: 5 }}>
                          <CartesianGrid strokeDasharray="3 3" />
                          <XAxis type="number" allowDecimals={false} />
                          <YAxis type="category" dataKey="nombre" width={115} tick={{ fontSize: 12 }} />
                          <Tooltip formatter={value => formatoNumero(value)} />
                          <Bar dataKey="cantidad_ingresos" name="Accesos" fill="#0d6efd" radius={[0, 4, 4, 0]} />
                        </BarChart>
                      </ResponsiveContainer>
                    </div>
                  )}
                </div>
                <div className="card shadow p-3">
                  <h5 className="mb-1">5 zonas con mayor proporción de asistencia</h5>
                  <small className="text-muted">
                    Accesos de la hora seleccionada respecto a la capacidad de la zona.
                  </small>
                  {planoDensidad && (
                    <div style={{ width: '100%', height: 250 }}>
                      <ResponsiveContainer>
                        <BarChart
                          data={topZonasPorProporcion}
                          layout="vertical"
                          margin={{ top: 5, right: 12, left: 8, bottom: 5 }}
                        >
                          <CartesianGrid strokeDasharray="3 3" />
                          <XAxis type="number" tickFormatter={value => `${value}%`} />
                          <YAxis type="category" dataKey="nombre" width={115} tick={{ fontSize: 12 }} />
                          <Tooltip formatter={value => `${formatoNumero(value)}%`} />
                          <Bar
                            dataKey="porcentaje_capacidad"
                            name="Proporción de capacidad"
                            fill="#0d6efd"
                            radius={[0, 4, 4, 0]}
                          />
                        </BarChart>
                      </ResponsiveContainer>
                    </div>
                  )}
                </div>
              </div>
            </div>
          </>
        )}
      </section>
    </div>
  );
}

export default DashboardAdmin;
