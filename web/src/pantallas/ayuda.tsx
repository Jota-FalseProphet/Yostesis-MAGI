import { Download } from 'lucide-react';
import type { Usuario } from '../api';
import { ir } from '../app';
import { Boton, Logo, Tarjeta, Titulo } from '../ui';

const SIGLAS = [['M', 'onitora'], ['A', 'vanzada de'], ['G', 'uardias e'], ['I', 'nasistencias']];

type Paso = [titulo: string, texto: string, ruta: string];

const DOCENTE: Paso[] = [
  ['Empieza la jornada', 'Al llegar, pulsa «Empezar jornada». El ojo se abre y va contando tus horas.', '/'],
  ['Cubre una guardia', 'Si alguien falta, su clase aparece en Guardias. Pulsa «Cubrir» y queda a tu nombre.', '/guardias'],
  ['Termina la jornada', 'Al irte, pulsa «Terminar jornada». Si vuelves más tarde, puedes entrar otra vez.', '/'],
  ['Repasa tus guardias', 'En Historial están todas las que has cubierto.', '/historial'],
];

const ADMINISTRACION: Paso[] = [
  ['Apunta una ausencia', 'Elige a la persona y el día. Sus clases salen solas en Guardias.', '/ausencia'],
  ['Saca un informe', 'Filtra por fechas, docente o grupo y descárgalo en PDF o Excel.', '/informes'],
  ['Lleva las cuentas', 'Da de alta a docentes y cámbiales la contraseña si la olvidan.', '/docentes'],
];

function Pasos({ titulo, pasos, enlaces }: { titulo: string; pasos: Paso[]; enlaces: boolean }) {
  return (
    <section className="mt-8">
      <h2 className="mb-3 px-1 text-lg font-bold tracking-tight">{titulo}</h2>
      <Tarjeta>
        <ol className="divide-y divide-linea">
          {pasos.map(([nombre, texto, ruta]) => (
            <li key={nombre} className="px-5 py-4">
              {enlaces
                ? <button onClick={() => ir(ruta)} className="font-bold underline decoration-magi decoration-2 underline-offset-4">{nombre}</button>
                : <p className="font-bold">{nombre}</p>}
              <p className="mt-1 text-suave">{texto}</p>
            </li>
          ))}
        </ol>
      </Tarjeta>
    </section>
  );
}

/** Se ve también sin haber entrado: entonces no hay usuario. */
export function PantallaAyuda({ usuario }: { usuario?: Usuario }) {
  return (
    <div className="mx-auto max-w-3xl">
      <Titulo
        detalle="Para saber quién está, quién falta y quién cubre cada clase"
        accion={!usuario && <Boton onClick={() => ir('/')}>Entrar</Boton>}
      >
        Qué es M.A.G.I
      </Titulo>
      <Tarjeta className="flex flex-wrap items-center justify-center gap-x-14 gap-y-8 px-6 py-9">
        <Logo className="h-56" />
        <ul className="grid gap-3 text-2xl font-bold tracking-tight">
          {SIGLAS.map(([letra, resto]) => (
            <li key={letra} className="flex items-center">
              <span className="mr-1.5 grid size-11 place-items-center rounded-xl bg-magi font-black text-sobremagi">{letra}</span>{resto}
            </li>
          ))}
        </ul>
      </Tarjeta>
      <Tarjeta className="mt-5 flex flex-wrap items-center justify-between gap-4 p-5">
        <div>
          <h2 className="text-lg font-bold tracking-tight">Llévala en el móvil</h2>
          <p className="text-suave">Descárgala, ábrela y acepta la instalación. Si tienes la versión antigua, quítala antes.</p>
        </div>
        <a href="/magi.apk" download className="inline-flex min-h-11 items-center gap-2 rounded-full bg-magi px-5 text-[15px] font-semibold text-sobremagi transition hover:brightness-95">
          <Download size={18} aria-hidden /> App para Android
        </a>
      </Tarjeta>
      <Pasos titulo="Tu día a día" pasos={DOCENTE} enlaces={!!usuario} />
      {usuario?.admin !== false && <Pasos titulo="Administración" pasos={ADMINISTRACION} enlaces={!!usuario} />}
    </div>
  );
}
