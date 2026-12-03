# API de M.A.G.I

Todo cuelga de `/api` y habla JSON. Fechas `2026-12-07`, horas `08:55:00` (hora de Madrid).
Los errores son siempre `{"error": "mensaje para enseñar tal cual"}`. Los campos vacíos no se envían.

**Sesión.** `POST /auth/login` devuelve un `token` de 12 horas y además lo deja en una cookie HttpOnly.
La app lo manda en `Authorization: Bearer …`; la web usa la cookie y añade `X-Magi: 1` a todo lo que no sea GET.
Un 401 significa volver al login. Cambiar la contraseña invalida los tokens anteriores.

| Método y ruta | Quién | Entra | Sale |
|---|---|---|---|
| POST `/auth/login` | cualquiera | `{dni, password}` | `{token, usuario: {dni, nombre, admin}}` |
| POST `/auth/logout` | cualquiera | | 204 |
| GET `/auth/yo` | sesión | | `{dni, nombre, admin}` |
| PUT `/auth/password` | sesión | `{actual, nueva}` | como el login, con token nuevo |
| GET `/inicio` | sesión | | `{fecha, fichaje: Hoy, semana: [{fecha, segundos}] (L–V), guardias: {libres, cubiertas, perdidas, mias}, proximas: [Guardia]}` |
| GET `/fichajes/hoy` | sesión | | `Hoy` = `{dentro, segundos, tramos: [{entrada, salida?}]}` |
| POST `/fichajes/entrada` · `/fichajes/salida` | sesión | | `Hoy` · 409 si ya estaba así |
| GET `/guardias?fecha=` | sesión | por defecto, hoy | `[Guardia]` = `{idSesion, desde, hasta, grupo?, aula?, ausente, cubre?, mia, estado}` |
| POST `/guardias/{idSesion}` | profesorado | | 201 · 409 si ya la cubre alguien |
| GET `/guardias/historico` | sesión | | `[{fecha, desde, hasta, grupo?, aula?, ausente, cubre}]` (admin: las de todos) |
| GET `/docentes` · `/grupos` | admin | | `[{id, dni, nombre}]` · `[{id, nombre}]` |
| POST `/docentes` | admin | `{dni, nombre, apellidos, password}` | 201 |
| PUT `/docentes/{dni}/password` | admin | `{password}` | 204 |
| GET `/ausencias/sesiones?idDocente=&fecha=` | admin | | `[{id, desde, hasta, grupo?}]` |
| POST `/ausencias` | admin | `{idDocente, fecha, motivo, diaCompleto, sesiones?: [id]}` | 201 |
| GET `/informes/faltas` (`.pdf`, `.xlsx`) | admin | `?desde=&hasta=&idDocente=&idGrupo=` | `[{fecha, desde, hasta, docente, grupo?, cubre?}]` |
| POST `/demo` | admin, con `MAGI_DEMO=true` | | datos al azar |

- `estado`: `LIBRE` (falta alguien), `CUBIERTA` o `PERDIDA` (terminó sin nadie).
- `motivo`: `BAJA_MEDICA`, `PERMISO`, `OTROS`.
- `segundos` de `Hoy` ya cuenta el tramo abierto: si `dentro`, sigue sumando en pantalla desde ahí.
