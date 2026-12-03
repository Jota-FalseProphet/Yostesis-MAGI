import { useEffect, useState } from 'react';
import { duracion, type Hoy } from './api';

const JORNADA = 7 * 3600;
const RADIO = 74;
const VUELTA = 2 * Math.PI * RADIO;

/** El reloj de la jornada: el ojo se abre al empezar y el iris se va llenando hasta las 7 horas. */
export function OjoReloj({ hoy }: { hoy: Hoy }) {
  const segundos = useSegundos(hoy);
  const lleno = Math.min(segundos / JORNADA, 1) * VUELTA;
  const abierto = hoy.dentro;
  return (
    <svg
      viewBox="0 0 400 300" className="mx-auto block w-full max-w-[400px]" role="img"
      aria-label={`Jornada ${abierto ? 'en marcha' : 'parada'}: ${duracion(segundos)} horas hoy`}
    >
      <g fill="none" stroke="var(--trazo)" strokeWidth="9" strokeLinecap="round" strokeLinejoin="round">
        <path d="M200 6V38M200 262V294" />
        <path className="parpado" d={abierto ? 'M20 150C105 30 295 30 380 150' : 'M20 150C105 244 295 244 380 150'} />
        <path className="parpado" d={abierto ? 'M20 150C105 270 295 270 380 150' : 'M20 150C105 244 295 244 380 150'} />
        <path className="parpado" d={abierto ? 'M96 226L80 252' : 'M106 222L90 249'} />
        <path className="parpado" d={abierto ? 'M304 226L320 252' : 'M294 222L310 249'} />
      </g>
      <g className="iris" fill="none" strokeWidth="14" style={{ opacity: abierto ? 1 : 0 }}>
        <circle cx="200" cy="150" r={RADIO} stroke="var(--linea)" />
        <circle
          className="iris" cx="200" cy="150" r={RADIO} stroke="#ffc913" strokeLinecap="round"
          strokeDasharray={`${Math.max(lleno, 0.1)} ${VUELTA}`} transform="rotate(-90 200 150)"
        />
      </g>
      <text x="200" y="160" textAnchor="middle" fill="var(--tinta)" fontSize="42" fontWeight="700" className="tabular-nums">
        {duracion(segundos)}
      </text>
      <text x="200" y="183" textAnchor="middle" fill="var(--suave)" fontSize="14" fontWeight="600">de 7 horas</text>
    </svg>
  );
}

/** Cuenta en pantalla desde lo último que dijo el servidor, sin depender del reloj del dispositivo. */
function useSegundos(hoy: Hoy) {
  const [extra, setExtra] = useState(0);
  useEffect(() => {
    setExtra(0);
    if (!hoy.dentro) return;
    const inicio = performance.now();
    const t = setInterval(() => setExtra(Math.floor((performance.now() - inicio) / 1000)), 1000);
    return () => clearInterval(t);
  }, [hoy]);
  return hoy.segundos + extra;
}
