import { keepPreviousData, useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { Check, ChevronLeft, ChevronRight } from 'lucide-react';
import { useState } from 'react';
import { api, dia, hora, iso, type Guardia, type Hecha, type Usuario } from '../api';
import { avisar, Boton, Cargar, Dialogo, Tarjeta, Titulo, Vacio } from '../ui';

export function FilaGuardia({ g, usuario, deHoy = true }: { g: Guardia; usuario: Usuario; deHoy?: boolean }) {
  const cliente = useQueryClient();
  const [preguntar, setPreguntar] = useState(false);
  const cubrir = useMutation({
    mutationFn: () => api(`/guardias/${g.idSesion}`, 'POST'),
    onSuccess: () => avisar('Guardia tuya. ¡Gracias!'),
    onSettled: () => {
      setPreguntar(false);
      cliente.invalidateQueries({ queryKey: ['inicio'] });
      cliente.invalidateQueries({ queryKey: ['guardias'] });
    },
  });
  return (
    <li className="flex items-center gap-4 px-5 py-4">
      <div className="w-12 shrink-0 text-sm tabular-nums">
        <p className="font-bold">{hora(g.desde)}</p>
        <p className="text-suave">{hora(g.hasta)}</p>
      </div>
      <div className="min-w-0 flex-1">
        <p className="flex flex-wrap gap-x-2 font-bold">{g.grupo ?? 'Sin grupo'}<span className="font-medium text-suave">{g.aula}</span></p>
        <p className="text-sm text-suave">Falta {g.ausente}</p>
        {g.cubre && !g.mia && <p className="text-sm font-semibold text-cubierta">La cubre {g.cubre}</p>}
      </div>
      {g.mia ? <span className="flex items-center gap-1.5 text-sm font-bold text-cubierta"><Check size={18} aria-hidden /> Tuya</span>
        : g.estado === 'PERDIDA' ? <span className="text-sm font-bold text-perdida">Sin cubrir</span>
        : g.estado === 'LIBRE' && deHoy && !usuario.admin ? <Boton onClick={() => setPreguntar(true)}>Cubrir</Boton>
        : g.estado === 'LIBRE' ? <span className="text-sm font-bold">Por cubrir</span>
        : <Check size={20} className="text-cubierta" aria-label="Cubierta" />}
      <Dialogo titulo="¿Cubres esta guardia?" abierto={preguntar} alCerrar={() => setPreguntar(false)}>
        <p className="mb-6 text-suave">{g.grupo}, {g.aula}, de {hora(g.desde)} a {hora(g.hasta)}. Quedará a tu nombre.</p>
        <div className="flex justify-end gap-3">
          <Boton tipo="suave" onClick={() => setPreguntar(false)}>Ahora no</Boton>
          <Boton cargando={cubrir.isPending} onClick={() => cubrir.mutate()}>Cubrir guardia</Boton>
        </div>
      </Dialogo>
    </li>
  );
}

export function PantallaGuardias({ usuario }: { usuario: Usuario }) {
  const inicio = useQuery({ queryKey: ['inicio'], queryFn: () => api<{ fecha: string }>('/inicio') });
  const hoy = inicio.data?.fecha;
  const [elegida, setElegida] = useState<string>();
  const fecha = elegida ?? hoy;
  const consulta = useQuery({
    queryKey: ['guardias', fecha], enabled: !!fecha, refetchInterval: 60_000, placeholderData: keepPreviousData,
    queryFn: () => api<Guardia[]>(`/guardias?fecha=${fecha}`),
  });
  const mover = (dias: number) => {
    const d = new Date(fecha + 'T12:00');
    do d.setDate(d.getDate() + dias); while (d.getDay() === 0 || d.getDay() === 6);
    setElegida(iso(d));
  };
  return (
    <>
      <Titulo
        detalle="Clases que se han quedado sin su docente"
        accion={fecha && (
          <div className="flex items-center gap-1">
            <Boton tipo="suave" className="w-11 px-0!" aria-label="Día anterior" onClick={() => mover(-1)}><ChevronLeft size={20} /></Boton>
            <span className="min-w-36 text-center text-sm font-bold first-letter:uppercase">
              {fecha === hoy ? 'Hoy' : dia(fecha, { weekday: 'short', day: 'numeric', month: 'long' })}
            </span>
            <Boton tipo="suave" className="w-11 px-0!" aria-label="Día siguiente" onClick={() => mover(1)}><ChevronRight size={20} /></Boton>
          </div>
        )}
      >
        Guardias
      </Titulo>
      <Tarjeta className="overflow-hidden">
        <Cargar consulta={consulta}>
          {lista => lista.length === 0
            ? <Vacio titulo="Nadie falta este día">No hay clases que cubrir.</Vacio>
            : <ul className="divide-y divide-linea">{lista.map(g => <FilaGuardia key={g.idSesion} g={g} usuario={usuario} deHoy={fecha === hoy} />)}</ul>}
        </Cargar>
      </Tarjeta>
    </>
  );
}

export function PantallaHistorial({ usuario }: { usuario: Usuario }) {
  const consulta = useQuery({ queryKey: ['guardias', 'historico'], queryFn: () => api<Hecha[]>('/guardias/historico') });
  return (
    <>
      <Titulo detalle={usuario.admin ? 'Las últimas 300 guardias del centro' : 'Guardias que has cubierto'}>Historial</Titulo>
      <Cargar consulta={consulta}>
        {lista => {
          if (lista.length === 0) return <Tarjeta><Vacio titulo="Aún no has cubierto ninguna">Cuando cubras una guardia, quedará apuntada aquí.</Vacio></Tarjeta>;
          const porDia = Map.groupBy(lista, h => h.fecha);
          return [...porDia].map(([fecha, hechas]) => (
            <section key={fecha} className="mb-6">
              <h2 className="mb-2 px-1 text-sm font-bold text-suave first-letter:uppercase">{dia(fecha)}</h2>
              <Tarjeta>
                <ul className="divide-y divide-linea">
                  {hechas.map((h, i) => (
                    <li key={i} className="flex gap-4 px-5 py-3.5">
                      <span className="w-12 shrink-0 text-sm font-bold tabular-nums">{hora(h.desde)}</span>
                      <div className="min-w-0">
                        <p className="flex flex-wrap gap-x-2 font-bold">{h.grupo}<span className="font-medium text-suave">{h.aula}</span></p>
                        <p className="text-sm text-suave">{usuario.admin ? `${h.cubre} cubrió a ${h.ausente}` : `En lugar de ${h.ausente}`}</p>
                      </div>
                    </li>
                  ))}
                </ul>
              </Tarjeta>
            </section>
          ));
        }}
      </Cargar>
    </>
  );
}
