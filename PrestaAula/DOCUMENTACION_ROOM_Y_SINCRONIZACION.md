# PrestaAula — Migración a Room y limitaciones de sincronización

## Decisiones técnicas

Se cambió la **forma de acceder a la base de datos**, no el motor. Room gestiona SQLite desde Android. Esta versión no crea una base externa ni depende de Internet y, por tanto, no comparte estados entre dispositivos.

- Antes: `PrestaAulaDbHelper : SQLiteOpenHelper`, cursores SQL y `ContentValues` utilizados directamente desde los repositorios.
- Ahora: `PrestaAulaDatabase : RoomDatabase`, cuatro `@Entity`, cuatro interfaces `@Dao`, y repositorios que llaman a esos DAO.
- `withTransaction` protege las operaciones indivisibles: reservar sin choques, entregar un recurso y recibir una devolución con estado de inventario coherente.
- Se reutiliza `prestaaula.db`. Las migraciones **1→5, 2→5, 3→5 y 4→5** copian los datos manteniendo identificadores y referencias, incluidos usuarios, equipos, préstamos e historial, sin borrar deliberadamente el contenido. No se habilitó migración destructiva.
- La antigua clase `PrestaAulaDbHelper.kt` se eliminó. Las pantallas, ViewModels, modelos y navegación existentes se conservaron.

## Cambios por archivo

| Archivo | Propósito |
| --- | --- |
| `app/build.gradle.kts` | dependencias Room 2.8.5 y procesador KSP |
| `build.gradle.kts` | declaración del plugin KSP |
| `data/room/Entidades.kt` | usuarios, equipos, préstamos y horarios como entidades Room |
| `data/room/Daos.kt` | consultas, inserciones, actualizaciones y búsquedas |
| `data/room/PrestaAulaDatabase.kt` | RoomDatabase, datos iniciales y migraciones de antiguas bases |
| `repository/UsuarioRepository.kt` | login a través de `UsuarioDao` y hash PBKDF2 |
| `repository/EquipoRepository.kt` | inventario y cambios de estado transaccionales |
| `repository/HorarioRepository.kt` | horario del docente mediante `HorarioDao` |
| `repository/PrestamoRepository.kt` | reservas, retiros, confirmaciones, devoluciones, historial y reportes vía DAO |
| `PrestaAulaApp.kt` | inicialización de la base Room única compartida por los repositorios |
| `app/src/androidTest/.../FlujoReservaInstrumentadoTest.kt` | test adaptado a Room |

## Requisitos del caso y estado

| Necesidad del Colegio Marcela Paz | Estado de la aplicación |
| --- | --- |
| Registrar inventario, código, marca, tipo y estado | Presente localmente |
| Consultar disponibilidad por equipo y horario | Presente localmente |
| Reservar anticipadamente sin conflictos de bloques | Validaciones presentes en una misma base local |
| Registrar curso, docente, retiro, devolución y estado del equipo | Presente localmente |
| Confirmaciones del docente y control del CRA | Presente localmente |
| Reportes de uso e incidencias; historial responsable | Presente localmente |
| Varios perfiles del colegio | Roles y cuentas demostrativas en una misma instalación |
| **Varios teléfonos compartiendo disponibilidad y reservas** | **NO implementado** |
| Consulta desde cualquier lugar con datos actualizados | **NO implementado** |

## ¿Qué se necesita para sincronización real?

Para cumplir íntegramente el requisito multi-dispositivo se necesita una autoridad central que procese las operaciones en un solo punto. Un diseño futuro sería:

`Android (Compose) -> ViewModels -> Repositorios -> API REST autenticada -> Servidor -> Base compartida`

Room podría conservarse como caché offline, pero **la decisión final de reservar debe ocurrir en el servidor**. La API debería validar horarios y roles y ejecutar comprobación de solapamiento + creación de reserva dentro de una transacción indivisible. Las actualizaciones de equipos, entregas, devoluciones, incidencias y reportes deben centralizarse igualmente. La consulta entre dispositivos requiere conexión al servidor; podrían utilizarse actualizaciones periódicas o notificaciones en tiempo real.

Este diseño implica infraestructura, autenticación real, manejo de sesiones, conflictos y despliegue. **No se incluyó código de servidor ni se afirmó que Room cumpla por sí solo el requisito**, para respetar el alcance académico y evitar añadir tecnología no vista en clases sin indicación del docente.

## Defensa técnica breve ante el profesor

> «Migramos el acceso a datos desde SQLiteOpenHelper a Room. El motor sigue siendo SQLite, pero ahora tenemos entidades que representan las tablas, DAO para las consultas y una clase RoomDatabase. Mantuvimos repositorios y ViewModels, y usamos transacciones para evitar inconsistencias al registrar reservas, entregas y devoluciones. La aplicación persiste los datos localmente y dispone de una migración que conserva los registros anteriores. Para sincronizar distintos teléfonos necesitaríamos un servidor central, ya que Room no comparte automáticamente la información entre instalaciones».

### Preguntas probables

**¿Room es una base de datos externa?** No. Es una biblioteca de persistencia que utiliza SQLite localmente.

**¿Para qué sirven las entidades?** Son las clases que describen las tablas y sus columnas.

**¿Para qué sirven los DAO?** Declaran operaciones y consultas sobre las entidades utilizando anotaciones como `@Query` y `@Insert`.

**¿Para qué sirve RoomDatabase?** Concentra la configuración, acceso a DAO y control de versiones del esquema.

**¿Cómo mantienen los préstamos consistentes?** Los pasos de consultar disponibilidad y reservar, o marcar préstamo y equipo, ocurren en transacciones de Room.

**¿Si dos profesores usan teléfonos distintos se impiden conflictos?** Todavía no. Los conflictos se impiden dentro de un mismo archivo local. Una solución distribuida debe validarlos en el servidor para asegurar que dos solicitudes simultáneas no reserven el mismo equipo.

**¿Cómo comprobaremos todo?** Gradle Sync, compilación y pruebas instrumentadas de Android; estos pasos siguen pendientes en un equipo con SDK y emulador.

## Verificaciones efectuadas aquí

- Modelos Kotlin `Modelos.kt`, `ReglasReserva.kt`, `Formatos.kt` y `BloquesHorarios.kt` compilados con `kotlinc` local.
- Simulación del esquema SQLite previo y reconstrucción con datos de prueba de versiones 1 y 4 hacia las nuevas tablas: se conservaron los registros, identificadores y claves foráneas.
- Revisión estática de referencias: los repositorios ya no usan `SQLiteOpenHelper` ni cursores SQL directamente.
- **Sin ejecutar:** compilación completa de Room/KSP, APK, pruebas Android y sincronización de dispositivos. No hay Android SDK configurado en este entorno.
