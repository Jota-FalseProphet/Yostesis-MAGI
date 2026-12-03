import { useMutation, useQueryClient } from '@tanstack/react-query';
import { useState, type FormEvent } from 'react';
import { api, type Usuario } from '../api';
import { ir } from '../app';
import { Boton, Campo, Logo } from '../ui';

export function Entrar() {
  const cliente = useQueryClient();
  const [dni, setDni] = useState('');
  const [password, setPassword] = useState('');
  const entrar = useMutation({
    meta: { callada: true },
    mutationFn: () => api<{ usuario: Usuario }>('/auth/login', 'POST', { dni, password }),
    onSuccess: r => cliente.setQueryData(['yo'], r.usuario),
  });
  const enviar = (e: FormEvent) => {
    e.preventDefault();
    entrar.mutate();
  };
  return (
    <main className="grid min-h-dvh place-items-center p-4">
      <div className="cristal w-full max-w-[400px] rounded-[28px] p-7 sm:p-9">
        <Logo className="mx-auto mb-6 h-40" />
        <h1><img src="/rotulo.png" alt="M.A.G.I" className="mx-auto h-9" /></h1>
        <p className="mt-3 mb-7 text-center text-sm text-suave">Fichajes, guardias y ausencias del centro</p>
        <form onSubmit={enviar} className="grid gap-4">
          <Campo
            etiqueta="DNI o usuario" value={dni} onChange={e => setDni(e.target.value)} required autoFocus
            autoComplete="username" autoCapitalize="characters" spellCheck={false}
          />
          <Campo
            etiqueta="Contraseña" type="password" value={password} onChange={e => setPassword(e.target.value)} required
            autoComplete="current-password"
          />
          <p role="alert" className="text-sm font-semibold text-perdida empty:hidden">{entrar.error?.message}</p>
          <Boton className="mt-1 min-h-12" cargando={entrar.isPending}>Entrar</Boton>
        </form>
        <p className="mt-6 text-center text-[13px] text-suave">¿Sin cuenta o sin contraseña? Pídela en administración.</p>
        <div className="mt-3 flex flex-wrap justify-center gap-x-5 text-sm font-semibold *:min-h-11 *:py-3 *:underline *:decoration-magi *:decoration-2 *:underline-offset-4">
          <button onClick={() => ir('/ayuda')}>Qué es M.A.G.I</button>
          <a href="/magi.apk" download>App para Android</a>
        </div>
      </div>
    </main>
  );
}
