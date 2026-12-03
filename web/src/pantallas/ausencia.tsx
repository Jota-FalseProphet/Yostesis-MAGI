import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { useState, type FormEvent } from 'react';
import { api, hora, iso, type Docente, type Sesion } from '../api';
import { avisar, Boton, Campo, Cargar, Opciones, Selector, Tarjeta, Titulo } from '../ui';

export function PantallaAusencia() {
  const cliente = useQueryClient();
  const [idDocente, setDocente] = useState('');
  const [fecha, setFecha] = useState(iso(new Date()));
  const [motivo, setMotivo] = useState<'BAJA_MEDICA' | 'PERMISO' | 'OTROS'>('BAJA_MEDICA');
  const [cuanto, setCuanto] = useState<'dia' | 'clases'>('dia');
  const [elegidas, setElegidas] = useState<number[]>([]);
  const docentes = useQuery({ queryKey: ['docentes'], queryFn: () => api<Docente[]>('/docentes') });
  const sesiones = useQuery({
    queryKey: ['sesiones', idDocente, fecha], enabled: !!idDocente && !!fecha,
    queryFn: () => api<Sesion[]>(`/ausencias/sesiones?idDocente=${idDocente}&fecha=${fecha}`),
  });
  const guardar = useMutation({
    mutationFn: () => api('/ausencias', 'POST', {
      idDocente: Number(idDocente), fecha, motivo, diaCompleto: cuanto === 'dia', sesiones: elegidas,
    }),
    onSuccess: () => {
      avisar('Ausencia apuntada');
      setDocente('');
      setElegidas([]);
      cliente.invalidateQueries({ queryKey: ['inicio'] });
      cliente.invalidateQueries({ queryKey: ['guardias'] });
    },
  });
  const enviar = (e: FormEvent) => {
    e.preventDefault();
    guardar.mutate();
  };
  return (
    <>
      <Titulo detalle="Sus clases saldrán en Guardias para que alguien las cubra">Apuntar ausencia</Titulo>
      <Tarjeta className="max-w-2xl p-5 sm:p-7">
        <form onSubmit={enviar} className="grid gap-6">
          <div className="grid gap-4 sm:grid-cols-[1fr_12rem]">
            <Selector etiqueta="Docente" required value={idDocente} onChange={e => { setDocente(e.target.value); setElegidas([]); }}>
              <option value="" disabled>Elige a alguien</option>
              {docentes.data?.map(d => <option key={d.id} value={d.id}>{d.nombre}</option>)}
            </Selector>
            <Campo etiqueta="Día" type="date" required value={fecha} onChange={e => { setFecha(e.target.value); setElegidas([]); }} />
          </div>
          <Opciones nombre="Motivo" valor={motivo} alCambiar={setMotivo} opciones={[['BAJA_MEDICA', 'Baja médica'], ['PERMISO', 'Permiso'], ['OTROS', 'Otro motivo']]} />
          <Opciones nombre="Duración" valor={cuanto} alCambiar={setCuanto} opciones={[['dia', 'Todo el día'], ['clases', 'Solo algunas clases']]} />
          {cuanto === 'clases' && (!idDocente ? <p className="text-sm text-suave">Elige primero a la persona.</p> : (
            <Cargar consulta={sesiones}>
              {lista => lista.length === 0 ? <p className="text-sm text-suave">No tiene clases ese día.</p> : (
                <fieldset className="grid gap-2 sm:grid-cols-2">
                  <legend className="sr-only">Clases a las que falta</legend>
                  {lista.map(s => (
                    <label key={s.id} className="flex min-h-12 cursor-pointer items-center gap-3 rounded-xl border border-linea bg-campo px-4">
                      <input
                        type="checkbox" className="size-5 accent-magi" checked={elegidas.includes(s.id)}
                        onChange={e => setElegidas(e.target.checked ? [...elegidas, s.id] : elegidas.filter(x => x !== s.id))}
                      />
                      <span className="font-semibold tabular-nums">{hora(s.desde)}</span>
                      <span className="text-suave">{s.grupo}</span>
                    </label>
                  ))}
                </fieldset>
              )}
            </Cargar>
          ))}
          <Boton className="justify-self-start" cargando={guardar.isPending} disabled={!idDocente || (cuanto === 'clases' && elegidas.length === 0)}>
            Apuntar ausencia
          </Boton>
        </form>
      </Tarjeta>
    </>
  );
}
