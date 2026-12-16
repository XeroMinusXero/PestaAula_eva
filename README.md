# PrestaAula

**Desarrollo de Aplicaciones Móviles – Sección 003D**  
**Integrantes:** Bastián González y Pablo Véliz

PrestaAula es una aplicación Android desarrollada en **Kotlin**, con **Jetpack Compose, Material 3 y Room**, para gestionar el préstamo de recursos tecnológicos del Colegio Marcela Paz. La idea es reemplazar el registro manual del CRA por un sistema donde se pueda revisar qué equipos hay, reservarlos y dejar constancia de sus préstamos y devoluciones.

## ¿Qué permite hacer?

- **Docentes:** iniciar sesión, registrar los bloques en los que tienen clases, pedir equipos con búsqueda en cascada y calendario, revisar feriados y confirmar retiros y devoluciones.
- **Encargado del CRA:** administrar el inventario (con íconos y ubicación), incorporar equipos desde el catálogo institucional del profesor, registrar entregas y devoluciones, revisar el historial y dejar observaciones.
- **UTP y Administración:** consultar los reportes disponibles para sus perfiles.

La aplicación comprueba que las reservas se hagan en bloques válidos y evita que dos docentes reserven el mismo equipo en horarios que se superponen. Si un recurso se devuelve con problemas, puede quedar marcado **en mantención**.

## Ajustes v3.1

- **Paleta sobria beige / café oscuro**, con letras negras en tema claro y blancas en tema oscuro (los colores de estado pasaron a tonos tierra).
- **Inicio:** tarjetas del mismo alto en cada fila; tocar el saludo abre **Mi perfil**.
- **Mi perfil:** datos de quien tiene la sesión abierta; el docente ve su horario, sus reservas activas y su próxima reserva.
- **La API del profesor como base del catálogo:** `ms-equipos` copia sus equipos al inventario y publica todo el inventario con el mismo contrato de la API del profesor. En la app hay una sola lista, sin distinguir orígenes.
- **Volver seguro:** tocar la flecha de volver muchas veces seguidas ya no deja la pantalla en blanco.
- **Pedir equipo:** buscador con **menú desplegable** (usa el buscador del catálogo) y **curso desde una lista** de 1°A a 8°C (validado también en `ms-prestamos`).
- **Nuevo equipo (CRA):** el código muestra en un menú los ya registrados, sugiere el siguiente libre y marca en rojo un código repetido.
- **Disponibilidad (CRA, UTP y Finanzas):** barra de búsqueda por código, marca o sala.

## Cambios de la última versión (v3: microservicios + Room como copia local)

- **3 microservicios Spring Boot con MySQL (XAMPP):** `ms-usuarios` (login y horario docente), `ms-equipos` (inventario y API del profesor) y `ms-prestamos` (reservas, entregas y devoluciones). Todos los teléfonos ven los mismos datos.
- **Room como copia local (como Facebook):** la app abre al instante con lo último descargado, se puede **leer sin conexión** (aparece una franja "Sin conexión…") y **vuelve a la pantalla donde estaba** aunque Android la cierre. Para guardar cambios se necesita conexión con el servidor.
- **API del profesor (EduForal)** consumida por `ms-equipos`. El encargado CRA incorpora sus equipos al inventario real (MySQL).
- **Feriados:** `ms-prestamos` rechaza las reservas en feriado. La app mantiene la pantalla Feriados y el aviso al elegir la fecha.
- **Inventario completo desde la app:** agregar, **editar**, **eliminar**, enviar a mantención y habilitar.
- **Foto de la devolución** guardada en el servidor y visible desde el historial en cualquier teléfono.
- Se mantiene el rediseño anterior: íconos por tipo de equipo, tema claro/oscuro, "Pedir equipo" en cascada y calendario en todas las fechas.

## Tecnologías utilizadas

