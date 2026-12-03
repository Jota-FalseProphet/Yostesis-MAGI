import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { api, dia, duracion, hora, type Hoy, type Inicio, type Usuario } from '../api';
import { ir } from '../app';
import { OjoReloj } from '../ojo';
import { avisar, Boton, Cargar, Tarjeta, Titulo, Vacio } from '../ui';
import { FilaGuardia } from './guardias';

export function PantallaInicio({ usuario }: { usuario: Usuario }) {
  const consulta = useQuery({ queryKey: ['inicio'], queryFn: () => api<Inicio>('/inicio'), refetchInterval: 60_000 });
  return (
    <>
      <Titulo detalle={consulta.data && <span className="first-letter:uppercase inline-block">{dia(consulta.data.fecha)}</span>}>
        Hola, {usuario.nombre.split(' ')[0]}
      </Titulo>
      <Cargar consulta={consulta}>
        {d => (
          <div className="grid items-start gap-5 xl:grid-cols-[1.05fr_1fr]">
            <div className="grid gap-5">
              <Jornada hoy={d.fichaje} />
              <Semana dias={d.semana} hoy={d.fecha} segundosHoy={d.fichaje.segundos} />
            </div>
            <Tarjeta className="overflow-hidden">
              <div className="flex items-center justify-between gap-3 px-5 pt-5 pb-3">
                <h2 className="text-lg font-bold tracking-tight">Clases sin docente</h2>
                <button onClick={() => ir('/guardias')} className="min-h-11 text-sm font-semibold text-suave hover:text-tinta">Ver todas</button>
              </div>
              {usuario.admin && (
                <p className="px-5 pb-3 text-sm text-suave">
                  Hoy: {d.guardias.libres} por cubrir, {d.guardias.cubiertas} cubiertas y {d.guardias.perdidas} que se quedaron sin nadie.
                </p>
              )}
              {d.proximas.length === 0
                ? <Vacio titulo="Todo cubierto">Si falta alguien, la clase aparecerá aquí.</Vacio>
                : <ul className="divide-y divide-linea">{d.proximas.map(g => <FilaGuardia key={g.idSesion} g={g} usuario={usuario} />)}</ul>}
            </Tarjeta>
          </div>
        )}
      </Cargar>
    </>
  );
}

function Jornada({ hoy }: { hoy: Hoy }) {
  const cliente = useQueryClient();
  const fichar = useMutation({
    mutationFn: () => api<Hoy>(hoy.dentro ? '/fichajes/salida' : '/fichajes/entrada', 'POST'),
    onSuccess: nuevo => {
      cliente.setQueryData<Inicio>(['inicio'], d => d && { ...d, fichaje: nuevo });
      avisar(nuevo.dentro ? 'Jornada en marcha' : `Jornada terminada: ${duracion(nuevo.segundos)} h`);
    },
    onError: () => cliente.invalidateQueries({ queryKey: ['inicio'] }),
  });
  const ultimo = hoy.tramos.at(-1);
  return (
    <Tarjeta className="px-6 pt-7 pb-6 text-center">
      <OjoReloj hoy={hoy} />
      <p className="mt-3 mb-5 text-suave">
        {hoy.dentro && ultimo ? `Desde las ${hora(ultimo.entrada)}`
          : ultimo?.salida ? `Saliste a las ${hora(ultimo.salida)}` : 'Aún no has fichado hoy'}
      </p>
      <Boton tipo={hoy.dentro ? 'suave' : 'principal'} className="min-h-13 w-full max-w-80 text-base" cargando={fichar.isPending} onClick={() => fichar.mutate()}>
        {hoy.dentro ? 'Terminar jornada' : hoy.segundos > 0 ? 'Volver a entrar' : 'Empezar jornada'}
      </Boton>
    </Tarjeta>
  );
}

function Semana({ dias, hoy, segundosHoy }: { dias: Inicio['semana']; hoy: string; segundosHoy: number }) {
  const valores = dias.map(d => ({ ...d, segundos: d.fecha === hoy ? segundosHoy : d.segundos }));
  const total = valores.reduce((s, d) => s + d.segundos, 0);
  return (
    <Tarjeta className="p-5">
      <div className="mb-4 flex items-baseline justify-between">
        <h2 className="text-lg font-bold tracking-tight">Esta semana</h2>
        <span className="font-semibold tabular-nums">{duracion(total)} h</span>
      </div>
      <ul className="grid grid-cols-5 gap-3">
        {valores.map(d => (
          <li key={d.fecha} className="text-center">
            <div className="flex h-20 items-end overflow-hidden rounded-xl bg-linea">
              <div
                className={`w-full rounded-xl ${d.fecha === hoy ? 'bg-magi' : 'bg-magi/40'}`}
                style={{ height: `${Math.min(d.segundos / (8 * 3600), 1) * 100}%` }}
              />
            </div>
            <p className={`mt-2 text-sm capitalize ${d.fecha === hoy ? 'font-bold' : 'text-suave'}`}>{dia(d.fecha, { weekday: 'short' })}</p>
            <p className="text-xs text-suave tabular-nums">{d.segundos > 0 ? duracion(d.segundos) : '–'}</p>
          </li>
        ))}
      </ul>
    </Tarjeta>
  );
}
