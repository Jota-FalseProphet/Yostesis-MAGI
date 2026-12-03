import { useQuery } from '@tanstack/react-query';
import { CalendarX2, ChartNoAxesColumn, CircleQuestionMark, Ellipsis, Eye, History, ShieldCheck, UserRound, UsersRound, type LucideIcon } from 'lucide-react';
import { useEffect, useState, type MouseEvent, type ReactNode } from 'react';
import { api, ErrorApi, type Usuario } from './api';
import { Boton, Logo } from './ui';
import { Entrar } from './pantallas/entrar';
import { PantallaInicio } from './pantallas/inicio';
import { PantallaGuardias, PantallaHistorial } from './pantallas/guardias';
import { PantallaInformes } from './pantallas/informes';
import { PantallaAusencia } from './pantallas/ausencia';
import { PantallaDocentes } from './pantallas/docentes';
import { PantallaAyuda } from './pantallas/ayuda';
import { PantallaPerfil } from './pantallas/perfil';

type Pantalla = { ruta: string; nombre: string; icono: LucideIcon; ver: (u: Usuario) => ReactNode; admin?: boolean };

const PANTALLAS: Pantalla[] = [
  { ruta: '/', nombre: 'Inicio', icono: Eye, ver: u => <PantallaInicio usuario={u} /> },
  { ruta: '/guardias', nombre: 'Guardias', icono: ShieldCheck, ver: u => <PantallaGuardias usuario={u} /> },
  { ruta: '/informes', nombre: 'Informes', icono: ChartNoAxesColumn, ver: () => <PantallaInformes />, admin: true },
  { ruta: '/historial', nombre: 'Historial', icono: History, ver: u => <PantallaHistorial usuario={u} /> },
  { ruta: '/ausencia', nombre: 'Apuntar ausencia', icono: CalendarX2, ver: () => <PantallaAusencia />, admin: true },
  { ruta: '/docentes', nombre: 'Docentes', icono: UsersRound, ver: () => <PantallaDocentes />, admin: true },
  { ruta: '/ayuda', nombre: 'Ayuda', icono: CircleQuestionMark, ver: u => <PantallaAyuda usuario={u} /> },
  { ruta: '/perfil', nombre: 'Perfil', icono: UserRound, ver: u => <PantallaPerfil usuario={u} /> },
];

export const ir = (ruta: string) => {
  history.pushState(null, '', ruta);
  dispatchEvent(new PopStateEvent('popstate'));
  scrollTo(0, 0);
};

function Enlace({ ruta, actual, className, children }: { ruta: string; actual: boolean; className: string; children: ReactNode }) {
  const pulsar = (e: MouseEvent) => {
    if (e.ctrlKey || e.metaKey || e.shiftKey) return;
    e.preventDefault();
    ir(ruta);
  };
  return <a href={ruta} onClick={pulsar} aria-current={actual ? 'page' : undefined} className={className}>{children}</a>;
}

export function App() {
  const [ruta, setRuta] = useState(location.pathname);
  useEffect(() => {
    const mirar = () => setRuta(location.pathname);
    addEventListener('popstate', mirar);
    return () => removeEventListener('popstate', mirar);
  }, []);
  const yo = useQuery({
    queryKey: ['yo'],
    staleTime: Infinity,
    queryFn: () => api<Usuario>('/auth/yo').catch(e => {
      if (e instanceof ErrorApi && e.estado === 401) return null;
      throw e;
    }),
  });

  if (yo.error) {
    return (
      <main className="grid min-h-dvh place-content-center gap-4 p-6 text-center">
        <p className="font-semibold">{yo.error.message}</p>
        <Boton tipo="suave" cargando={yo.isFetching} onClick={() => yo.refetch()}>Reintentar</Boton>
      </main>
    );
  }
  if (yo.data === undefined) return null;
  if (yo.data === null) return ruta === '/ayuda' ? <main className="px-4 py-8 sm:py-12"><PantallaAyuda /></main> : <Entrar />;

  const usuario = yo.data;
  const visibles = PANTALLAS.filter(p => !p.admin || usuario.admin);
  const actual = visibles.find(p => p.ruta === ruta);
  const directas = visibles.length > 4 ? visibles.slice(0, 3) : visibles;
  const resto = visibles.slice(directas.length);
  const enMas = ruta === '/mas' || resto.some(p => p.ruta === ruta);
  const abajo = 'flex min-h-13 flex-1 flex-col items-center justify-center gap-0.5 rounded-2xl text-[11px] font-semibold transition';

  return (
    <div className="mx-auto max-w-[1180px] lg:grid lg:grid-cols-[230px_1fr] lg:gap-10 lg:p-6">
      <nav aria-label="Principal" className="cristal sticky top-6 hidden h-[calc(100dvh-3rem)] flex-col gap-1 rounded-[24px] p-4 lg:flex">
        <Enlace ruta="/ayuda" actual={false} className="mb-5 flex items-center gap-4 rounded-xl px-2 py-1">
          <Logo className="h-22" />
          <img src="/rotulo.png" alt="Qué es M.A.G.I" className="h-5" />
        </Enlace>
        {visibles.map(p => (
          <Enlace
            key={p.ruta} ruta={p.ruta} actual={p === actual}
            className={`flex min-h-11 items-center gap-3 rounded-xl px-3 text-[15px] font-semibold transition ${p.ruta === '/ayuda' ? 'mt-auto' : ''} ${
              p === actual ? 'bg-tinta text-[var(--fondo)]' : 'text-suave hover:bg-linea hover:text-tinta'}`}
          >
            <p.icono size={20} aria-hidden /> {p.nombre}
          </Enlace>
        ))}
      </nav>

      <main className="min-w-0 px-4 pt-6 pb-32 sm:px-6 lg:px-0 lg:pt-4 lg:pb-8">
        {actual?.ver(usuario) ?? (
          <ul className="cristal divide-y divide-linea rounded-[20px] px-2">
            {(ruta === '/mas' ? resto : visibles).map(p => (
              <li key={p.ruta}>
                <Enlace ruta={p.ruta} actual={false} className="flex min-h-15 items-center gap-4 px-3 font-semibold">
                  <p.icono size={22} className="text-suave" aria-hidden /> {p.nombre}
                </Enlace>
              </li>
            ))}
          </ul>
        )}
      </main>

      <nav
        aria-label="Principal"
        className="flotante fixed inset-x-3 bottom-[calc(.75rem+env(safe-area-inset-bottom))] z-40 flex gap-1 rounded-[24px] p-1.5 lg:hidden"
      >
        {directas.map(p => (
          <Enlace key={p.ruta} ruta={p.ruta} actual={p === actual} className={`${abajo} ${p === actual ? 'bg-tinta text-[var(--fondo)]' : 'text-suave'}`}>
            <p.icono size={21} aria-hidden /> {p.nombre}
          </Enlace>
        ))}
        {resto.length > 0 && (
          <Enlace ruta="/mas" actual={enMas} className={`${abajo} ${enMas ? 'bg-tinta text-[var(--fondo)]' : 'text-suave'}`}>
            <Ellipsis size={21} aria-hidden /> Más
          </Enlace>
        )}
      </nav>
    </div>
  );
}
