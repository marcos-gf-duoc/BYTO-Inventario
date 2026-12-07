# BYTO — Arquitectura y contrato de la API (Entrega 2 y EFT)

Confirmado por el estudiante:
- **Etapa (c)**: Navigation Compose, retardo simulado (~300 ms) e interruptor de "sin conexión".
- **Entrega 2**: Room para la persistencia local, cámara con CameraX y ML Kit, exportación CSV y vibración.
- **Mejoras posteriores**: splash (SplashScreen API + P00), login con ID y PIN verificado por el repositorio, linterna en el escáner y compartir el CSV.

## Arquitectura
- App Android: Kotlin + Jetpack Compose + MVVM, un solo módulo.
- Capas: `ui` (pantallas y ViewModels) → `data` (repositorios) → origen de datos.
- Regla central: los ViewModels solo conocen la **interfaz** `InventarioRepository`. Así se puede cambiar el origen de datos sin tocar las pantallas.
  - E2: `LocalInventarioRepository`, que guarda en Room (base de datos SQLite del teléfono). Conserva el retardo simulado de ~300 ms y el interruptor oculto de "sin conexión", para seguir mostrando P16 como si hubiera servidor.
  - `FakeInventarioRepository` (en memoria) se conserva para las pruebas unitarias.
  - Futuro: `RemoteInventarioRepository`, con llamadas HTTP al backend Spring Boot (Caso §3.4).
- Reglas de negocio puras en `domain/ReglasInventario` (cálculo de stock resultante, estado del stock y validaciones). En E2 las usan el repositorio local y la vista previa de "stock resultante". Cuando exista el backend, él será la autoridad y la app las usará solo para la vista previa.
- Sesión (usuario y ubicación activa) en memoria, en `SesionRepository`.
- Dependencias creadas a mano en `AppContainer` (sin Hilt ni Koin). `AppContainer` crea la base de datos de Room una sola vez para toda la app.
- **Recursos nativos** (cámara con linterna, archivos, compartir y vibración):
  - Viven fuera de los repositorios de inventario, en `dispositivo/`, para que la lógica no dependa de Android y siga siendo fácil de probar.
  - La pantalla pide los permisos y abre los selectores del sistema, porque estas APIs necesitan una Activity.
  - El ViewModel decide qué hacer con el resultado.
- El texto del CSV lo arma una función pura (`domain/ReporteCsv`), con pruebas unitarias. Escribirlo en el archivo elegido es tarea de `dispositivo/`.

## Estructura de paquetes
```
com.byto.inventario
├── BytoApp.kt                 (Application: crea el AppContainer)
├── MainActivity.kt
├── di/AppContainer.kt
├── domain/                    (ReglasInventario, ValidadorEan, ValidacionLogin, ValidacionReposicion, Permisos, Fechas, Regiones, ReporteCsv: lógica pura)
├── data/
│   ├── model/                 (Ubicacion, Producto, Existencia, Movimiento, Alerta, Usuario, enums)
│   ├── repository/            (InventarioRepository, SesionRepository)
│   ├── local/                 (Room: BytoDatabase, entidades, DAOs, conversores, LocalInventarioRepository)
│   └── fake/                  (FakeInventarioRepository para pruebas, DatosSinteticos para la carga inicial)
├── dispositivo/               (Vibrador, EscritorArchivos: acceso a recursos del teléfono)
└── ui/
    ├── theme/                 (colores y tipografía accesibles)
    ├── navigation/            (rutas y NavHost)
    ├── components/            (botones, tarjetas, chips de estado reutilizables)
    └── screens/               (splash, login, seleccion, inicio, inventario, detalle, buscar, escaner, movimiento,
                                alertas, reposicion, historial, ubicaciones, exportar, sinconexion,
                                administrador: P18 inicio, P19 gestión de usuarios, P20 editar cuenta,
                                cuenta: P21 registro, P22 recuperar PIN, P23 mi perfil, P24 cambiar PIN)
```

