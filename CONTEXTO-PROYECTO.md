# Contexto del proyecto Deportes ULSA

> **Leer este archivo primero** al retomar el proyecto. Resume qué tiene la app, cómo está
> organizada, contra qué backend trabaja, cómo se trabaja en el equipo y qué falta.
> Última actualización: 09/dic/2026, con `main` en `f60baff` (PR #20).
>
> `QR-CONTEXTO.md` explica a detalle el módulo de QR, pero es de octubre: su parte de
> "en qué lo dejamos" y la rama que menciona ya no aplican. Lo vigente está aquí.

---

## 1. Resumen

- **App:** Android nativa, Kotlin + Jetpack Compose (Material 3), arquitectura MVVM.
- **Repo:** `github.com/JorgeDiego616/Deportes_ULSA`, rama principal `main`.
- **Equipo:** Jorge Diego Chaparro Núñez y Rodrigo Legarreta Soto (ver `README.md`).
- **Backend:** UlsaHub, otro repo del equipo (microservicios + gateway), desplegado en una
  VM de Azure. La app le habla por REST a través del gateway:
  `https://52-237-175-192.sslip.io/` (en `app/src/main/java/com/ulsa/deportes/ApiConfig.kt`).
- **Partidos y marcadores** NO vienen de UlsaHub: salen de
  `https://androidbasics-auth-api.onrender.com/` (UlsaHub no tiene partidos).
- **Idioma:** la app se ve en inglés; los textos están en `res/values/strings.xml`
  (nunca escritos directo en el código). Los comentarios del código van en español y en
  primera persona ("Lo hice así porque...").

---

## 2. Reglas de trabajo del equipo

1. **Los commits y Pull Requests los hace Jorge.** Quien ayude solo deja los cambios listos
   y sugiere un mensaje de commit (en español, estilo "Se agrego ...").
2. **Nada de firmas ni menciones de herramientas** en código, commits o PRs: ni líneas de
   coautor ni "generado con".
3. **Tareas pequeñas.** Cada parte se compila, se prueba y Jorge la prueba en el emulador
   antes de seguir con la siguiente. Una rama por funcionalidad (`feature/...`) y PR a `main`.
4. **Preguntar antes de decidir.** Si una función nueva tiene varias formas de hacerse, se
   pregunta con una recomendación; no se supone nada.
5. **Respetar el nivel y la arquitectura** que ya hay (MVVM, ViewModel + Factory, StateFlow).
   Nada de librerías nuevas sin preguntar.
6. **No se toca el backend UlsaHub** sin permiso. Si algo hace falta en el back, se anota
   en "Pendientes" (sección 8).
7. **Azure:** por ahora **solo lectura** (ver sección 7). Nunca compartir la llave `.pem`
   ni contraseñas en archivos del repo o en chats.
8. Al terminar cada parte, revisar que el back no haya cambiado (un compañero lo modifica):
   `git fetch` en el repo UlsaHub y comparar `origin/main`.

### Comandos para revisar
```bash
./gradlew :app:assembleDebug --console=plain     # compilar
./gradlew :app:testDebugUnitTest --console=plain # pruebas (78 al 09/dic, todas pasan)
```
- Las comillas simples en `strings.xml` van escapadas: `can\'t`.
- Git convierte los saltos de línea (autocrlf); los avisos "LF will be replaced by CRLF" son normales.

---

## 3. Historia (PRs ya fusionados en `main`)

| PR | Rama | Qué se hizo |
|---|---|---|
| #16 | `feature/conexion-azure` | La app apunta al gateway en Azure en vez de la PC local. |
| #17 | `feature/equipos` | Equipos desde el back; administración de equipos (`teams_admin`). |
| #18 | `feature/inscripciones` | Inscripción de alumnos a equipos (`TeamEnrollmentView`); imágenes locales de demo y `AppImage`. |
| #19 | `feature/permisos` | Pantalla **Users**: el ADMIN cambia roles y permisos de coordinadores. |
| #20 | `feature/horarios` | **Schedule**, **Students** y **Academic plans** (planes, materias, clases, periodos, catálogo y límite). Profile reorganizado por grupos. |

PRs anteriores (#10–#15): login/registro, onboarding, detalles, QR de eventos (ver `QR-CONTEXTO.md`).

---

## 4. Roles y qué ve cada uno

El rol viene en el JWT (campo `rol`); `SessionPreferences.role()` / `userId()` lo leen.
Los permisos de coordinador salen de `GET /my-permissions` (`rememberMyPermissions()`);
el ADMIN siempre tiene `sports = true` y `academics = true`.

| Rol | Puede |
|---|---|
| ESTUDIANTE | Ver eventos, inscribirse a equipos, ver **solo el horario de su carrera**. |
| COORDINADOR | Crear eventos y escanear QR. Con permiso **Sports**: administrar equipos. Con permiso **Academics**: Students y Academic plans. |
| ADMIN | Todo lo anterior + **Users** (roles y permisos). |

Profile agrupa las opciones en tarjetas: **Events** (crear evento, escanear), **Academics**
(Schedule para todos; Students y Academic plans con permiso), **Administration** (Users).
Cada grupo solo aparece si el rol tiene algo ahí. Log out va aparte, en rojo.

---

## 5. Estructura del código

`app/src/main/java/com/ulsa/deportes/`

| Carpeta | Qué tiene |
|---|---|
| `ApiConfig.kt` | URLs del gateway (Azure) y de la API de partidos. |
| `ui/navigation/AppNavigation.kt` | Todas las rutas. Constantes `*_ROUTE` (`schedule`, `students`, `plans`, `users`, `scan_qr`, `teams_admin`, ...). |
| `ui/teamsSection/teamsAdmin/network/TeamsApi.kt` | `TeamsApiClient`: Retrofit con el token Bearer. Crea las APIs (`create`, `createEnrollment`, `createUsers`, `createAcademic`). |
| `ui/teamsSection/enrollment/` | Inscripciones a equipos. Aquí vive el modelo `Career`. |
| `ui/users/` | Pantalla Users (model, network, viewmodel, view). `ADMIN_ROLE`. |
| `ui/academics/` | Horarios: `model/AcademicModels.kt`, `network/AcademicApi.kt`, `viewmodel/AcademicsViewModel.kt`, `view/ScheduleView.kt`, `StudentsView.kt`, `PlansView.kt`. |
| `ui/profileSection/profileHome/view/` | `profileHomeView.kt` y `ProfileActions.kt` (`ProfileSection`, `ProfileAction`). |
| `ui/qrSection/` | Crear eventos, pases QR y escáner. |
| `ui/components/` | Reutilizables: `AppImage` (imagen con placeholder), `OptionField` (lista desplegable), `DateField` (calendario), `TimeField` (reloj 24 h). |
| `ui/details/` | Pantalla vieja de detalle de equipo; **ya no se usa pero se deja a propósito**. |

### Patrón de los ViewModels
- Estado en un `data class ...UiState` expuesto como `StateFlow`; se crea con un `Factory(api)`.
- Una función `execute(onSuccess) { ... }` hace las llamadas:
  - ignora toques dobles mientras `isLoading`;
  - 401 → `sessionExpired = true` → la pantalla manda al login;
  - 5xx → mensaje propio (`R.string.teams_admin_server_error`);
  - otro error → el mensaje del servidor (`{ "error": { "code", "message" } }`) en `error`;
  - sin internet → `R.string.error_no_connection`.
- `onSuccess` solo se llama si salió bien (así los formularios solo se cierran al guardar).

### Academic plans (`PlansView.kt`)
Una sola pantalla con partes (`sealed interface PlanScreen`): lista de planes, formulario de
plan, formulario de materia del plan, periodos, formulario de periodo, catálogo de materias,
nueva materia. La flecha y el botón atrás regresan a la parte anterior.
- **Planes:** crear, editar (el periodo NO se cambia al editar), borrar (borra sus materias).
- **Materias del plan:** materia del catálogo (fija al editar), profesor, carreras (solo las del
  plan; al agregar van todas marcadas), clases con día, horas (reloj) y salón opcional.
- **Periods:** CRUD con fechas por calendario. No se borra si tiene planes (409).
- **Subjects:** el back solo permite ver y crear (no editar ni borrar).
- **Limit:** materias por carrera por periodo, de 1 a 20 (empieza en 6).
- Cruces de profesor/salón/carrera, repetidas y límite los revisa el back; la app muestra su mensaje.

### Pruebas (`app/src/test/...`)
Pruebas de ViewModel con servidores falsos. Para lo académico existe `FakeAcademicApi`
(clase `open` con todas las rutas); cada prueba la extiende y cambia solo lo que usa.
**Si se agrega una ruta a `AcademicApi`, hay que agregarla también ahí.**

---

## 6. Backend UlsaHub (lo que usa la app)

- Repo local de Jorge: `.../ULSA/7mo/Base de datos avanzada/1er parcial/UlsaHub`.
- Documentación para Android: `GUIA_ANDROID_*.md` en la raíz de ese repo
  (`GUIA_ANDROID_ACADEMICO.md` tiene rutas, JSON, reglas y errores de horarios).
- Rutas REST del gateway: `Proyecto/gateway/src/rest-*.js` (traducen REST ↔ GraphQL).
- Servicios: seguridad, academico, deportes, mapa, auditoria + gateway (pm2).
  Bases: MongoDB, Neo4j, Redis, RabbitMQ, ScyllaDB (Docker).
- Último commit de UlsaHub en GitHub al 09/dic: `221687e`.

Rutas académicas usadas: `/schedule`, `/careers`, `/students`, `/students/{id}/career`,
`/periods`, `/subjects`, `/subject-limit`, `/professors`, `/plans`, `/plans/{id}/subjects`,
`/plan-subjects/{id}`.

---

## 7. VM de Azure — estado al 09/dic/2026

- IP fija `52.237.175.192`; el gateway sale por Caddy en `https://52-237-175-192.sslip.io/`.
- Acceso por SSH como `azureuser`. Jorge tiene su llave `.pem` (fuera del repo) y Rodrigo
  tiene la suya propia. **Ninguna llave ni contraseña se guarda en el repo.**
- El back está en `~/ulsahub`. Actualizar sería `git pull` + `bash Despliegue/levantar.sh`
  (guía en `UlsaHub/Despliegue/README.md`), **pero NO hacerlo ahora**:
  - Rodrigo tiene en la VM cambios del back **sin commit** (≈20 archivos con cambios reales
    en academico, deportes y seguridad + 17 archivos nuevos: competencias, noticias, tienda,
    actividad de equipos). Un `git pull` podría pisarlos.
  - Acuerdo: esperar a que él los suba a GitHub y actualice la VM. Después, revisar (solo
    lectura) que VM y GitHub coincidan y que la app siga funcionando (login, eventos,
    equipos, inscripciones, permisos y horarios; él tocó eventos y permisos).
- Caddy (`/etc/caddy/Caddyfile`) también sirve la web Campus Hub. Si un día falla el login
  de la app, revisar primero ese archivo (hay respaldos `Caddyfile.before-*`).
- **MongoDB** solo escucha dentro de la VM (`127.0.0.1:27018`) y el firewall solo deja SSH.
  Para entrar desde una PC: túnel SSH
  `ssh -i <llave> -N -L 27018:127.0.0.1:27018 azureuser@52.237.175.192`
  y en Compass `mongodb://admin:<contraseña>@localhost:27018/?authSource=admin`.
  La contraseña está en `~/ulsahub/Proyecto/services/academico-service/.env`
  (`MONGODB_URI`). No abrir el puerto de Mongo a internet.

---

## 8. Pendientes

### Del backend (no se toca sin permiso de Jorge)
- **Editar y borrar eventos.** Ya decidido: editar todo (fecha, horas, capacidad,
  organizador); no dejar bajar la capacidad por debajo de los registrados; los pases siguen
  sirviendo si cambia la fecha; borrar = marcar como cancelado; pueden el creador y el ADMIN.
- **Partidos:** UlsaHub no tiene partidos/marcadores/torneos. Si se agregan, que sirvan a la
  app y a la web Campus Hub.
- **Quitar a un alumno de un equipo:** hoy solo existe que el alumno se dé de baja
  (`DELETE /teams/{id}/enrollments/me`). Decidido: que también puedan ADMIN y COORDINADOR con
  permiso de deportes. Falta decidir si se avisa al alumno. En Android faltaría el botón en la
  lista de inscritos de `TeamEnrollmentView`.
- **`GET /schedule`** acepta `career_id` de cualquier rol. En la app el estudiante ya no puede
  elegir carrera, pero el back debería ignorarlo o rechazarlo para ESTUDIANTE.

### De Android
- Probar el escáner de QR en un **celular físico** (solo se ha probado en emulador).
- Cuando Rodrigo suba sus cambios del back, revisar si cambiaron rutas o JSON que use la app.

---

## 9. Cómo retomar

1. `git checkout main && git pull`; crear rama `feature/<nombre>`.
2. Leer este archivo y, si es de horarios, `GUIA_ANDROID_ACADEMICO.md` del repo UlsaHub.
3. Revisar el estado del back en GitHub (y, si hace falta, la VM solo en lectura).
4. Preguntar a Jorge qué sigue; proponer dividirlo en partes pequeñas.
5. Por cada parte: compilar, correr pruebas, dar a Jorge los pasos para probarla y un mensaje
   de commit sugerido.
