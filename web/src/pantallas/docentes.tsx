import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { Plus } from 'lucide-react';
import { useState, type FormEvent } from 'react';
import { api, type Docente } from '../api';
import { avisar, Boton, Campo, Cargar, Dialogo, Tarjeta, Titulo, Vacio } from '../ui';

const sinAcentos = (t: string) => t.normalize('NFD').replace(/\p{M}/gu, '').toLowerCase();

export function PantallaDocentes() {
  const [busca, setBusca] = useState('');
  const [alta, setAlta] = useState(false);
  const [cambiar, setCambiar] = useState<Docente>();
  const consulta = useQuery({ queryKey: ['docentes'], queryFn: () => api<Docente[]>('/docentes') });
  return (
    <>
      <Titulo detalle={consulta.data && `${consulta.data.length} personas`} accion={<Boton onClick={() => setAlta(true)}><Plus size={18} aria-hidden /> Dar de alta</Boton>}>
        Docentes
      </Titulo>
      <Campo etiqueta="Buscar" type="search" placeholder="Nombre o DNI" value={busca} onChange={e => setBusca(e.target.value)} className="mb-5 max-w-md" />
      <Tarjeta className="overflow-hidden">
        <Cargar consulta={consulta}>
          {todos => {
            const lista = todos.filter(d => sinAcentos(d.nombre + ' ' + d.dni).includes(sinAcentos(busca.trim())));
            return lista.length === 0 ? <Vacio titulo="Nadie coincide con la búsqueda" /> : (
              <ul className="divide-y divide-linea">
                {lista.map(d => (
                  <li key={d.id} className="flex items-center justify-between gap-4 px-5 py-3">
                    <div className="min-w-0">
                      <p className="truncate font-semibold">{d.nombre}</p>
                      <p className="text-sm text-suave">{d.dni}</p>
                    </div>
                    <Boton tipo="suave" onClick={() => setCambiar(d)}>Nueva contraseña</Boton>
                  </li>
                ))}
              </ul>
            );
          }}
        </Cargar>
      </Tarjeta>
      <Dialogo titulo="Dar de alta" abierto={alta} alCerrar={() => setAlta(false)}><Alta alTerminar={() => setAlta(false)} /></Dialogo>
      <Dialogo titulo="Nueva contraseña" abierto={!!cambiar} alCerrar={() => setCambiar(undefined)}>
        {cambiar && <Cambio docente={cambiar} alTerminar={() => setCambiar(undefined)} />}
      </Dialogo>
    </>
  );
}

function Alta({ alTerminar }: { alTerminar: () => void }) {
  const cliente = useQueryClient();
  const crear = useMutation({
    meta: { callada: true },
    mutationFn: (datos: object) => api('/docentes', 'POST', datos),
    onSuccess: () => {
      avisar('Cuenta creada');
      cliente.invalidateQueries({ queryKey: ['docentes'] });
      alTerminar();
    },
  });
  const enviar = (e: FormEvent<HTMLFormElement>) => {
    e.preventDefault();
    crear.mutate(Object.fromEntries(new FormData(e.currentTarget)));
  };
  return (
    <form onSubmit={enviar} className="grid gap-4">
      <Campo etiqueta="DNI o NIE" name="dni" required autoCapitalize="characters" autoComplete="off" />
      <Campo etiqueta="Nombre" name="nombre" required autoComplete="off" />
      <Campo etiqueta="Apellidos" name="apellidos" required autoComplete="off" />
      <Campo etiqueta="Contraseña (8 caracteres o más)" name="password" type="password" required minLength={8} autoComplete="new-password" />
      <p role="alert" className="text-sm font-semibold text-perdida empty:hidden">{crear.error?.message}</p>
      <Boton cargando={crear.isPending}>Crear cuenta</Boton>
    </form>
  );
}

function Cambio({ docente, alTerminar }: { docente: Docente; alTerminar: () => void }) {
  const [password, setPassword] = useState('');
  const guardar = useMutation({
    meta: { callada: true },
    mutationFn: () => api(`/docentes/${encodeURIComponent(docente.dni)}/password`, 'PUT', { password }),
    onSuccess: () => {
      avisar('Contraseña cambiada');
      alTerminar();
    },
  });
  return (
    <form onSubmit={e => { e.preventDefault(); guardar.mutate(); }} className="grid gap-4">
      <p className="text-suave">Para {docente.nombre}. Se cerrará su sesión donde la tenga abierta.</p>
      <Campo etiqueta="Contraseña (8 caracteres o más)" type="password" required minLength={8} autoComplete="new-password" value={password} onChange={e => setPassword(e.target.value)} />
      <p role="alert" className="text-sm font-semibold text-perdida empty:hidden">{guardar.error?.message}</p>
      <Boton cargando={guardar.isPending}>Guardar contraseña</Boton>
    </form>
  );
}