## Librerías
| Librería | Para qué | Cuándo | Estado |
|---|---|---|---|
| Jetpack Compose, Material 3, Lifecycle/ViewModel | Base del proyecto (vienen en la plantilla) | E2 | Incluidas |
| Navigation Compose | Navegar entre pantallas | E2 | Aprobada |
| Room (runtime + ktx + compiler) | Persistencia local en SQLite | E2 | Aprobada |
| KSP (plugin de Gradle) | Genera el código de Room a partir de las anotaciones | E2 | Aprobada |
| CameraX (core, camera2, lifecycle, view) | Mostrar la cámara y entregar imágenes al lector | E2 | Aprobada |
| ML Kit Barcode Scanning (modelo incluido) | Detectar códigos en las imágenes, sin conexión (la app solo acepta EAN-13) | E2 | Aprobada |
| Core SplashScreen (`androidx.core:core-splashscreen`) | Splash del sistema al abrir la app, igual en todas las versiones de Android | E2 | Aprobada |
| Retrofit + convertidor JSON | Llamar a los microservicios y a la API de feriados | EFT | Aprobada (se agrega en la fase 2) |
| MockK (pruebas) | Dobles de prueba de interfaces (repositorios) para probar ViewModels sin red ni base de datos | EFT | Incluida |
| JaCoCo (plugin de Gradle) | Reporte de cobertura de las pruebas unitarias (meta: 80 %; `./gradlew jacocoTestReport`) | EFT | Incluido |
| Robolectric + androidx.test:core (pruebas) | Simula Android en la JVM para probar Room sin emulador (guía 3) | EFT | Incluido |
| Backend: Spring Boot Web MVC, Data JPA, Validation, H2, RestClient | Microservicios, base de datos y validación de los JSON | EFT | Incluidas |
| Backend: Spring Security Crypto | Hash BCrypt de los PIN (sin el resto de Spring Security) | EFT | Incluida |

La vibración y el guardado de archivos usan APIs propias de Android (`Vibrator` y "Guardar como" del sistema) y no requieren librerías.

## Permisos de Android
| Permiso | Para qué | Tipo |
|---|---|---|
| `CAMERA` | Escáner de P17 | Se pide al usuario la primera vez que abre el escáner |
| `VIBRATE` | Vibración al leer un código | Se concede al instalar |

No se piden otros permisos. El CSV se guarda con el selector del sistema, que no necesita permiso de almacenamiento.

## Convenciones del contrato
- Base: `/api/v1`. JSON en camelCase. Enums en MAYÚSCULAS.
- Fechas: ISO-8601 en UTC, por ejemplo `2026-10-16T13:10:00Z`. La hora del movimiento la asigna el servidor, no el teléfono.
- Errores: `{ "codigo": "STOCK_INSUFICIENTE", "mensaje": "..." }`.
- Códigos HTTP: 200 OK, 201 creado, 202 aceptado, 204 sin contenido, 400 datos inválidos, 401 sin sesión válida, 403 el perfil no lo permite, 404 no existe, 409 conflicto con una regla, 503 otro microservicio no responde.
- **Autenticación (EFT):** `POST /api/v1/sesion` devuelve un token aleatorio; la app lo envía en cada petición como `Authorization: Bearer <token>`. El microservicio de inventario no guarda usuarios: valida el token con `GET /api/v1/sesion` del de usuarios y así conoce el ID, el perfil y las ubicaciones de quien llama. El operador de un movimiento sale de la sesión, nunca del cuerpo.

## Backend (EFT)
Dos microservicios Spring Boot 4.2 (Java 21), cada uno con su propia base H2 en archivo (`datos/`, ignorada por git):

| Microservicio | Carpeta | Puerto | Responsabilidad |
|---|---|---|---|
| Usuarios | `backend/usuarios` | 8081 | Cuentas, PIN (hash BCrypt), sesiones, registro, recuperación, perfil y administración |
| Inventario | `backend/inventario` | 8082 | Ubicaciones, catálogo, existencias, movimientos, alertas y tablero |

Capas de cada uno: `controlador` (rutas HTTP) → `servicio` (reglas y permisos) → `repositorio` (Spring Data JPA) → `modelo` (entidades = tablas). Los errores son una jerarquía (`ErrorNegocio` y sus subclases), que `ManejadorErrores` convierte en el JSON de error.

Cómo llega la app al backend: **Android 17 bloquea que las apps se conecten a la red local** (`10.0.2.2`, `192.168.x.x`) sin un permiso especial. Por eso la app usa `http://127.0.0.1:8081` y `:8082` (el propio dispositivo) y `adb reverse` lleva esos puertos al computador. La tarea de Gradle `redirigirPuertosBackend` ejecuta `adb reverse` antes de cada compilación (también con "Run" de Android Studio); funciona igual en el emulador y en un teléfono conectado por USB. Las direcciones quedan en `BuildConfig` (`URL_USUARIOS`, `URL_INVENTARIO`) y se pueden cambiar con `byto.backend.host` en `local.properties`.

