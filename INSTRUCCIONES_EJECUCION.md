# PrestaAula: instrucciones para ejecutar el proyecto final

DSY1105 Desarrollo de Aplicaciones Móviles · Sección 003D · Evaluación Parcial 5

> **Regla de oro de la pauta:** si algo no se ejecuta en la defensa, los ítems siguientes valen cero. Ensaya este documento completo **en el mismo computador que vas a usar**, al menos una vez, antes del día de la defensa.

---

## 0. Qué contiene la entrega

```
PrestaAula_Final/
├── INSTRUCCIONES_EJECUCION.md     ← este documento
├── PrestaAula/                    ← app Android (Kotlin + Compose + Room + Retrofit)
│   ├── app/src/main/...           ← código de la app
│   ├── app/src/test/...           ← pruebas unitarias locales (91)
│   ├── app/src/androidTest/...    ← pruebas instrumentadas (27)
│   ├── PRUEBAS_UNITARIAS.md
│   └── keystore.properties.ejemplo
└── microservicios/
    ├── ms-equipos/                ← Spring Boot, puerto 8081, base prestaaula_equipos
    └── ms-reservas/               ← Spring Boot, puerto 8082, base prestaaula_reservas
```

### Arquitectura en una línea

```
App (Compose → ViewModel → Repositorio) ──Retrofit──► ms-equipos (8081) ──► MySQL prestaaula_equipos
                                          ├─Retrofit──► ms-reservas (8082) ──► MySQL prestaaula_reservas
                                          │                 └──RestTemplate──► ms-equipos (valida el equipo)
                                          ├─Retrofit──► API externa Nager.Date (feriados de Chile)
                                          ├─Retrofit──► API de práctica del profesor (EduForal, solo lectura)
                                          └─Room──────► SQLite local (usuarios, horarios, préstamos)
```

---

## 1. Requisitos del computador

| Programa | Para qué | Nota |
|---|---|---|
| **Android Studio** (reciente, con SDK 37) | Abrir y ejecutar la app | Trae su propio JDK |
| **IntelliJ IDEA** (Community sirve) | Abrir y ejecutar los microservicios | Trae Maven incluido |
| **JDK 17 o superior** | Spring Boot | IntelliJ puede descargarlo: *File → Project Structure → SDK* |
| **XAMPP** | MySQL en el puerto 3306 | Usuario `root` sin clave (valor por defecto) |
| Celular con depuración USB **o** emulador | Ejecutar la app | |
| **Internet** | Descargar dependencias la 1ª vez y consultar feriados | Ver precaución abajo |

> **Precaución:** la primera vez, Gradle y Maven descargan cientos de MB. Si la red del laboratorio es lenta o bloquea descargas, **haz el primer Sync y el primer arranque en casa con tu notebook** y lleva ese notebook a la defensa.

---

## 2. Paso a paso (unos 15 min la primera vez y 3 min las siguientes)

### Paso 1 (1 min): encender MySQL
1. Abre el **XAMPP Control Panel**.
2. Pulsa **Start** en la fila **MySQL**. Debe quedar en verde, en el puerto 3306.
3. No hace falta crear las bases: los microservicios las crean solos (`createDatabaseIfNotExist=true`).

Si tu MySQL tiene clave, edita `spring.datasource.password=` en `src/main/resources/application.properties` de **ambos** microservicios.

### Paso 2 (5 min): levantar `ms-equipos` (primero)
1. En IntelliJ: **File → Open** y elige `microservicios/ms-equipos/pom.xml` → **Open as Project**.
2. Espera a que Maven descargue las dependencias (barra inferior).
3. Abre `src/main/java/cl/duoc/prestaaula/equipos/MsEquiposApplication.java` y pulsa el triángulo verde ▶.
4. En la consola debe aparecer `Tomcat started on port 8081`.
5. Verifica en el navegador: **http://localhost:8081/api/equipos**. Debe mostrar 4 equipos en JSON (NTB-001, NTB-002, TAB-001, PRY-001), que se cargan solos la primera vez.

