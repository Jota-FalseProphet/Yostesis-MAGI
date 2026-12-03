export type Usuario = { dni: string; nombre: string; admin: boolean };
export type Tramo = { entrada: string; salida?: string };
export type Hoy = { dentro: boolean; segundos: number; tramos: Tramo[] };
export type Guardia = {
  idSesion: number; desde: string; hasta: string; grupo?: string; aula?: string;
  ausente: string; cubre?: string; mia: boolean; estado: 'LIBRE' | 'CUBIERTA' | 'PERDIDA';
};
export type Inicio = {
  fecha: string; fichaje: Hoy; semana: { fecha: string; segundos: number }[];
  guardias: { libres: number; cubiertas: number; perdidas: number; mias: number }; proximas: Guardia[];
};
export type Hecha = { fecha: string; desde: string; hasta: string; grupo?: string; aula?: string; ausente: string; cubre: string };
export type Docente = { id: number; dni: string; nombre: string };
export type Grupo = { id: number; nombre: string };
export type Sesion = { id: number; desde: string; hasta: string; grupo?: string };
export type Falta = { fecha: string; desde: string; hasta: string; docente: string; grupo?: string; cubre?: string };

export class ErrorApi extends Error {
  constructor(public estado: number, mensaje: string) {
    super(mensaje);
  }
}

/** La sesión va en una cookie HttpOnly; X-Magi demuestra que la petición sale de esta página. */
export async function api<T = void>(ruta: string, metodo = 'GET', cuerpo?: unknown): Promise<T> {
  let respuesta: Response;
  try {
    respuesta = await fetch('/api' + ruta, {
      method: metodo,
      headers: { 'X-Magi': '1', ...(cuerpo ? { 'Content-Type': 'application/json' } : {}) },
      body: cuerpo ? JSON.stringify(cuerpo) : undefined,
    });
  } catch {
    throw new ErrorApi(0, 'No hay conexión. Inténtalo de nuevo');
  }
  const esJson = respuesta.headers.get('content-type')?.includes('json');
  const datos = esJson ? await respuesta.json() : undefined;
  if (!respuesta.ok) throw new ErrorApi(respuesta.status, datos?.error ?? 'No se ha podido completar. Inténtalo de nuevo');
  return datos as T;
}

export const hora = (h: string) => h.slice(0, 5);

export const duracion = (segundos: number) => {
  const minutos = Math.floor(segundos / 60);
  return `${Math.floor(minutos / 60)}:${String(minutos % 60).padStart(2, '0')}`;
};

/** Las fechas de la API son días sueltos: se leen al mediodía para que ningún huso las cambie de día. */
export const dia = (fecha: string, formato: Intl.DateTimeFormatOptions = { weekday: 'long', day: 'numeric', month: 'long' }) =>
  new Date(fecha + 'T12:00').toLocaleDateString('es-ES', formato);

export const iso = (d: Date) => `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, '0')}-${String(d.getDate()).padStart(2, '0')}`;