### Capas de datos en la app (EFT)
- `RemoteInventarioRepository` (`data/remote/`): Retrofit + Gson. Convierte los DTO en modelos y los errores en excepciones: sin red o 503 → `SinConexionException`; respuesta de error → `ReglaNegocioException` con el `codigo` del backend.
- `LocalInventarioRepository` (`data/local/`, Room): **copia local** de lo último que llegó del backend. Empieza vacía (sin `DatosSinteticos`) y se borra al iniciar y al cerrar sesión.
- `InventarioConCopiaLocal` (`data/repository/`): el que reciben los ViewModels. Lecturas: backend primero y copia en Room; sin conexión, la copia con el aviso "Sin conexión: mostrando los datos guardados". Escrituras: solo con conexión. También es el interruptor oculto de la demo (`SimuladorConexion`).
- `RemoteCuentasRepository` (`data/remote/`): cuentas de usuario del Administrador (`CuentasRepository`), sin copia local. Comparte con el repositorio de inventario la traducción de errores (`TraductorErrores`).
- `RemoteFeriadosRepository` (`data/remote/`): API externa de feriados (`FeriadosRepository`), con cliente HTTP propio sin token y respaldo en la tabla `feriados` de Room.
- `TokenSesion`: el token, solo en memoria. Un interceptor de OkHttp lo agrega como `Authorization: Bearer …` a las peticiones de los microservicios propios (nunca a la API externa).

## Endpoints

### Microservicio de usuarios (8081)
| Método y ruta | Para qué | Quién |
|---|---|---|
| `POST /api/v1/sesion` | Iniciar sesión `{ "usuarioId", "pin" }` → `{ "token", "usuario" }` | Todos |
| `GET /api/v1/sesion` | Dueño del token (lo usa también el microservicio de inventario) | Con sesión |
| `DELETE /api/v1/sesion` | Cerrar sesión | Con sesión |
| `POST /api/v1/usuarios/registro` | Registro `{ "perfil", "etiqueta", "pin", "pinConfirmacion" }` → cuenta PENDIENTE con su ID | Sin sesión |
| `POST /api/v1/usuarios/recuperacion` | Pedir un PIN temporal `{ "usuarioId" }` (202 siempre) | Sin sesión |
| `GET /api/v1/perfil` | Ver el perfil propio | Con sesión |
| `PUT /api/v1/perfil` | Cambiar la etiqueta `{ "etiqueta" }` | Con sesión |
| `PUT /api/v1/perfil/pin` | Cambiar el PIN `{ "pinActual", "pinNuevo", "pinConfirmacion" }` | Con sesión |
| `GET /api/v1/usuarios/operadores` | IDs de operadores activos (filtro del historial) | Encargado, Gerente |
| `GET /api/v1/usuarios?estado=&solicitudesPin=` | Listar cuentas (por estado, o las que pidieron PIN) | Administrador |
| `GET /api/v1/usuarios/{id}` | Ver una cuenta | Administrador |
| `PUT /api/v1/usuarios/{id}` | Aprobar, desactivar o reactivar y asignar ubicaciones `{ "estado", "ubicacionesIds", "ubicacionesConsultaIds" }` | Administrador |
| `DELETE /api/v1/usuarios/{id}` | Rechazar (borrar) una solicitud pendiente | Administrador |
| `POST /api/v1/usuarios/{id}/pin-temporal` | Generar un PIN temporal (se muestra una vez) | Administrador |