### Paso 3 (5 min): levantar `ms-reservas` (después)
1. En otra ventana de IntelliJ: **File → Open** y elige `microservicios/ms-reservas/pom.xml`.
2. Ejecuta `MsReservasApplication.java` ▶. Debe aparecer `Tomcat started on port 8082`.
3. Verifica: **http://localhost:8082/api/reservas**. La respuesta debe ser `[]`.

> **Precaución:** `ms-reservas` consulta a `ms-equipos` antes de guardar una reserva. Si `ms-equipos` está apagado, la app mostrará "El microservicio de equipos no responde".

Alternativa por terminal (si tienes Maven instalado): `mvn spring-boot:run` dentro de cada carpeta.

### Paso 4 (3 min): configurar la dirección del servidor en la app
Archivo: `PrestaAula/app/src/main/java/cl/duoc/prestaaula/data/remote/ApiConfig.kt`

| Dónde corre la app | Valor de `HOST` |
|---|---|
| Emulador de Android Studio | `"10.0.2.2"` (viene así) |
| Celular físico | La IP del computador, por ejemplo `"192.168.1.15"` |

Para el **celular físico**:
1. En el PC, abre PowerShell y escribe `ipconfig`. Copia la **Dirección IPv4** del adaptador Wi-Fi.
2. El celular y el PC deben estar en **la misma red Wi-Fi**. Las redes de invitados suelen aislar los equipos; en ese caso usa el hotspot del celular.
3. Windows preguntará si permites que **Java** acceda a la red. Marca **Redes privadas** y acepta. Si no apareció, ve a *Firewall de Windows → Permitir una aplicación* y habilita Java.
4. Prueba desde el navegador **del celular**: `http://TU_IP:8081/api/equipos`. Si ves el JSON, la app también lo verá.

### Paso 5 (3 min): ejecutar la app
1. En Android Studio: **File → Open** y elige la carpeta `PrestaAula` (la que tiene `settings.gradle.kts`).
2. Pulsa **Sync Project with Gradle Files** (ícono del elefante) y espera *BUILD SUCCESSFUL*.
3. Elige el emulador o el celular y pulsa **Run ▶**.

### Usuarios de prueba (clave `1234`)
| Perfil | Correo |
|---|---|
| Encargado CRA | `cra@colegiomp.cl` |
| Docente 1 | `carlos@colegiomp.cl` |
| Docente 2 | `ana@colegiomp.cl` |
| UTP | `utp@colegiomp.cl` |
| Administración | `finanzas@colegiomp.cl` |

---

## 3. Recorrido de demostración (cubre los pasos 3, 4 y 5 de la pauta)

