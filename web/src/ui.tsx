import { useEffect, useId, useRef, useState, type ComponentProps, type ReactNode } from 'react';
import { CircleAlert, CircleCheck, LoaderCircle } from 'lucide-react';

const unir = (...clases: (string | false | undefined)[]) => clases.filter(Boolean).join(' ');

/** El dibujo original. En oscuro es el mismo, con los trazos grises en claro para que se vean. */
export function Logo({ className }: { className?: string }) {
  return (
    <picture>
      <source srcSet="/logo-oscuro.png" media="(prefers-color-scheme: dark)" />
      <img src="/logo.png" alt="" className={className} />
    </picture>
  );
}

export function Tarjeta({ className, ...props }: ComponentProps<'section'>) {
  return <section className={unir('cristal rounded-[20px]', className)} {...props} />;
}

type BotonProps = ComponentProps<'button'> & { tipo?: 'principal' | 'suave'; cargando?: boolean };

export function Boton({ tipo = 'principal', cargando, className, children, disabled, ...props }: BotonProps) {
  return (
    <button
      className={unir(
        'inline-flex min-h-11 items-center justify-center gap-2 rounded-full px-5 text-[15px] font-semibold whitespace-nowrap transition active:scale-[.98] disabled:opacity-55',
        tipo === 'principal' ? 'bg-magi text-sobremagi hover:brightness-95' : 'border border-linea bg-campo hover:bg-linea',
        className,
      )}
      disabled={disabled || cargando}
      {...props}
    >
      {cargando && <LoaderCircle size={18} className="animate-spin" aria-hidden />}
      {children}
    </button>
  );
}

const control = 'h-12 w-full min-w-0 rounded-xl border border-linea bg-campo px-3.5 text-[15px] outline-offset-0';

export function Campo({ etiqueta, className, ...props }: ComponentProps<'input'> & { etiqueta: string }) {
  const id = useId();
  return (
    <div className={className}>
      <label htmlFor={id} className="mb-1.5 block text-[13px] font-semibold text-suave">{etiqueta}</label>
      <input id={id} className={control} {...props} />
    </div>
  );
}

export function Selector({ etiqueta, className, children, ...props }: ComponentProps<'select'> & { etiqueta: string }) {
  const id = useId();
  return (
    <div className={className}>
      <label htmlFor={id} className="mb-1.5 block text-[13px] font-semibold text-suave">{etiqueta}</label>
      <select id={id} className={unir(control, '[&>option]:bg-[var(--flotante)]')} {...props}>{children}</select>
    </div>
  );
}

/** Opciones en pastillas: una fila de radios con su semántica. */
export function Opciones<T extends string>({ nombre, valor, opciones, alCambiar }: {
  nombre: string; valor: T; opciones: [T, string][]; alCambiar: (v: T) => void;
}) {
  return (
    <div role="radiogroup" aria-label={nombre} className="flex flex-wrap gap-2">
      {opciones.map(([v, texto]) => (
        <button
          key={v} type="button" role="radio" aria-checked={v === valor} onClick={() => alCambiar(v)}
          className={unir('min-h-11 rounded-full px-4 text-sm font-semibold transition',
            v === valor ? 'bg-tinta text-[var(--fondo)]' : 'border border-linea bg-campo hover:bg-linea')}
        >
          {texto}
        </button>
      ))}
    </div>
  );
}

export function Titulo({ children, detalle, accion }: { children: ReactNode; detalle?: ReactNode; accion?: ReactNode }) {
  return (
    <header className="mb-6 flex flex-wrap items-end justify-between gap-4">
      <div>
        <h1 className="text-[28px] leading-tight font-bold tracking-tight">{children}</h1>
        {detalle && <p className="mt-1 text-suave">{detalle}</p>}
      </div>
      {accion}
    </header>
  );
}

export function Vacio({ titulo, children }: { titulo: string; children?: ReactNode }) {
  return (
    <div className="px-6 py-14 text-center">
      <p className="font-semibold">{titulo}</p>
      {children && <p className="mx-auto mt-1 max-w-sm text-sm text-suave">{children}</p>}
    </div>
  );
}

/** Estados de una consulta: cargando, error con reintento o el contenido. */
export function Cargar<T>({ consulta, children }: {
  consulta: { data?: T; error: Error | null; isFetching: boolean; refetch: () => unknown }; children: (datos: T) => ReactNode;
}) {
  if (consulta.data !== undefined) return children(consulta.data);
  if (consulta.error) {
    return (
      <div className="px-6 py-14 text-center">
        <p className="mb-4 font-semibold">{consulta.error.message}</p>
        <Boton tipo="suave" cargando={consulta.isFetching} onClick={() => consulta.refetch()}>Reintentar</Boton>
      </div>
    );
  }
  return <div className="grid place-items-center py-16 text-suave"><LoaderCircle className="animate-spin" aria-label="Cargando" /></div>;
}

export function Dialogo({ titulo, abierto, alCerrar, children }: {
  titulo: string; abierto: boolean; alCerrar: () => void; children: ReactNode;
}) {
  const ref = useRef<HTMLDialogElement>(null);
  useEffect(() => {
    if (abierto) ref.current?.showModal();
    else ref.current?.close();
  }, [abierto]);
  return (
    <dialog
      ref={ref} aria-label={titulo} onClose={alCerrar}
      onClick={e => e.target === ref.current && alCerrar()}
      className="flotante m-auto w-[min(27rem,calc(100vw-2rem))] rounded-[24px] text-tinta"
    >
      {abierto && (
        <div className="p-6">
          <h2 className="mb-4 text-xl font-bold tracking-tight">{titulo}</h2>
          {children}
        </div>
      )}
    </dialog>
  );
}

/* ── Avisos ── */
type Aviso = { texto: string; mal?: boolean; n: number };
let publicar: (a: Aviso) => void = () => {};
export const avisar = (texto: string, mal = false) => publicar({ texto, mal, n: Date.now() });

export function Avisos() {
  const [aviso, setAviso] = useState<Aviso>();
  publicar = setAviso;
  useEffect(() => {
    if (!aviso) return;
    const t = setTimeout(() => setAviso(undefined), 4500);
    return () => clearTimeout(t);
  }, [aviso]);
  const Icono = aviso?.mal ? CircleAlert : CircleCheck;
  return (
    <div role="status" className="pointer-events-none fixed inset-x-4 bottom-[calc(6rem+env(safe-area-inset-bottom))] z-50 flex justify-center lg:bottom-8">
      {aviso && (
        <p key={aviso.n} className="flotante flex items-center gap-2.5 rounded-full px-5 py-3 text-sm font-semibold">
          <Icono size={18} className={unir('shrink-0', aviso.mal ? 'text-perdida' : 'text-cubierta')} aria-hidden />
          {aviso.texto}
        </p>
      )}
    </div>
  );
}