### Microservicio de inventario (8082)
| # | Método y ruta | Para qué | Quién |
|---|---|---|---|
| 2 | `GET /api/v1/ubicaciones` | Ubicaciones del usuario (todas para Gerente y Administrador) | Con sesión |
| 3 | `PATCH /api/v1/ubicaciones/{id}` | Activar o desactivar `{ "activa": false }` | **Administrador** |
| 4 | `GET /api/v1/ubicaciones/{id}/existencias?q=&estado=` | Inventario con búsqueda (sin tildes) y filtro de estado | Operador, Encargado, Gerente (sus ubicaciones) |
| 5 | `GET /api/v1/ubicaciones/{id}/existencias/{codigoInterno}` | Detalle de un producto en esa ubicación | Ídem |
| 6 | `GET /api/v1/productos/ean/{ean}` | Producto por código de barras (404 si no existe) | Con sesión |
| — | `GET /api/v1/productos` | Catálogo completo (nombres para historial y reportes) | Con sesión |
| 7 | `POST /api/v1/movimientos` | Registrar entrada, salida, ajuste o conteo | Operador (sus tiendas activas) |
| 8 | `GET /api/v1/movimientos?ubicacionId=&usuarioId=&tipo=&desde=&hasta=` | Historial | Gerente todo; Encargado sus ubicaciones; Operador los propios |
| 9 | `GET /api/v1/alertas?ubicacionId=&tipo=&estado=` | Alertas | Operador, Encargado, Gerente (sus ubicaciones) |
| 10 | `POST /api/v1/alertas/reposicion` | Declarar reposición `{ "ubicacionId", "codigoInterno", "observacion" }` | Encargado (tiendas que abastece) |
| 11 | `PATCH /api/v1/alertas/{id}` | Marcar descalce revisado `{ "estado": "REVISADA" }` | Encargado, Gerente |
| 12 | `GET /api/v1/tablero` | Totales por ubicación y alertas abiertas | Gerente |

### API externa
| Método y ruta | Para qué |
|---|---|
| `GET https://date.nager.at/api/v3/PublicHolidays/{año}/CL` | Feriados de Chile (Nager.Date, pública, sin clave): tarjeta "Próximo feriado" del Encargado y el Gerente |

## Ejemplo: registrar un conteo
Petición `POST /api/v1/movimientos`
```json
{
  "tipo": "CONTEO",
  "ubicacionId": "T-ST-2",
  "codigoInterno": "RM-02",
  "cantidad": 6,
  "motivo": null,
  "observacion": "Conteo de sección mujer"
}
```
Respuesta `201 Created`
```json
{
  "movimiento": {
    "id": "MOV-0003",
    "tipo": "CONTEO",
    "ubicacionId": "T-ST-2",
    "codigoInterno": "RM-02",
    "cantidad": 6,
    "stockAntes": 10,
    "stockDespues": 6,
    "fechaUtc": "2026-10-17T12:30:00Z",
    "operadorId": "OP-001",
    "observacion": "Conteo de sección mujer"
  },
  "alertasGeneradas": [
    { "id": "ALE-0002", "tipo": "DESCALCE", "diferencia": -4, "estado": "ABIERTA" },
    { "id": "ALE-0003", "tipo": "STOCK_BAJO", "nivel": "BAJO", "estado": "ABIERTA" }
  ]
}
```

## Interfaz `InventarioRepository` (Kotlin)
Una función `suspend` por endpoint; el número es el del endpoint. `Usuario` no incluye el PIN: solo `autenticar` lo recibe. La implementan `LocalInventarioRepository` (E2, Room) y `FakeInventarioRepository` (pruebas). En el futuro la implementará también `RemoteInventarioRepository`. Código en `data/repository/InventarioRepository.kt`.

```kotlin
interface InventarioRepository {
    suspend fun obtenerUsuariosDemo(): List<Usuario>                                    // 1
    suspend fun obtenerUbicaciones(usuarioId: String): List<Ubicacion>                  // 2
    suspend fun cambiarEstadoUbicacion(ubicacionId: String, activa: Boolean): Ubicacion // 3
    suspend fun obtenerExistencias(                                                      // 4
        ubicacionId: String, busqueda: String? = null, estado: EstadoStock? = null
    ): List<ExistenciaDetalle>
    suspend fun obtenerExistencia(ubicacionId: String, codigoInterno: String): ExistenciaDetalle // 5
    suspend fun buscarProductoPorEan(ean: String): Producto?                             // 6 (null = no existe)
    suspend fun registrarMovimiento(nuevo: NuevoMovimiento): ResultadoMovimiento         // 7
    suspend fun obtenerMovimientos(filtro: FiltroMovimientos = FiltroMovimientos()): List<Movimiento> // 8
    suspend fun obtenerAlertas(                                                          // 9
        ubicacionId: String? = null, tipo: TipoAlerta? = null, estado: EstadoAlerta? = null
    ): List<Alerta>
    suspend fun declararReposicion(                                                      // 10
        ubicacionId: String, codigoInterno: String, declaradaPor: String,
        observacion: String? = null                                                      // nuevo en E2 (mockup P12)
    ): Alerta
    suspend fun marcarDescalceRevisado(alertaId: String): Alerta                         // 11
    suspend fun obtenerTablero(): Tablero                                                // 12
    suspend fun autenticar(usuarioId: String, pin: String): Usuario                      // 13
}
```

