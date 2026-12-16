# Pruebas de PrestaAula v3 (app + 3 microservicios)

La v3 vuelve a tener microservicios propios y usa Room como copia local. Por eso las pruebas se reparten así:
- **Reglas de negocio** (choques, horario docente, feriados, estados): en los microservicios, porque ahí se deciden.
- **Room como caché** (con y sin conexión, sesión, última pantalla): en la app.

## 1. Dónde están

| Carpeta | Tipo | Se ejecuta en | Casos |
|---|---|---|---|
| `app/src/test/` | Unitarias locales | PC (JVM), sin emulador ni servidores | ≈150 |
| `app/src/androidTest/` | Instrumentadas | Celular o emulador (no necesita servidores) | 28 |
| `microservicios/ms-usuarios/src/test/` | JUnit 5 + Mockito + MockMvc | PC, sin MySQL | 15 |
| `microservicios/ms-equipos/src/test/` | JUnit 5 + Mockito + MockMvc | PC, sin MySQL ni internet | 27 (incluye 6 casos parametrizados) |
| `microservicios/ms-prestamos/src/test/` | JUnit 5 + Mockito + MockMvc | PC, sin MySQL ni internet | 28 |

Los totales cuentan métodos `@Test` y casos de Kotest/parametrizados. La cifra exacta la entrega el reporte al ejecutarlas.

## 2. Herramientas

| Herramienta | Uso |
|---|---|
| **JUnit 5** | Estructura de las pruebas locales y de Spring |
| **JUnit 4 + Vintage** | `ReglasReservaTest`/`ExampleUnitTest` originales y las instrumentadas (lo exige el runner de Android) |
| **Kotest** | Reglas puras: bloques horarios y deducción del tipo de equipo |
| **MockK** | Simular Retrofit (`EquiposApi`, `PrestamosApi`, `UsuariosApi`) y los DAO de Room en las pruebas de repositorios |
| **kotlinx-coroutines-test** | Controlar las corrutinas de los ViewModels (`runTest`, `advanceUntilIdle`, `runCurrent`) |
| **Mockito** (Spring) | Simular repositorios JPA y clientes HTTP entre servicios |
| **MockMvc + @WebMvcTest** | Probar endpoints (códigos HTTP y JSON) sin levantar el servidor |
| **Compose UI Test** | Pantallas: login, formulario de equipo, selector de bloques, menú y franja "Sin conexión" |
| **Microservicios falsos** (`androidTest/FakesRemotos.kt`) | Implementaciones en memoria de las 3 APIs, con un interruptor `sinConexion` |

## 3. App: pruebas locales (`app/src/test/`)

| Archivo | Casos | Qué verifica |
|---|---|---|
| `ExampleUnitTest` | 1 | Que la configuración de pruebas funciona |
| `ReglasReservaTest` | 4 | Reglas originales de choque de horario |
| `ReglasAdicionalesReservaTest` | 9 | Bordes de horario, superposiciones e intervalo inválido rechazado antes de llamar al servidor |
| `model/BloquesHorariosTest` (Kotest) | 7 | Bloques escolares: cantidad, orden y consecutivos |
| `model/TiposEquipoTest` (Kotest) | 6 | Deducción del tipo desde el nombre (para íconos y respaldo del catálogo) |
| `model/CursosYCodigosTest` **(v3.1)** | 4 | 24 cursos de 1°A a 8°C, nombre del curso, siguiente código libre por tipo |
| `viewmodel/DisponibilidadYPerfilViewModelTest` **(v3.1)** | 5 | Buscador de Disponibilidad (código, sala sin tildes, combinado con tipo) y Mi perfil (solo sus datos, próxima reserva) |
| `repository/EquipoRepositoryTest` **(nuevo)** | 11 | **Caché:** con conexión reemplaza la copia; sin conexión muestra la copia y marca "sin conexión"; 404 borra de la copia. **Escritura:** código normalizado, mensaje 409 del servidor, editar sin conexión no toca la copia, mantención cancela reservas, eliminar (y su rechazo si está prestado), buscador del catálogo |
| `repository/PrestamoRepositoryTest` **(nuevo)** | 9 | Fechas ISO al servidor y a Room, mensaje de regla rota, reservar sin conexión, mis reservas con y sin conexión, 503 también usa la copia, devolución con foto en Base64, validación previa de la incidencia, entrega |
| `repository/UsuarioRepositoryTest` **(nuevo)** | 8 | Login (correo normalizado, sesión guardada), 401 → sin sesión, login sin conexión, sesión guardada con su pantalla, rol desconocido, horario sin conexión, bloques ordenados, bloque inválido no sale |
| `repository/PrestamoRepositoryValidacionesTest` | 3 | Curso vacío, fecha pasada y dos días: **no llega ninguna petición** al microservicio |
| `repository/FeriadoRepositoryTest` | 5 | API de feriados: feriado, día hábil, regionales ignorados, caché por año, sin conexión |
| `FormulariosViewModelTest` | 8 | Login y formulario de equipo nuevo |
| `viewmodel/AuthViewModelTest` | 7 | Carga, credenciales incorrectas, cierre de sesión (borra la sesión de Room), **restauración de la sesión y de la última pantalla**, recordar pantalla solo con sesión, login sin conexión |
| `viewmodel/InventarioViewModelTest` | 13 | Carga y cambios de estado; **editar** (carga datos, actualiza en vez de insertar, equipo inexistente) y **eliminar** (disponible, prestado rechazado, sin conexión); **códigos**: sugerencia del siguiente libre, repetido marcado y no guardado, editar su propio código |
| `viewmodel/PedirEquipoViewModelTest` | 20 | Pedir equipo: disponibilidad, cascada tipo → texto, libres primero, fecha pasada, bloques, feriado, API de feriados caída, validaciones, reserva exitosa y error; **buscador del servidor** (y respaldo local sin conexión) y **curso fuera de la lista** |
| `viewmodel/EquiposPracticaViewModelTest` | 12 | Catálogo con el contrato de la API del profesor: estados (Cargando, Datos, Vacío, Error), filtro, 400, 404, 503 con el mensaje del servidor, sin red, JSON inválido, detalle por id, ubicación null |
| `viewmodel/FeriadosViewModelTest` | 3 | Carga por año, error sin conexión, próximo feriado |
| `viewmodel/PrestamoViewModelsTest` | 10 | Entrega, confirmaciones del docente y devolución |

