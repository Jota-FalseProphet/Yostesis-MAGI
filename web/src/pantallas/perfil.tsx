import { useMutation, useQueryClient } from '@tanstack/react-query';
import type { FormEvent } from 'react';
import { api, type Usuario } from '../api';
import { avisar, Boton, Campo, Tarjeta, Titulo } from '../ui';

export function PantallaPerfil({ usuario }: { usuario: Usuario }) {
  const cliente = useQueryClient();
  const salir = useMutation({
    mutationFn: () => api('/auth/logout', 'POST'),
    onSuccess: () => {
      cliente.clear();
      cliente.setQueryData(['yo'], null);
      history.replaceState(null, '', '/');
      dispatchEvent(new PopStateEvent('popstate'));
    },
  });
  const cambiar = useMutation({
    meta: { callada: true },
    mutationFn: (datos: object) => api('/auth/password', 'PUT', datos),
    onSuccess: () => avisar('Contraseña cambiada'),
  });
  const enviar = (e: FormEvent<HTMLFormElement>) => {
    e.preventDefault();
    const formulario = e.currentTarget;
    cambiar.mutate(Object.fromEntries(new FormData(formulario)), { onSuccess: () => formulario.reset() });
  };
  return (
    <>
      <Titulo
        detalle={`${usuario.dni} · ${usuario.admin ? 'Administración' : 'Profesorado'}`}
        accion={<Boton tipo="suave" cargando={salir.isPending} onClick={() => salir.mutate()}>Cerrar sesión</Boton>}
      >
        {usuario.nombre}
      </Titulo>
      <Tarjeta className="max-w-md p-5 sm:p-7">
        <h2 className="mb-4 text-lg font-bold tracking-tight">Cambiar contraseña</h2>
        <form onSubmit={enviar} className="grid gap-4">
          <input type="hidden" autoComplete="username" value={usuario.dni} readOnly />
          <Campo etiqueta="Contraseña actual" name="actual" type="password" required autoComplete="current-password" />
          <Campo etiqueta="Contraseña nueva (8 caracteres o más)" name="nueva" type="password" required minLength={8} autoComplete="new-password" />
          <p role="alert" className="text-sm font-semibold text-perdida empty:hidden">{cambiar.error?.message}</p>
          <Boton className="justify-self-start" cargando={cambiar.isPending}>Cambiar contraseña</Boton>
        </form>
      </Tarjeta>
    </>
  );
}