Tipos de apoyo (en `data/model/`):
- `ExistenciaDetalle(existencia, producto, estado)`: fila del inventario con su producto y estado calculado.
- `NuevoMovimiento(tipo, ubicacionId, codigoInterno, cantidad, operadorId, motivo?, observacion?)`: cuerpo del POST. `operadorId` lo pone la app desde la sesión mientras no haya servidor; con el backend, el servidor lo obtendrá de la sesión o el token.
- `ResultadoMovimiento(movimiento, alertasGeneradas)`: respuesta del POST.
- `Alerta` suma en E2 el campo `observacion?`, que solo usa REPOSICION (máx. 200 caracteres).
- `FiltroMovimientos(ubicacionId?, usuarioId?, tipo?, desde?, hasta?)`: filtros del historial (`null` = sin filtrar; fechas inclusivas).
- `Tablero(resumenes, totalAlertasAbiertas)` y `ResumenUbicacion(ubicacion, totalUnidades, productosNormal, productosBajo, productosCritico, productosSinStock, alertasAbiertas)`.

### Errores
- `SinConexionException`: no hay comunicación con el servidor (en E2 la lanza el interruptor oculto del repositorio local).
- `ReglaNegocioException(codigo, mensaje)`: equivale al JSON de error. Códigos usados:

| Código | HTTP | Cuándo |
|---|---|---|
| `NO_ENCONTRADO` | 404 | Usuario, ubicación, existencia o alerta inexistente |
| `PIN_INCORRECTO` | 401 | El PIN no corresponde al usuario (login) |
| `CANTIDAD_INVALIDA` | 400 | Cantidad fuera de lo permitido para el tipo de movimiento |
| `STOCK_INSUFICIENTE` | 409 | Salida mayor que el stock actual |
| `MOTIVO_OBLIGATORIO` | 400 | Ajuste sin motivo |
| `STOCK_NEGATIVO` | 409 | Ajuste que deja el stock bajo 0 |
| `OBSERVACION_MUY_LARGA` | 400 | Observación de más de 200 caracteres |
| `UBICACION_INACTIVA` | 409 | Movimiento en una ubicación deshabilitada |
| `UBICACION_SIN_STOCK` | 409 | Movimiento en Casa Matriz |
| `UBICACION_NO_ES_TIENDA` | 400 | Reposición declarada fuera de una tienda |
| `REPOSICION_YA_ABIERTA` | 409 | Ya existe una reposición abierta de ese producto en esa tienda |
| `ALERTA_NO_REVISABLE` | 409 | Se intenta revisar algo que no es un descalce abierto |
| `DATOS_INVALIDOS` | 400 | Falta un campo obligatorio o tiene mal formato (backend) |
| `SIN_SESION`, `SESION_INVALIDA`, `SESION_EXPIRADA` | 401 | Falta el token, no existe o venció (12 horas) |
| `SIN_PERMISO` | 403 | El perfil o las ubicaciones del usuario no permiten la acción |
| `CUENTA_PENDIENTE`, `CUENTA_INACTIVA` | 403 | Login de una cuenta sin aprobar o desactivada |
| `PERFIL_NO_PERMITIDO`, `PIN_NO_COINCIDE`, `PIN_REPETIDO`, `PIN_DEBIL` | 400 | Registro o cambio de PIN inválido (`PIN_DEBIL`: dígitos iguales o seguidos) |
| `UBICACIONES_OBLIGATORIAS`, `UBICACION_INVALIDA` | 400 | El Administrador aprueba sin ubicaciones o con una que no corresponde al perfil |
| `USUARIO_PROTEGIDO`, `SOLO_PENDIENTES`, `CUENTA_NO_ACTIVA` | 409 | Reglas de administración de cuentas |
| `RANGO_FECHAS_INVALIDO` | 400 | "Desde" posterior a "Hasta" en el historial |
| `USUARIOS_NO_DISPONIBLE` | 503 | El microservicio de inventario no logra hablar con el de usuarios |

### Efectos de `registrarMovimiento` sobre las alertas
1. Conteo con diferencia → abre un `DESCALCE` con `diferencia = contado − sistema`.
2. Stock resultante < 10 → abre un `STOCK_BAJO` si no hay uno abierto; si ya hay uno, solo actualiza su `nivel`. Stock ≥ 10 → cierra el abierto.
3. Entrada → cierra la `REPOSICION` abierta de ese producto en esa ubicación.