## 4. App: pruebas instrumentadas (`app/src/androidTest/`)

| Archivo | Casos | Qué verifica |
|---|---|---|
| `ExampleInstrumentedTest` | 1 | Nombre del paquete |
| `CacheRoomInstrumentadoTest` **(nuevo)** | 5 | Consultas reales de Room: choques en `activosEnRango`, reemplazo por docente, equipos eliminados en el servidor, horario y sesión con última pantalla |
| `RepositorioCacheInstrumentadoTest` **(nuevo)** | 12 | Repositorios + Room reales + servidores falsos: inventario sin conexión, vuelta a "en línea", equipo eliminado en otro teléfono, guardar sin conexión no cambia nada, mensaje del servidor, mis reservas sin conexión, reserva devuelta sale de activos, devolución con foto, mantención cancela reservas, sesión y pantalla, clave incorrecta, horario sin conexión |
| `FormulariosComposeTest` | 4 | Login, mi horario y menú del CRA |
| `PantallasComposeTest` | 6 | Errores del login, login contra ms-usuarios falso, selector de bloques, formulario de equipo y **franja "Sin conexión"** |

## 5. Microservicios

| Archivo | Casos | Qué verifica |
|---|---|---|
| `ms-usuarios/.../ClaveSeguraTest` | 4 | Hash PBKDF2: verifica, rechaza otra clave, sal distinta, hash mal formado |
| `ms-usuarios/.../UsuarioServiceTest` | 8 | Login (correo normalizado, clave incorrecta, mismo mensaje si el correo no existe), usuario inexistente, horario: solo docentes, bloque y día inválidos, reemplazo del día |
| `ms-usuarios/.../UsuarioControllerTest` | 3 | 200 sin exponer la clave, 401, 400 por clave vacía |
| `ms-equipos/.../EquipoServiceTest` | 13 | Crear/editar con código único, ubicación vacía → null, no marcar PRESTADO a mano, entregar/recibir (con y sin problemas), eliminar (no si está prestado; si vino de la API del profesor queda como descartado) |
| `ms-equipos/.../CatalogoServiceTest` | 7 | **API del profesor como base:** sincroniza equipos nuevos con el código de su tipo, no duplica ni trae los eliminados por el CRA, API caída no toca el inventario, regla de conversión, búsqueda con su contrato sobre todo el inventario, 404 |
| `ms-equipos/.../CodigosEquipoTest` | 2 | Siguiente código por tipo |
| `ms-equipos/.../TipoEquipoTest` | 6 | Deducción del tipo (parametrizada) |
| `ms-equipos/.../EquipoControllerTest` | 6 | JSON con ubicación, 404, 400, 201, PUT 200, DELETE 409 |
| `ms-prestamos/.../PrestamoServiceTest` | 18 | Reserva válida (copia de docente y equipo), **feriado con su nombre**, horario ya comenzado, invertido, rol no docente, **bloque fuera del horario docente**, hora fuera de bloque, equipo en mantención, **choque**, entrega, cancelada no se entrega, otro docente no cancela, confirmaciones en orden, recibir sin confirmar, daño sin descripción, daño → mantención + cancela pendientes + foto, buen estado, cancelar reservas de un equipo |
| `ms-prestamos/.../ReglasReservaTest` | 4 | Bloques contiguos, cruce, retirado siempre bloquea, horario distinto |
| `ms-prestamos/.../PrestamoControllerTest` | 6 | Fechas ISO y foto oculta en listados, 201, 409 con mensaje, 503 si otro servicio cae, 400 por curso vacío o fuera de 1°A–8°C |

En `PrestamoServiceTest` se usa un **reloj fijo** (`Clock.fixed`, viernes 11/12/2026 10:00), así las pruebas no dependen de la fecha real.

## 6. Cómo ejecutarlas

- **App, locales:** clic derecho en `app/src/test/java` → *Run 'Tests in java'*, o `.\gradlew.bat testDebugUnitTest`.
- **App, instrumentadas:** celular conectado y desbloqueado → clic derecho en `app/src/androidTest/java` → *Run*, o `.\gradlew.bat connectedDebugAndroidTest`.
- **Microservicios:** en VS Code, vista *Testing* → ▶ en cada proyecto, o `mvn test` dentro de la carpeta del servicio.

## 7. Estado

**Ninguna de estas pruebas se ha ejecutado todavía.** Se escribieron en un entorno sin Android SDK ni acceso a Maven Central. Se revisó la sintaxis de todo el código con los compiladores de Kotlin y Java, y se ejecutaron por separado las piezas sin dependencias (deducción de tipo y hash de claves de los microservicios). Al correrlas por primera vez, cualquier error indicará archivo y línea.
