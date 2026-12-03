# M.A.G.I

**M**onitora **A**vanzada de **G**uardias e **I**nasistencias.

Fichajes, guardias y ausencias del profesorado de un centro. Web y app Android sobre la misma API.

![Inicio con la jornada en marcha](docs/img/inicio.webp)

- **Fichaje.** El ojo se abre al empezar la jornada y el iris se va llenando hasta las siete horas.
- **Guardias.** Si alguien falta, sus clases aparecen al momento y quien esté libre las cubre con un toque.
- **Administración.** Apuntar ausencias, dar de alta docentes y sacar informes en PDF o Excel.

<p>
  <img src="docs/img/app-inicio.webp" alt="Inicio en la app Android" width="240">
  <img src="docs/img/app-guardias.webp" alt="Guardias del día en la app, modo oscuro" width="240">
</p>

![Qué es M.A.G.I, en modo oscuro](docs/img/ayuda.webp)

## Qué hay aquí

| Carpeta | Qué es |
| --- | --- |
| `backend/` | API en Java 17 con Spring Boot y PostgreSQL |
| `web/` | Web en React, TypeScript y Tailwind |
| `android/` | App en Kotlin con Jetpack Compose |
| `docs/` | [La API](docs/api.md) y [las normas de diseño](docs/diseno.md) |

## Probarlo en local

Hacen falta Java 17 y Node 24. La API de desarrollo trae su propia base de datos con un centro inventado, así que
no hay que instalar PostgreSQL.

```sh
cd backend && ./mvnw spring-boot:test-run
```

```sh
cd web && npm install && npm run dev
```

Abre http://localhost:5173 y entra como `admin` (administración) o `00000001A` (docente), con la contraseña
`magi-demo`. Esas cuentas solo existen en desarrollo.

La app se abre con Android Studio desde `android/`.

## Desplegar

Necesita Docker y un PostgreSQL en el propio servidor. La API y la web solo escuchan en `127.0.0.1`: el nginx del
servidor pone el TLS y reenvía a `127.0.0.1:8888`.

```sh
cp .env.example .env   # y rellénalo
docker compose up -d --build
```

Las migraciones se aplican solas al arrancar. Haz antes una copia de la base de datos.

### La app

La web ofrece la app para descargar si está en `web/public/magi.apk` al construir la imagen. Para generarla hace falta
una firma en `android/keystore.properties` (`storeFile`, `storePassword`, `keyAlias` y `keyPassword`), que no se sube.

```sh
cd android && ./gradlew assembleRelease
cp app/build/outputs/apk/release/app-release.apk ../web/public/magi.apk
```
