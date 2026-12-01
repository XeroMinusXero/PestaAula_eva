# PrestaAula

**Desarrollo de Aplicaciones Móviles – Sección 003D**  
**Integrantes:** Bastián González y Pablo Véliz

PrestaAula es una aplicación Android desarrollada en **Kotlin**, con **Jetpack Compose, Material 3 y Room**, para gestionar el préstamo de recursos tecnológicos del Colegio Marcela Paz. La idea es reemplazar el registro manual del CRA por un sistema donde se pueda revisar qué equipos hay, reservarlos y dejar constancia de sus préstamos y devoluciones.

## ¿Qué permite hacer?

- **Docentes:** iniciar sesión, registrar los bloques en los que tienen clases, consultar la disponibilidad de recursos, realizar reservas y confirmar retiros y devoluciones.
- **Encargado del CRA:** administrar equipos, registrar entregas y devoluciones, revisar el historial y dejar observaciones sobre el estado de los recursos.
- **UTP y Administración:** consultar los reportes disponibles para sus perfiles.

La aplicación comprueba que las reservas se hagan en bloques válidos y evita que dos docentes reserven el mismo equipo en horarios que se superponen. Si un recurso se devuelve con problemas, puede quedar marcado **en mantención**.

## Cambios de la última versión

Se realizaron algunas mejoras en las pantallas para facilitar su uso:

- **Inicio de sesión:** se ajustó el texto de los campos de correo y clave a negro, para que sea legible sobre el fondo claro.
- **Disponibilidad:** ahora se puede tocar la fecha y elegir directamente un día desde un calendario de Material 3. Los botones **Anterior** y **Siguiente** siguen disponibles.
- **Estado de los equipos:** cuando un recurso está ocupado, se diferencia entre **«Reservado por [docente]»** y **«Prestado por [docente]»**, según el estado del préstamo.
- **Mi horario:** los días se eligen desde una fila horizontal y los bloques aparecen en dos columnas. Se pueden marcar o desmarcar con un toque y guardar el horario de cada día por separado. Los bloques ya guardados vuelven a aparecer seleccionados.
- **Bloques horarios:** se corrigió la numeración del último bloque y su validación de guardado.

Estos cambios se hicieron utilizando los componentes y las bibliotecas que ya tenía el proyecto, sin agregar dependencias nuevas.

## Tecnologías utilizadas

| Herramienta | Uso en el proyecto |
| --- | --- |
| Kotlin | Lenguaje de programación |
| Jetpack Compose y Material 3 | Pantallas, formularios y diseño visual |
| Navigation Compose | Navegación entre pantallas según el rol |
| ViewModel y StateFlow | Manejo del estado de la interfaz |
| Room (SQLite) | Almacenamiento local de usuarios, equipos, préstamos y horarios |
| Cámara de Android | Fotografía del equipo al momento de devolverlo |

El código está separado en pantallas, ViewModels, repositorios y clases de datos. Los repositorios utilizan los DAO de Room para consultar y modificar la información. Las operaciones de préstamo y devolución incluyen transacciones para mantener consistentes los registros.

## Cómo abrir el proyecto

1. Descomprimir el ZIP.
2. Abrir **la carpeta interna `PrestaAula`** desde **File > Open** en Android Studio. Es la que contiene `app`, `gradle` y `settings.gradle.kts`.
3. Sincronizar el proyecto con Gradle. El proyecto utiliza **SDK 37** y **Java/JDK 17**.
4. Conectar un teléfono Android con depuración USB activada o seleccionar un emulador configurado.
5. Seleccionar la configuración **`app`** y presionar **Run**.

Si ya hay una versión instalada y quieres conservar sus datos, no la desinstales. La base mantiene el nombre `prestaaula.db` y contempla migraciones hasta la versión 5. Aun así, es recomendable respaldar los datos antes de cambiar de versión.

## Usuarios de prueba

Todas las cuentas utilizan la clave **`1234`**.

| Perfil | Correo |
| --- | --- |
| Encargado CRA | `cra@colegiomp.cl` |
| Docente 1 | `carlos@colegiomp.cl` |
| Docente 2 | `ana@colegiomp.cl` |
| UTP | `utp@colegiomp.cl` |
| Administración | `finanzas@colegiomp.cl` |

Son usuarios de demostración. Las contraseñas se almacenan utilizando PBKDF2 con sal aleatoria.

## Cómo probar el funcionamiento

1. Ingresar como docente y configurar los bloques de **Mi horario**.
2. Elegir una fecha desde el calendario de **Disponibilidad** y reservar un equipo para un horario válido.
3. Comprobar que el equipo aparezca como **«Reservado por…»** con el nombre correspondiente.
4. Cerrar sesión e ingresar como otro docente para intentar reservar el mismo recurso en el mismo horario. La aplicación debe impedir el choque.
5. Ingresar como encargado del CRA y registrar el retiro durante el horario de la reserva. El estado debe pasar a **«Prestado por…»**.
6. Completar la devolución, agregar observaciones y, cuando corresponda, utilizar la cámara para registrar una fotografía del equipo.
7. Revisar el historial y los reportes desde los perfiles autorizados.

La aplicación ya se ha ejecutado en un teléfono Android. Los tests automatizados incluidos en el proyecto (reglas de reserva y prueba instrumentada de flujo) deben ejecutarse por separado desde Android Studio si se quiere validar esos casos.

## Microservicios, API externa y pruebas (Evaluación Parcial 5)

- **Microservicios propios (Spring Boot + MySQL):** `ms-equipos` (puerto 8081, inventario) y `ms-reservas` (puerto 8082, reservas con validación de choques en el servidor). Están en la carpeta `microservicios/`, junto a esta carpeta.
- **Retrofit:** la app consume ambos microservicios desde las pantallas **Inventario en servidor** (CRA) y **Reservas en servidor** (docente).
- **API externa:** feriados de Chile desde Nager.Date. La app no permite reservar en feriados y tiene la pantalla **Feriados**.
- **API del profesor:** catálogo de práctica EduForal (Ruta C del taller), con lista, detalle por id y búsqueda, en la pantalla **Catálogo remoto de práctica**.
- **Pruebas:** 118 en la app y 23 en los microservicios. Ver `PRUEBAS_UNITARIAS.md`.
- **Cómo ejecutar todo:** ver `INSTRUCCIONES_EJECUCION.md` en la carpeta superior.

## Limitaciones actuales

El flujo completo de préstamo y devolución sigue en la base local (Room). El inventario y las reservas **en servidor** sí se comparten entre teléfonos a través de los microservicios. Llevar también entregas y devoluciones al servidor queda como mejora para la Evaluación Final Transversal.

Los horarios incluidos son de ejemplo y tendrían que ajustarse a los bloques oficiales del colegio. Tampoco se incluyen compras ni incorporación administrativa de equipos nuevos fuera de la gestión del inventario existente.

Para más detalles técnicos sobre la base de datos y su migración, consultar `DOCUMENTACION_ROOM_Y_SINCRONIZACION.md`.
