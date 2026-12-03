import { keepPreviousData, useQuery } from '@tanstack/react-query';
import { Download } from 'lucide-react';
import { useState } from 'react';
import { api, dia, hora, iso, type Docente, type Falta, type Grupo } from '../api';
import { Boton, Cargar, Opciones, Selector, Tarjeta, Titulo, Vacio } from '../ui';

type Periodo = 'semana' | 'mes' | 'trimestre' | 'curso';

function rango(p: Periodo): [string, string] {
  const hoy = new Date();
  const a = hoy.getFullYear(), m = hoy.getMonth();
  if (p === 'semana') {
    const lunes = new Date(a, m, hoy.getDate() - ((hoy.getDay() + 6) % 7));
    return [iso(lunes), iso(new Date(a, lunes.getMonth(), lunes.getDate() + 6))];
  }
  if (p === 'mes') return [iso(new Date(a, m, 1)), iso(new Date(a, m + 1, 0))];
  if (p === 'trimestre') return [iso(new Date(a, m - 2, 1)), iso(new Date(a, m + 1, 0))];
  const inicio = m >= 8 ? a : a - 1;
  return [`${inicio}-09-01`, `${inicio + 1}-06-30`];
}

const pasada = (f: Falta) => new Date(`${f.fecha}T${f.hasta}`) < new Date();

export function PantallaInformes() {
  const [periodo, setPeriodo] = useState<Periodo>('semana');
  const [idDocente, setDocente] = useState('');
  const [idGrupo, setGrupo] = useState('');
  const docentes = useQuery({ queryKey: ['docentes'], queryFn: () => api<Docente[]>('/docentes') });
  const grupos = useQuery({ queryKey: ['grupos'], queryFn: () => api<Grupo[]>('/grupos') });

  const [desde, hasta] = rango(periodo);
  const filtro = new URLSearchParams({ desde, hasta });
  if (idDocente) filtro.set('idDocente', idDocente);
  if (idGrupo) filtro.set('idGrupo', idGrupo);
  const consulta = useQuery({
    queryKey: ['informe', filtro.toString()], placeholderData: keepPreviousData,
    queryFn: () => api<Falta[]>(`/informes/faltas?${filtro}`),
  });

  return (
    <>
      <Titulo detalle={`Del ${dia(desde, { day: 'numeric', month: 'long' })} al ${dia(hasta, { day: 'numeric', month: 'long' })}`}>Informe de faltas</Titulo>
      <Tarjeta className="mb-5 grid gap-5 p-5">
        <Opciones
          nombre="Periodo" valor={periodo} alCambiar={setPeriodo}
          opciones={[['semana', 'Semana'], ['mes', 'Mes'], ['trimestre', 'Tres meses'], ['curso', 'Curso']]}
        />
        <div className="grid gap-4 sm:grid-cols-2">
          <Selector etiqueta="Docente" value={idDocente} onChange={e => setDocente(e.target.value)}>
            <option value="">Todo el profesorado</option>
            {docentes.data?.map(d => <option key={d.id} value={d.id}>{d.nombre}</option>)}
          </Selector>
          <Selector etiqueta="Grupo" value={idGrupo} onChange={e => setGrupo(e.target.value)}>
            <option value="">Todos los grupos</option>
            {grupos.data?.map(g => <option key={g.id} value={g.id}>{g.nombre}</option>)}
          </Selector>
        </div>
      </Tarjeta>
      <Cargar consulta={consulta}>
        {filas => {
          const cubiertas = filas.filter(f => f.cubre).length;
          return (
            <>
              <div className="mb-4 flex flex-wrap items-center justify-between gap-3 px-1">
                <p>
                  <b className="text-lg">{filas.length}</b> {filas.length === 1 ? 'clase' : 'clases'} sin docente
                  {filas.length > 0 && <span className="text-suave">, {cubiertas} {cubiertas === 1 ? 'cubierta' : 'cubiertas'}</span>}
                </p>
                {filas.length > 0 && (
                  <div className="flex gap-2">
                    {(['pdf', 'xlsx'] as const).map(ext => (
                      <Boton key={ext} tipo="suave" onClick={() => location.assign(`/api/informes/faltas.${ext}?${filtro}`)}>
                        <Download size={17} aria-hidden /> {ext === 'pdf' ? 'PDF' : 'Excel'}
                      </Boton>
                    ))}
                  </div>
                )}
              </div>
              <Tarjeta className={`overflow-hidden transition-opacity ${consulta.isPlaceholderData ? 'opacity-60' : ''}`}>
                {filas.length === 0 ? <Vacio titulo="Sin faltas en este periodo" /> : (
                  <ul className="divide-y divide-linea">
                    {filas.slice(0, 200).map((f, i) => (
                      <li key={i} className="grid grid-cols-[4.5rem_1fr] gap-x-4 px-5 py-3 text-[15px] md:grid-cols-[4.5rem_1fr_8rem_1fr]">
                        <span className="text-sm tabular-nums"><b>{dia(f.fecha, { day: 'numeric', month: 'short' })}</b><br /><span className="text-suave">{hora(f.desde)}</span></span>
                        <span className="self-center font-semibold">{f.docente}<span className="font-medium text-suave md:hidden"> · {f.grupo}</span></span>
                        <span className="hidden self-center text-suave md:block">{f.grupo}</span>
                        <span className={`col-start-2 self-center text-sm font-semibold md:col-start-auto ${
                          f.cubre ? 'text-cubierta' : pasada(f) ? 'text-perdida' : 'text-suave'}`}>
                          {f.cubre ?? (pasada(f) ? 'Sin cubrir' : 'Por cubrir')}
                        </span>
                      </li>
                    ))}
                  </ul>
                )}
              </Tarjeta>
              {filas.length > 200 && <p className="mt-3 text-center text-sm text-suave">Se ven las 200 más recientes. El PDF y el Excel las llevan todas.</p>}
            </>
          );
        }}
      </Cargar>
    </>
  );
}
