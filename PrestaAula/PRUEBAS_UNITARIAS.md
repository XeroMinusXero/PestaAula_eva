# Pruebas de PrestaAula (versión final fusionada)

Este documento une las pruebas de las dos versiones del equipo: la del compañero, ya ejecutada en un celular, y la complementaria. Se agregaron también las pruebas de Retrofit y de los microservicios. Los casos repetidos se eliminaron al fusionar.

## 1. Dónde está cada tipo de prueba

| Carpeta | Tipo | Se ejecuta en | Cantidad |
|---|---|---|---|
| `app/src/test/` | Unitarias locales | PC (JVM), sin emulador | 91 |
| `app/src/androidTest/` | Instrumentadas | Celular o emulador | 27 |
| `microservicios/ms-equipos/src/test/` | Unitarias del backend | PC | 10 |
| `microservicios/ms-reservas/src/test/` | Unitarias del backend | PC | 13 |
| **Total** | | | **141** |

## 2. Herramientas y para qué se usó cada una

| Herramienta | Uso |
|---|---|
| **JUnit 5** | Estructura de las pruebas locales y del backend (`@Test`, `@BeforeEach`, `assertEquals`) |
| **JUnit 4 + Vintage** | Las pruebas originales `ReglasReservaTest` y `ExampleUnitTest` siguen en JUnit 4; el motor Vintage las ejecuta junto a las de JUnit 5. Las instrumentadas usan JUnit 4 porque el runner de Android (`AndroidJUnit4`) lo exige |
| **Kotest** | Reglas de negocio de los bloques horarios (`BloquesHorariosTest`, estilo StringSpec) |
| **Moshi** (vía Retrofit) | Convierte el JSON en data class de Kotlin, como en la clase del profesor; `JsonDataException` indica un JSON con otro formato |
| **MockK** | Simular repositorios e interfaces Retrofit en la app (`mockk`, `coEvery`, `coVerify`) |
| **kotlinx-coroutines-test** | Reemplazar `Dispatchers.Main` y avanzar corrutinas (`runTest`, `advanceUntilIdle`, `runCurrent`) sin `Thread.sleep` |
| **Compose UI Test** | Pantallas: buscar por texto, escribir, pulsar y comprobar (`onNodeWithText`, `performClick`, `assertIsSelected`) |
| **Mockito + MockMvc** (backend) | Simular la base de datos y el otro microservicio, y llamar a los endpoints sin levantar el servidor |

## 3. Pruebas locales de la app (`app/src/test/`)

| Archivo | Casos | Qué verifica |
|---|---|---|
| `ExampleUnitTest` | 1 | Que la configuración de pruebas funciona |
| `ReglasReservaTest` | 4 | Reglas originales de choque: borde exacto, solapamiento, RETIRADO bloquea, CANCELADO/DEVUELTO no bloquean |
| `ReglasAdicionalesReservaTest` | 9 | Horarios separados, intervalo inválido (fin ≤ inicio), reserva idéntica o contenida, bordes de inicio y fin, lista vacía, solo cuentan las reservas activas |
| `model/BloquesHorariosTest` (Kotest) | 7 | 9 bloques numerados, horas válidas y ordenadas, bloques consecutivos sin choque, recreo, reserva de 2 bloques que choca |
| `repository/PrestamoRepositoryValidacionesTest` | 3 | Curso vacío, reserva en el pasado y reserva en dos días se rechazan **sin tocar la base** (`verify { db wasNot Called }`) |
| `FormulariosViewModelTest` | 8 | Login (estado inicial, correo vacío o inválido, clave vacía, login exitoso, error del repositorio) y formulario de equipo (campos obligatorios, normalización, código duplicado) |
| `viewmodel/AuthViewModelTest` | 3 | `cargando = true` mientras responde la base, credenciales incorrectas y cierre de sesión |
| `viewmodel/InventarioViewModelTest` | 4 | Carga del inventario; un equipo PRESTADO no va a mantención; ida y vuelta entre DISPONIBLE y EN_MANTENCION |
| `viewmodel/ReservaViewModelTest` | 10 | Formulario de reserva: estado inicial, curso vacío, formato de fecha, fecha pasada, ajuste de bloques, reserva válida, choque de horario |
| `viewmodel/PrestamoViewModelsTest` | 10 | Entrega, confirmaciones del docente y devolución (buen estado, daño sin observaciones, daño con observaciones, sin confirmación) |
| `repository/RepositoriosRemotosTest` | 9 | **Retrofit:** conversión de JSON, envío de datos, mensaje de error del servidor (409), servidor apagado, fechas ISO, feriado encontrado o no, feriados regionales ignorados, caché por año |
| `viewmodel/EquiposPracticaViewModelTest` | 11 | **API del profesor (EduForal):** Inicio → Cargando → Datos, búsqueda con filtro, sin coincidencias = Vacio, texto de más de 80 caracteres, 400, sin red, JSON inválido, detalle por id, 404, ubicación null |
| `viewmodel/RemotoViewModelsTest` | 12 | **Pantallas remotas:** listar, error de conexión, crear, editar, eliminar, copiar a Room, reserva en feriado bloqueada, reserva en día hábil guardada, API de feriados caída, lista de feriados |