**A. Persistencia remota: insertar, actualizar y eliminar (como CRA)**
1. Entra como `cra@colegiomp.cl` y abre **Inventario en servidor**.
2. **Insertar:** escribe código `NTB-010`, marca `Dell` y pulsa **Crear en servidor**.
3. Abre **phpMyAdmin** (http://localhost/phpmyadmin), entra a la base `prestaaula_equipos` y a la tabla `equipos`: la fila nueva aparece.
4. **Actualizar:** pulsa **Editar** en NTB-010, cambia la marca y pulsa **Guardar cambios**. Refresca phpMyAdmin.
5. **Cambiar estado:** pulsa **Mantención** y luego **Habilitar**.
6. **Eliminar:** pulsa **Eliminar**. La fila desaparece de MySQL.
7. **Copiar equipos nuevos al inventario local:** los equipos del servidor pasan a Room y se pueden usar en el flujo de préstamo local.
8. Para comprobar el error de negocio, intenta crear `NTB-001` otra vez. La app muestra "Ya existe un equipo con el código NTB-001" (HTTP 409 desde el servidor).

**B. Microservicio de reservas + API externa (como docente)**
1. Entra como `carlos@colegiomp.cl` y abre **Reservas en servidor**.
2. Elige un equipo, una fecha futura en día hábil, un bloque y un curso, y pulsa **Reservar en servidor**.
3. Revisa la tabla `reservas` en la base `prestaaula_reservas` de phpMyAdmin.
4. **Choque de horario:** cierra sesión, entra como `ana@colegiomp.cl` y reserva el mismo equipo y bloque. El **servidor** lo rechaza con "El equipo ya está reservado en ese horario".
5. **Feriado:** pon la fecha `25/12/2026`. La app consulta la API externa y bloquea la reserva ("es feriado (Navidad)") **sin llamar al microservicio**.
6. Abre **Feriados** para mostrar la lista que entrega la API externa.

**C. API de práctica del profesor (Ruta C del taller, cualquier perfil)**
1. Abre **Catálogo remoto de práctica**. Primero aparece "Cargando" y luego los equipos que envía `https://eduforal.com/api/practica/v1/equipos`. Una ubicación `null` se muestra como "Ubicación sin informar".
2. Toca una tarjeta: el detalle vuelve a consultar con su id (`GET equipos/{id}`). Comprueba que el id coincida.
3. Marca "Solo disponibles" y pulsa **Buscar** (`?disponible=true`). Luego busca un texto sin coincidencias, como `zzz`: aparece "Sin resultados" (HTTP 200 con lista vacía, que no es un error).
4. Para mostrar el 404, abre en el navegador `https://eduforal.com/api/practica/v1/equipos/99999` y explica el mensaje "El registro que buscas no está en el catálogo".
5. Activa el modo avión y pulsa **Reintentar**: aparece el error de conexión. Quita el modo avión y reintenta.

**D. Flujo local (Room)**
Sigue funcionando como antes: Mi horario → Disponibilidad y reservas → entrega y devolución como CRA.

---

## 4. Ejecutar las pruebas (paso 6 de la pauta)

| Dónde | Cómo | Resultado esperado | Reporte |
|---|---|---|---|
| App: unitarias locales (91) | Clic derecho en `app/src/test/java` → **Run 'Tests in java'** o `.\gradlew.bat testDebugUnitTest` | 91 aprobadas | `app/build/reports/tests/testDebugUnitTest/index.html` |
| App: instrumentadas (27) | Celular conectado y **desbloqueado** → clic derecho en `app/src/androidTest/java` → Run, o `.\gradlew.bat connectedDebugAndroidTest` | 27 aprobadas | `app/build/reports/androidTests/connected/debug/index.html` |
| ms-equipos (10) | En IntelliJ, clic derecho en `src/test/java` → **Run 'All Tests'**, o `mvn test` | 10 aprobadas | `target/surefire-reports/` |
| ms-reservas (13) | Igual que ms-equipos | 13 aprobadas | `target/surefire-reports/` |

- Las pruebas de los microservicios **no necesitan MySQL encendido**: la base se simula con Mockito.
- Las pruebas de la app **no necesitan los microservicios**: Retrofit se simula con MockK.

Explicación para la defensa:
- **Qué se prueba:** reglas de choque de horario, validaciones de formularios, estados de equipos, mensajes de error de los servicios y bloqueo por feriados.
- **Qué se simula:** repositorios e interfaces Retrofit (MockK) y `EquipoRepository`/`EquipoClient` en Spring (Mockito).
- **Cómo:** `coEvery { ... } returns ...` define la respuesta falsa, y `coVerify(exactly = 0) { ... }` comprueba que algo **no** se llamó.

El detalle de cada prueba está en `PrestaAula/PRUEBAS_UNITARIAS.md`.

---

## 5. Generar el APK firmado (paso 7 de la pauta)

> **Antes de firmar:** si el APK se instalará en un celular, pon la IP del PC en `ApiConfig.HOST`. Con `10.0.2.2` solo funciona en el emulador.

### Opción A, asistente de Android Studio (la que se explica en la defensa)
1. **Build → Generate Signed App Bundle or APK…** → elige **APK** → **Next**.
2. **Key store path → Create new…**
   - Ruta: por ejemplo `PrestaAula/prestaaula-release.jks`.
   - **Password** del almacén (anótala).
   - **Alias:** `prestaaula`, con su password.
   - **Validity:** 25 años.
   - **Certificate:** nombre y apellido, unidad (`DSY1105`), organización (`Duoc UC`), ciudad y país `CL`.
3. **Next** → variante **release** → **Create**.
4. Android Studio avisa *"APK(s) generated successfully"* → **locate** → `app/release/app-release.apk`.
5. Para comprobar la firma desde la terminal del SDK:
   `apksigner verify --print-certs app/release/app-release.apk`
   El comando está en `%LOCALAPPDATA%\Android\Sdk\build-tools\<versión>\`.

### Opción B, por Gradle (reproducible)
1. Copia `keystore.properties.ejemplo` como `keystore.properties` y completa las claves.
2. Ejecuta `.\gradlew.bat assembleRelease`.
3. El APK queda en `app/build/outputs/apk/release/app-release.apk`, ya firmado (`signingConfigs` en `app/build.gradle.kts`).

> **Precaución:** el archivo `.jks` y sus claves **no se suben a GitHub**: ya están en `.gitignore`. Si se pierde la llave, no se pueden publicar actualizaciones de la app con la misma firma.

---

## 6. GitHub y Trello (paso 8 de la pauta)

La pauta evalúa la participación **individual**: cada uno debe tener sus propios commits.

1. Usen un repositorio con dos carpetas, `PrestaAula/` y `microservicios/`, más este documento.
2. Ramas sugeridas: `main` (estable), `develop`, `feature/microservicio-equipos`, `feature/microservicio-reservas`, `feature/retrofit-app`, `feature/pruebas`, `feature/apk-firmado`.
3. Cada funcionalidad se hace en su rama y entra a `develop` con un Pull Request. Luego `develop` pasa a `main` antes de la entrega.
4. Escriban commits con mensajes claros, por ejemplo `feat(ms-reservas): valida choque de horario`.
5. En Trello usen las columnas *Pendiente / En curso / En revisión / Listo*, una tarjeta por funcionalidad, con responsable y enlace al commit o PR.
6. Antes del primer commit revisen `.gitignore`: no deben subirse `build/`, `.gradle/`, `local.properties`, `*.jks` ni `keystore.properties`. En los microservicios tampoco debe subirse `target/`.

---

## 7. Solución de problemas

| Síntoma | Causa probable | Solución |
|---|---|---|
| "No se pudo conectar con el microservicio…" | Servicio apagado o IP incorrecta | Revisa la consola de IntelliJ, `ApiConfig.HOST`, el firewall y que ambos estén en la misma Wi-Fi |
| "El microservicio de equipos no responde" (al reservar) | `ms-equipos` apagado | Levanta `ms-equipos` antes de `ms-reservas` |
| Spring: `Communications link failure` | MySQL apagado | Start en XAMPP |
| Spring: `Port 8081 was already in use` | Ya hay una instancia corriendo | Detén la otra ejecución (■ rojo en IntelliJ) |
| App: `CLEARTEXT communication not permitted` | Falta permiso HTTP | Ya está `usesCleartextTraffic="true"` en el Manifest; reinstala la app |
| "No se pudo verificar si es feriado" | Sin internet | La reserva continúa igual; muestra el aviso como manejo de errores |
| Gradle: `Java 25 is not supported by Byte Buddy` | JDK 25 | Ya está `net.bytebuddy.experimental` en `build.gradle.kts` y en los `pom.xml` |
| Pruebas Compose fallan sin motivo | Pantalla del celular bloqueada | Desbloquea y deja la pantalla encendida |

---

## 8. Mapa de la pauta: qué mostrar y dónde está

| Paso de la defensa | Qué mostrar | Dónde |
|---|---|---|
| 1. Entorno | App corriendo, los 2 microservicios corriendo y MySQL | Secciones 2 y 3 de este documento |
| 2. MVVM | Screen → ViewModel (StateFlow) → Repository → Room/Retrofit | `ui/screens`, `viewmodel`, `repository`, `data/room`, `data/remote` |
| 2. Paquetes de los microservicios | `model` (entidad), `repository` (JPA), `service` (reglas), `controller` (endpoints), `dto`, `exception`, `client` | `microservicios/*/src/main/java/...` |
| 3. Endpoints | `GET/POST/PUT/PATCH/DELETE /api/equipos`; `GET/POST /api/reservas`, `PATCH /api/reservas/{id}/cancelar` | `EquipoController.java`, `ReservaController.java` |
| 3. Microservicio ↔ microservicio | ms-reservas consulta a ms-equipos con RestTemplate | `client/EquipoClient.java` |
| 4. RetrofitService | Interfaces `EquiposApi`, `ReservasApi`, `FeriadosApi`, `EduForalApi` y el cliente `RetrofitClient` (Retrofit + Moshi, igual que en clases) | `data/remote/` |
| 4. API vs. microservicio | Las APIs externas (Nager.Date y EduForal) son de terceros: solo se consultan (GET) y se respeta su contrato. Los microservicios son propios: ustedes definen endpoints, reglas y base de datos | `FeriadosApi.kt`, `EduForalApi.kt` vs. `EquiposApi.kt` |
| 5. Persistencia remota | Insertar, editar y eliminar desde la app, y verlo en phpMyAdmin | Sección 3A |
| 6. Pruebas | Sección 4 | `PRUEBAS_UNITARIAS.md` |
| 7. APK firmado | Sección 5 | |
| 8. GitHub/Trello | Sección 6 | |
| 9. Modificación en vivo | Practicar los ejercicios de abajo | |

### Ejercicios para practicar la modificación en vivo (IE 3.1.3, 40% de la nota)
Practiquen cada uno **sin ayuda**, cronometrando cuánto tardan.

1. **Nuevo endpoint:** `GET /api/equipos/disponibles`.
   - Método `findByEstado(EstadoEquipo estado)` en `EquipoRepository.java`.
   - Método en `EquipoService`.
   - `@GetMapping("/disponibles")` en `EquipoController`.
   - `@GET("api/equipos/disponibles")` en `EquiposApi.kt`.
   - Usarlo en el repositorio y el ViewModel.
2. **Nuevo campo** `numeroSerie` en el equipo:
   - Entidad `Equipo.java` (Hibernate agrega la columna con `ddl-auto=update`).
   - `EquipoRequest`, `EquipoDto` y `EquipoRequestDto`.
   - Campo de texto en `EquiposRemotosScreen`.
3. **Nueva regla:** no permitir reservas de más de 4 bloques seguidos, en `ReservaService.crear`, con su prueba en `ReservaServiceTest`.
4. **Nueva prueba:** en `RemotoViewModelsTest`, verificar que cancelar una reserva recarga la lista.

---

## 9. Estado de verificación (honesto)

| Componente | Estado |
|---|---|
| Pruebas de la versión del compañero (13 instrumentadas) | **Ejecutadas y aprobadas** en celular SM-S931B (reporte del 29/11) |
| 15 pruebas locales de esa versión | **Ejecutadas con Gradle** (BUILD SUCCESSFUL, 30/11) |
| Código nuevo (microservicios, Retrofit, pantallas, pruebas nuevas, fusión) | **Escrito sin poder compilarse**: el entorno donde se preparó no tenía Android SDK ni acceso a Maven. Hay que ejecutar las secciones 2 y 4 y corregir lo que aparezca |
| Versiones elegidas | Spring Boot 3.5.6, Retrofit 2.11.0 + Moshi 1.15.2 (las del taller del profesor), Kotest 6.0.4, MockK 1.14.6. Si alguna no descarga, Gradle/Maven lo dirá en el Sync |
| API de feriados | Se usa la versión v3 de Nager.Date. Se anunció que esa versión deja de funcionar el 31/01/2027; para la defensa de diciembre no afecta |
| API del profesor | Se usa `eduforal.com` (la del kit; se comprobó que responde). Los PDF mencionan `portalps.cl`: si el profesor indica esa, cambia `URL_EDUFORAL` en `ApiConfig.kt` |
