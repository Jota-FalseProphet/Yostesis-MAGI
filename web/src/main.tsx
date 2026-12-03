import { StrictMode } from 'react';
import { createRoot } from 'react-dom/client';
import { MutationCache, QueryCache, QueryClient, QueryClientProvider } from '@tanstack/react-query';
import { App } from './app';
import { ErrorApi } from './api';
import { avisar, Avisos } from './ui';
import './estilos.css';

const caducada = (e: Error) => {
  if (e instanceof ErrorApi && e.estado === 401 && cliente.getQueryData(['yo'])) {
    cliente.clear();
    cliente.setQueryData(['yo'], null);
    avisar('Tu sesión ha caducado. Vuelve a entrar', true);
    return true;
  }
  return false;
};

const cliente: QueryClient = new QueryClient({
  queryCache: new QueryCache({ onError: caducada }),
  mutationCache: new MutationCache({
    onError: (e, _v, _c, mutacion) => {
      if (!caducada(e) && !mutacion.meta?.callada) avisar(e.message, true);
    },
  }),
  defaultOptions: { queries: { staleTime: 15_000, retry: (n, e) => n < 1 && !(e instanceof ErrorApi && e.estado >= 400 && e.estado < 500) } },
});

createRoot(document.getElementById('root')!).render(
  <StrictMode>
    <QueryClientProvider client={cliente}>
      <App />
      <Avisos />
    </QueryClientProvider>
  </StrictMode>,
);