## 4. Pruebas instrumentadas (`app/src/androidTest/`)

| Archivo | Casos | Qué verifica |
|---|---|---|
| `ExampleInstrumentedTest` | 1 | Nombre del paquete |
| `FlujoReservaInstrumentadoTest` | 8 | Con Room en memoria: horario docente y choque, bloque inválido, solo docentes reservan, código duplicado, retiro → **PRESTADO**, devolución en buen estado → **DISPONIBLE**, daño → **EN_MANTENCION**, orden y titularidad de las confirmaciones |
| `PrestamoRepositoryInstrumentadoTest` | 9 | Solapamiento parcial, horarios distintos, bloques consecutivos, bloque no asignado, equipo en mantención, cancelación de reservas al dañarse un equipo, CON_DETALLES, cambios de estado manuales prohibidos |
| `FormulariosComposeTest` | 4 | Login muestra campos y botón, error sin correo, seleccionar bloque en Mi horario, menú del CRA |
| `PantallasComposeTest` | 5 | Correo sin @, clave vacía, login real contra Room, selector de bloques de la reserva, errores del formulario de equipo |

## 5. Pruebas de los microservicios

| Archivo | Casos | Qué verifica |
|---|---|---|
| `ms-equipos/.../EquipoServiceTest` | 7 | Código a mayúsculas, duplicado rechazado, 404, paso a mantención, PRESTADO manual prohibido, no eliminar un equipo prestado, eliminación |
| `ms-equipos/.../EquipoControllerTest` | 3 | GET devuelve JSON, POST sin marca → 400 con mensaje, equipo inexistente → 404 |
| `ms-reservas/.../ReservaServiceTest` | 11 | Regla de solapamiento y borde exacto, reserva válida, choque, consecutiva, horario inválido (no consulta a ms-equipos), pasado, equipo inexistente, equipo en mantención, cancelación, doble cancelación |
| `ms-reservas/.../ReservaControllerTest` | 2 | POST sin curso → 400; choque → 409 con mensaje |

## 6. Cómo ejecutarlas

- **App, locales:** clic derecho en `app/src/test/java` → *Run 'Tests in java'*, o `.\gradlew.bat testDebugUnitTest`.
- **App, instrumentadas:** celular conectado y desbloqueado → clic derecho en `app/src/androidTest/java` → *Run*, o `.\gradlew.bat connectedDebugAndroidTest`.
- **Microservicios:** en IntelliJ, clic derecho en `src/test/java` → *Run 'All Tests'*, o `mvn test`.

## 7. Cómo contribuyen a la calidad (IE 3.2.2)

- **Estabilidad:** si alguien cambia una regla sin querer (por ejemplo, permitir dos reservas a la misma hora), una prueba falla antes de llegar a producción.
- **Seguridad e integridad:** comprueban que el servidor rechaza datos inválidos (400) y operaciones prohibidas (409), aunque alguien se salte la app. Por ejemplo, un equipo PRESTADO no se puede cambiar a mano.
- **Confiabilidad:** comprueban que la app muestra mensajes claros cuando un servicio está caído, en lugar de cerrarse.
- **Aislamiento:** gracias a MockK y Mockito, cada prueba revisa una sola pieza, sin depender de la red, de MySQL ni del celular.

## 8. Estado de ejecución

| Grupo | Estado |
|---|---|
| 13 instrumentadas de la versión del compañero | Aprobadas en el celular SM-S931B (29/11, 23:56) |
| 15 locales de la versión del compañero | Ejecutadas con Gradle (BUILD SUCCESSFUL, 30/11). Queda por confirmar la cantidad en el reporte HTML |
| Pruebas agregadas en la fusión (76 locales, 14 instrumentadas, 23 del backend) | **Pendientes de ejecutar.** Se escribieron sin poder compilarse |
