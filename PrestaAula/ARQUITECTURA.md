# PrestaAula v3: arquitectura (Room + microservicios + APIs)

## 1. Quién guarda qué

| Dato | Fuente oficial | Copia en el teléfono (Room) |
|---|---|---|
| Usuarios y claves | `ms-usuarios` → MySQL `prestaaula_usuarios` | Solo el usuario que inició sesión, **sin clave** |
| Horario docente | `ms-usuarios` → tabla `horarios` | `horarios_docente` |
| Inventario | `ms-equipos` → MySQL `prestaaula_equipos` | `equipos` |
| Equipos de la API del profesor | Se copian al inventario de `ms-equipos` (al iniciar y cada 10 min) | Como cualquier equipo, en `equipos` |
| Reservas y préstamos | `ms-prestamos` → MySQL `prestaaula_prestamos` | `prestamos` (sin la foto) |
| Foto de la devolución | `ms-prestamos` (columna `foto`, Base64) | No se copia |
| Feriados | API Nager.Date (la consultan `ms-prestamos` y la app) | En memoria |
| Sesión y última pantalla | Solo el teléfono | `sesion` (una fila) |

## 2. Lectura y escritura ("como Facebook")

Todo pasa por dos funciones de `repository/Conectividad.kt`:

```kotlin
// LEER: descarga, guarda en Room y responde desde Room.
suspend fun listar() = leerConCache(
    refrescar = { dao.reemplazarTodos(api.listar().map { it.aEntidad() }) },
    leerLocal = { dao.listar().map { it.aModelo() } }
)

// ESCRIBIR: siempre en el microservicio. Si responde bien, se actualiza la copia.
suspend fun insertar(equipo: Equipo): Long {
    val creado = enServidor("agregar equipos") { api.crear(equipo.aBody()) }
    dao.guardar(creado.aEntidad())
    return creado.id
}
```

| Situación | `leerConCache` | `enServidor` |
|---|---|---|
| Servidor responde | Reemplaza la copia y muestra lo nuevo | Guarda en MySQL y actualiza la copia |
| Sin conexión (IOException) o servidor caído (5xx) | Muestra la copia + franja "Sin conexión…" | Lanza `SinConexionException` ("para … necesitas conexión") |
| Regla rota (4xx) | Muestra el mensaje del servidor | Muestra el mensaje del servidor (ej. "El equipo ya está reservado…") |

**Por qué no se guardan cambios sin conexión:** dos teléfonos podrían reservar el mismo equipo offline y el conflicto aparecería después. Las reglas (choques, horario, feriados) las decide el servidor en el momento.

**Cada pantalla reemplaza solo su parte de la copia** (`reemplazarActivos`, `reemplazarDeDocente`, `reemplazarDeEquipo`, `reemplazarTodos`). Así, si una reserva se devolvió desde otro teléfono, deja de aparecer como activa al refrescar.

## 3. Volver a la misma pantalla

1. Al iniciar sesión, `UsuarioRepository` guarda la fila `sesion`.
2. Cada vez que cambia la pantalla, `AppNavigation` guarda su ruta real (ej. `historial/3`) con `AuthViewModel.recordarPantalla`.
3. Al abrir la app, `AuthViewModel` lee la sesión: sin login, parte en Inicio y navega a la última pantalla guardada.
4. Al cerrar sesión se borra la fila.

## 4. Microservicios

| Servicio | Puerto | Endpoints principales | Llama a |
|---|---|---|---|
| `ms-usuarios` | 8083 | `POST /api/usuarios/login`, `GET /api/usuarios/{id}`, `GET/PUT /api/usuarios/{id}/horario[/{dia}]` | — |
| `ms-equipos` | 8081 | `GET/POST/PUT/DELETE /api/equipos`, `PATCH /{id}/estado`, `POST /{id}/entregar`, `POST /{id}/recibir`, `GET /api/practica/v1/equipos` (contrato de la API del profesor), `POST /api/practica/v1/sincronizar` | API del profesor |
| `ms-prestamos` | 8082 | `GET/POST /api/prestamos`, `/{id}/cancelar`, `/{id}/entregar`, `/{id}/confirmar-retiro`, `/{id}/confirmar-devolucion`, `/{id}/devolver`, `/{id}/foto`, `/equipo/{id}/cancelar-reservas` | ms-usuarios, ms-equipos, Nager.Date |

Orden de validación al reservar (`PrestamoService.crear`): datos básicos → **feriado** → rol docente → bloques válidos dentro de **su horario** → equipo **disponible** → **sin choque**. El método es `synchronized`, así dos teléfonos no pueden reservar el mismo equipo y horario al mismo tiempo.

Errores, iguales en los 3 servicios (`ManejadorErrores`): 400 datos inválidos, 401 login incorrecto, 404 no existe, 409 regla de negocio, 503 otro servicio caído. Todos responden `{"mensaje": "..."}`, y ese texto es el que muestra la app.