| Herramienta | Uso en el proyecto |
| --- | --- |
| Kotlin, Jetpack Compose y Material 3 | Lenguaje, pantallas y diseño |
| Navigation Compose | Navegación según el rol, con restauración de la última pantalla |
| ViewModel y StateFlow | Estado de la interfaz (MVVM) |
| Retrofit + Moshi | Conexión con los 3 microservicios y con la API de feriados |
| Room (SQLite) | Copia local de lo descargado, sesión abierta y última pantalla |
| Spring Boot 3.5.6 + JPA + MySQL | Microservicios propios (carpeta `../microservicios`) |
| Cámara de Android | Foto del equipo al devolverlo |

Detalle de la arquitectura en `ARQUITECTURA.md`.

## Cómo abrir el proyecto

1. Levantar MySQL y los 3 microservicios (ver `../INSTRUCCIONES_EJECUCION.md`, sección 2).
2. Abrir **la carpeta `PrestaAula`** en Android Studio (**File > Open**) y sincronizar Gradle (SDK 37, JDK 17).
3. Conectar el celular por USB y ejecutar los `adb reverse` de las instrucciones, o usar el emulador cambiando `ApiConfig.HOST` a `10.0.2.2`.
4. Seleccionar la configuración **`app`** y presionar **Run**.

## Usuarios de prueba

Todas las cuentas utilizan la clave **`1234`**.

| Perfil | Correo |
| --- | --- |
| Encargado CRA | `cra@colegiomp.cl` |
| Docente 1 | `carlos@colegiomp.cl` |
| Docente 2 | `ana@colegiomp.cl` |
| UTP | `utp@colegiomp.cl` |
| Administración | `finanzas@colegiomp.cl` |

Son usuarios de demostración creados por `ms-usuarios`. Las claves se guardan en MySQL como hash PBKDF2 con sal aleatoria y nunca viajan de vuelta a la app. Carlos trae horario completo de lunes a viernes; Ana parte sin horario.

## Cómo probar el funcionamiento

1. Ingresar como docente (Carlos ya tiene horario; con Ana, primero configurar **Mi horario**).
2. Abrir **Pedir equipo**, elegir el tipo, buscar y tocar un equipo disponible, elegir la fecha en el calendario y los bloques, escribir el curso y confirmar.
3. Comprobar en **Mis reservas** que la reserva aparece activa. Como CRA, en **Disponibilidad**, el equipo aparece **«Reservado por…»**.
4. Cerrar sesión e ingresar como otro docente para intentar reservar el mismo recurso en el mismo horario. La aplicación debe impedir el choque.
5. Ingresar como encargado del CRA y registrar el retiro durante el horario de la reserva. El estado debe pasar a **«Prestado por…»**.
6. Completar la devolución, agregar observaciones y, cuando corresponda, utilizar la cámara para registrar una fotografía del equipo.
7. Revisar el historial y los reportes desde los perfiles autorizados.

Las pruebas automatizadas se ejecutan desde Android Studio; ver `PRUEBAS_UNITARIAS.md`.

## APIs, microservicios y pruebas

- **ms-usuarios / ms-equipos / ms-prestamos:** endpoints propios con reglas de negocio y MySQL.
- **API del profesor (EduForal):** la consume `ms-equipos` (`/api/catalogo`); la app ve el catálogo y el CRA incorpora equipos.
- **API de feriados (Nager.Date):** regla en `ms-prestamos` y pantalla **Feriados** en la app.
- **Pruebas:** app (unitarias locales + instrumentadas) y microservicios (JUnit 5 + Mockito). Ver `PRUEBAS_UNITARIAS.md`.
- **Cómo ejecutar todo:** `../INSTRUCCIONES_EJECUCION.md`.

## Limitaciones actuales

- Sin conexión la app **solo permite leer** lo último descargado; no guarda cambios pendientes para enviarlos después (se eligió así para evitar conflictos entre teléfonos).
- Las fotos de devolución no se copian al teléfono: verlas requiere conexión.
- El catálogo del profesor requiere que el PC tenga internet.
- Los bloques horarios son de ejemplo y tendrían que ajustarse a los oficiales del colegio.
