# BYTO Inventario

App móvil de gestión de inventario multitienda para Android, con **backend propio de dos microservicios Spring Boot**. Proyecto académico de la asignatura **DSY1105 — Desarrollo de Aplicaciones Móviles** · Duoc UC, Escuela de Informática y Telecomunicaciones.

**Examen Final Transversal (EFT).** Todos los datos son ficticios: no hay nombres, RUT, correos ni marcas reales.

| | |
|---|---|
| **APK firmado** | [`release/BYTO-v2.1-release.apk`](release/BYTO-v2.1-release.apk) (versión 2.1) |
| **Almacén de firma (.jks)** | [`keystore/byto-release.jks`](keystore/byto-release.jks) — ver [Firma del APK](#firma-del-apk) |
| **Pruebas unitarias** | 258 en la app (cobertura **93,1 %** de líneas) + 65 en el backend |
| **Documentación técnica** | [`docs/decisiones_ET.md`](docs/decisiones_ET.md) · [`docs/arquitectura_API.md`](docs/arquitectura_API.md) · [`docs/plan_ET.md`](docs/plan_ET.md) |

---

## Equipo

| Integrante | Rol principal |
|---|---|
| Marcos Godoy | Backend: microservicios Spring Boot, base de datos y seguridad (sesiones, BCrypt, permisos por rol); integración de la app con Retrofit; firma del APK |
| Caden Nieto | App móvil: pantallas en Jetpack Compose, formularios con validación por campo, animaciones y accesibilidad; API externa de feriados; pruebas unitarias |

Ambos integrantes participaron en el diseño, la planificación (Trello) y la revisión del código.

**Docente:** Freddy Campos · **Sede:** Padre Alonso de Ovalle · **Asignatura:** DSY1105 — Desarrollo de Aplicaciones Móviles · **Institución:** Duoc UC

---

## Descripción

BYTO es una red ficticia de 9 tiendas y 3 bodegas regionales (Santiago, La Serena y Concepción). La app reemplaza el registro en planillas: cada persona consulta y registra el stock desde su celular, la app genera alertas automáticas (stock bajo, descalces de conteo, reposiciones) y el Gerente audita y exporta reportes.

**Necesidad que resuelve:** el stock se registraba a mano y tarde, sin trazabilidad de quién movió qué. Con BYTO cada movimiento queda registrado con su operador (ID anonimizado), hora y efecto en el stock, y las alertas avisan antes de quedar sin producto.

---

## Funcionalidades

### Cuatro roles con privilegios diferenciados
| Rol | Qué puede hacer |
|---|---|
| **Operador** | Elegir su tienda, buscar o escanear productos, registrar entradas, salidas, ajustes y conteos, ver alertas y su propio historial |
| **Encargado de bodega** | Consultar su bodega y las tiendas que abastece, revisar descalces, declarar reposiciones, ver el historial de sus ubicaciones y exportar |
| **Gerente** (negocio) | Tablero global, alertas e historial de todas las ubicaciones, revisar descalces y exportar reportes |
| **Administrador** (sistema) | Aprobar o rechazar registros, asignar ubicaciones, desactivar cuentas, generar PIN temporales y activar o desactivar ubicaciones. No ve stock |

Los permisos se revisan en la app (para mostrar u ocultar acciones) **y en el backend**, que es la autoridad: responde 403 si el rol no corresponde.

### Cuenta de usuario
- **Inicio de sesión** con ID anonimizado (por ejemplo `OP-001`) y PIN de 6 dígitos.
- **Registro de usuarios:** la cuenta queda pendiente hasta que el Administrador la aprueba.
- **Recuperación de contraseña (PIN):** el Administrador entrega un PIN temporal y la app obliga a cambiarlo al ingresar.
- **Modificación de perfil:** cambiar la descripción visible y el PIN.
- Se rechazan los PIN débiles (dígitos iguales o seguidos) y los PIN se guardan con hash **BCrypt**.

### Inventario
Inventario por ubicación con búsqueda y filtros · detalle de producto · búsqueda por código EAN-13 manual o con cámara · registro de movimientos con stock resultante en vivo · alertas automáticas · reposiciones · historial de auditoría con filtros · tablero del Gerente · exportación a CSV.

### Requisitos técnicos del EFT
| Requisito | Cómo se cumple |
|---|---|
| Backend propio con microservicios | `backend/usuarios` (8081) y `backend/inventario` (8082), Spring Boot 4.2 + Java 21 + H2 |
| CRUD desde la interfaz | Crear (registro, movimientos, reposiciones), leer (inventario, alertas, historial, cuentas), actualizar (aprobar, perfil, PIN, ubicaciones, descalces) y eliminar (rechazar una solicitud) |
| Almacenamiento local y externo | Backend = fuente de verdad compartida. Room = copia local para consultar **sin conexión** (aviso "mostrando los datos guardados") y respaldo de los feriados |
| API externa (Retrofit) | Feriados de Chile ([Nager.Date](https://date.nager.at)): tarjeta "Próximo feriado" para planificar reposiciones |
| Recursos nativos | Cámara con linterna (escáner EAN-13 con CameraX + ML Kit), guardado de archivos (CSV), compartir con otras apps y vibración |
| POO | Herencia y polimorfismo en las reglas de movimiento (`ReglaMovimiento` y subclases) y en los errores (`ErrorByto`, `ErrorNegocio` y subclases) |
| Formularios validados | Error por campo con ícono y texto en todos los formularios; reglas en `domain/` (app) y en los servicios (backend) |
| Animaciones | Transiciones entre pantallas, mensajes de error, listas, stock resultante, confirmaciones, tarjetas y avisos |
| Pruebas unitarias ≥ 80 % | 93,1 % de líneas con JUnit, MockK, kotlinx-coroutines-test y Robolectric (JaCoCo) |
| APK firmado | `release/BYTO-v2.1-release.apk`, firmado con `keystore/byto-release.jks` |

---

## Capturas de pantalla

Tomadas en el emulador con los datos de demostración; están en [`docs/capturas/`](docs/capturas/).

| Pantalla | Capturas |
|---|---|
| P00 Splash | [Splash del sistema](docs/capturas/P00_splash_sistema.png) · [Pantalla de carga](docs/capturas/P00_splash_carga.png) |
| P01 Login | [ID y PIN](docs/capturas/P01_login.png) · [Error de validación](docs/capturas/P01_login_error_validacion.png) · [Cuenta pendiente](docs/capturas/P01_login_cuenta_pendiente.png) |
| P04 Inicio Encargado | [Próximo feriado (API externa)](docs/capturas/P04_inicio_encargado_feriado.png) · [Feriado guardado, sin internet](docs/capturas/P04_feriado_dato_guardado.png) |
| P06 Inventario | [Sin conexión con el backend: copia local](docs/capturas/P06_inventario_sin_conexion_copia_local.png) |
| P08 Buscar por código | [Resultado](docs/capturas/P08_buscar_resultado.png) · [Error de validación](docs/capturas/P08_buscar_error_validacion.png) |
| P09 Registrar movimiento | [Stock resultante](docs/capturas/P09_registrar_stock_resultante.png) · [Error de validación](docs/capturas/P09_registrar_error_validacion.png) |
| P11 Alertas | [Alertas abiertas](docs/capturas/P11_alertas.png) |
| P12 Declarar reposición | [Campos obligatorios](docs/capturas/P12_reposicion_campos_obligatorios.png) · [Reposición ya abierta](docs/capturas/P12_reposicion_ya_abierta.png) |
| P13 Historial | [Movimientos](docs/capturas/P13_historial.png) · [Error de rango de fechas](docs/capturas/P13_historial_error_rango.png) |
| P14 Ubicaciones | [Listado](docs/capturas/P14_ubicaciones.png) · [Confirmar desactivación](docs/capturas/P14_ubicaciones_confirmar.png) |
| P15 Exportar reporte | [Formulario](docs/capturas/P15_exportar.png) · [Error de validación](docs/capturas/P15_exportar_error_validacion.png) · [Compartir](docs/capturas/P15_exportar_compartir.png) |
| P17 Escanear código | [Sin permiso de cámara](docs/capturas/P17_escaner_sin_permiso.png) · [Vista de la cámara](docs/capturas/P17_escaner_camara_emulador.png) |
| P18 Inicio Administrador | [Resumen de cuentas](docs/capturas/P18_inicio_administrador.png) |
| P20 Editar cuenta | [Aprobar sin tiendas: error del campo](docs/capturas/P20_editar_cuenta_error_validacion.png) |
| P21 Crear cuenta | [ID asignado](docs/capturas/P21_registro_id_asignado.png) |
| P23 Mi perfil | [Datos y descripción](docs/capturas/P23_mi_perfil.png) |
| P24 Cambiar PIN | [Cambio obligatorio del PIN temporal](docs/capturas/P24_cambio_pin_obligatorio.png) |

---

## Arquitectura

```
App Android (Kotlin + Compose, MVVM)
   Pantalla (Composable) ──eventos──▶ ViewModel (StateFlow) ──▶ Repositorio (interfaz)
                                                                  │
                     ┌────────────────────────────────────────────┼──────────────────────┐
                     ▼                                            ▼                      ▼
     InventarioConCopiaLocal                         RemoteCuentasRepository   RemoteFeriadosRepository
     ├─ RemoteInventarioRepository ─Retrofit─┐       (Retrofit)                (Retrofit, sin token)
     └─ Room (copia local)                   │              │                          │
                                             ▼              ▼                          ▼
                        Microservicio inventario ◀──valida token── Microservicio usuarios     API Nager.Date
                        :8082 · H2                                 :8081 · H2                  (externa, HTTPS)
```

- **App:** MVVM por capas. Los Composables solo dibujan y envían eventos; cada ViewModel expone su estado con `StateFlow`; las reglas puras viven en `domain/`; los ViewModels solo conocen interfaces de repositorio.
- **Backend:** cada microservicio tiene sus capas `controlador → servicio → repositorio (Spring Data JPA) → modelo (entidades)` y su propia base de datos. El de inventario no guarda usuarios: valida cada token preguntándole al de usuarios.
- Detalle completo en [`docs/arquitectura_API.md`](docs/arquitectura_API.md).

### Estructura del repositorio
```
app/src/main/java/com/byto/inventario
├── di/            AppContainer y FabricaViewModels (dependencias creadas a mano)
├── domain/        Reglas puras: ReglaMovimiento, ReglasInventario, ValidadorEan, Permisos,
│                  validaciones de formularios, Feriados, ReporteCsv…
├── data/
│   ├── model/       Modelos de la app
│   ├── repository/  Interfaces, InventarioConCopiaLocal, jerarquía de errores (ErrorByto)
│   ├── remote/      Retrofit: ApiUsuarios, ApiInventario, ApiFeriados, DTO y repositorios remotos
│   ├── local/       Room: base de datos, entidades, DAOs y copia local
│   └── fake/        Datos de demostración y repositorio en memoria (pruebas)
├── dispositivo/   Vibrador, EscritorArchivos
└── ui/            theme, navigation, components y screens/<pantalla> (Pantalla + ViewModel)
backend/
├── usuarios/      com.byto.ms.usuarios: modelo, repositorio, servicio, controlador, excepcion, dto, config
└── inventario/    com.byto.ms.inventario: ídem + regla (ReglaMovimiento) y seguridad (Permisos, ClienteUsuarios)
release/           APK firmado y backend empaquetado (release/backend/*.jar)
keystore/          Almacén de firma (.jks)
iniciar_demo.cmd   Prepara la demostración: backend, comunicación entre servicios y adb reverse
empaquetar_backend.cmd  Regenera los .jar del backend (corre antes sus pruebas)
docs/              Decisiones, arquitectura, plan, capturas y anexos
```

---

## Endpoints

### Propios — microservicio de usuarios (`http://localhost:8081`)
| Método y ruta | Para qué | Quién |
|---|---|---|
| `POST /api/v1/sesion` | Iniciar sesión → token + usuario | Todos |
| `GET /api/v1/sesion` | Dueño del token (también lo usa el microservicio de inventario) | Con sesión |
| `DELETE /api/v1/sesion` | Cerrar sesión | Con sesión |
| `POST /api/v1/usuarios/registro` | Registrarse (queda pendiente) | Sin sesión |
| `POST /api/v1/usuarios/recuperacion` | Pedir un PIN temporal | Sin sesión |
| `GET` / `PUT /api/v1/perfil` | Ver y editar la descripción propia | Con sesión |
| `PUT /api/v1/perfil/pin` | Cambiar el PIN | Con sesión |
| `GET /api/v1/usuarios/operadores` | Operadores activos (filtro del historial) | Encargado, Gerente |
| `GET /api/v1/usuarios?estado=&solicitudesPin=` | Listar cuentas | Administrador |
| `GET` / `PUT` / `DELETE /api/v1/usuarios/{id}` | Ver, aprobar/desactivar/asignar ubicaciones, rechazar solicitud | Administrador |
| `POST /api/v1/usuarios/{id}/pin-temporal` | Generar PIN temporal | Administrador |

### Propios — microservicio de inventario (`http://localhost:8082`)
| Método y ruta | Para qué | Quién |
|---|---|---|
| `GET /api/v1/ubicaciones` | Ubicaciones del usuario | Con sesión |
| `PATCH /api/v1/ubicaciones/{id}` | Activar o desactivar | Administrador |
| `GET /api/v1/ubicaciones/{id}/existencias?q=&estado=` | Inventario con búsqueda y filtro | Operador, Encargado, Gerente |
| `GET /api/v1/ubicaciones/{id}/existencias/{codigo}` | Detalle de un producto | Ídem |
| `GET /api/v1/productos` · `GET /api/v1/productos/ean/{ean}` | Catálogo · producto por código de barras | Con sesión |
| `POST /api/v1/movimientos` | Registrar entrada, salida, ajuste o conteo | Operador |
| `GET /api/v1/movimientos?ubicacionId=&usuarioId=&tipo=&desde=&hasta=` | Historial de auditoría | Según el rol |
| `GET /api/v1/alertas?ubicacionId=&tipo=&estado=` | Alertas | Operador, Encargado, Gerente |
| `POST /api/v1/alertas/reposicion` | Declarar reposición | Encargado |
| `PATCH /api/v1/alertas/{id}` | Marcar descalce revisado | Encargado, Gerente |
| `GET /api/v1/tablero` | Resumen global | Gerente |

Errores en todos los endpoints: `{ "codigo": "STOCK_INSUFICIENTE", "mensaje": "…" }` (lista de códigos en [`docs/arquitectura_API.md`](docs/arquitectura_API.md)).

### Externo
| Método y ruta | Para qué |
|---|---|
| `GET https://date.nager.at/api/v3/PublicHolidays/{año}/CL` | Feriados nacionales de Chile (pública, sin clave) |

---

## Cómo ejecutar el proyecto

### Requisitos
- **Android Studio** reciente (compatible con Android Gradle Plugin 9.4) y un emulador o teléfono con **Android 8.0 (API 26)** o superior.
- **Java 21** (JDK) para el backend. El wrapper de Maven (`mvnw`) descarga Maven solo; la primera vez necesita internet. **Sin internet**, el backend se ejecuta desde los `.jar` de `release/backend/`, que solo necesitan Java.

### 1. Clonar
```bash
git clone https://github.com/marcos-gf-duoc/BYTO-Inventario.git
```

### 2. Encender el backend y conectar el teléfono

**Forma rápida (Windows):** con el teléfono conectado por USB (depuración USB activa), hacer doble clic en **`iniciar_demo.cmd`** en la raíz del proyecto. El script:
1. revisa que haya Java 21 o superior;
2. enciende `usuarios` (8081) e `inventario` (8082), cada uno en su ventana, y espera a que respondan (si ya estaban encendidos, no los repite). **Con internet** los enciende desde el código fuente (`mvnw`), así reflejan cualquier cambio; **sin internet**, desde los `.jar` de `release/backend/`. Para elegir el modo: `.\iniciar_demo.cmd fuente` o `.\iniciar_demo.cmd jar`;
3. comprueba que inventario se comunica con usuarios;
4. redirige los puertos 8081 y 8082 en cada teléfono o emulador conectado (`adb reverse`) y comprueba que quedaron activos.

Cada paso imprime `[OK]` o `[ERROR]` con lo que hay que revisar. Las ventanas de los microservicios deben quedar abiertas durante la demostración.

**Backend empaquetado:** `release/backend/usuarios.jar` e `inventario.jar` son los microservicios con todas sus dependencias. Se ejecutan con `java -jar` desde la carpeta de cada microservicio (ahí crean su base H2). Después de cambiar el código del backend, regenerarlos con **`empaquetar_backend.cmd`** (corre antes las pruebas) y hacer commit.

**Forma manual:** en dos terminales (primero usuarios, después inventario):
```bash
cd backend/usuarios
mvnw.cmd spring-boot:run        # Windows  (./mvnw spring-boot:run en macOS/Linux) → puerto 8081

cd backend/inventario
mvnw.cmd spring-boot:run        # → puerto 8082
```
También se pueden abrir en IntelliJ IDEA y ejecutar `UsuariosApplication` e `InventarioApplication` con Java 21. En el primer arranque cada servicio crea su base H2 en `datos/` con los datos de demostración.

- Ver las tablas: `http://localhost:8081/h2-console` y `http://localhost:8082/h2-console` (JDBC URL `jdbc:h2:file:./datos/usuarios` o `jdbc:h2:file:./datos/inventario`, usuario `sa`, sin contraseña).
- Volver a los datos iniciales: detener el servicio y borrar su carpeta `datos/`.

### 3. Ejecutar la app
1. Abrir la carpeta del proyecto en Android Studio y esperar la sincronización de Gradle.
2. Encender el emulador (o conectar el teléfono por USB) y presionar **Run › Run 'app'**.

**Conexión app ↔ backend:** Android 17 impide que las apps se conecten a la red local sin un permiso especial, así que la app usa `127.0.0.1:8081/8082` y **`adb reverse`** lleva esos puertos al computador. La tarea de Gradle `redirigirPuertosBackend` lo hace sola en cada compilación, en cada dispositivo conectado, y avisa (`BYTO: …`) si un microservicio no está encendido o un puerto no quedó redirigido. Si se instala el APK por otro medio, ejecutar `iniciar_demo.cmd` o, a mano:
```bash
adb reverse tcp:8081 tcp:8081
adb reverse tcp:8082 tcp:8082
```

### 4. Usuarios de demostración
| ID | Perfil | Ubicaciones |
|---|---|---|
| OP-001 | Operador | T-ST-1, T-ST-2, T-ST-3 |
| OP-002 | Operador | T-LS-1, T-LS-2, T-LS-3 |
| EB-001 | Encargado de bodega | B-ST-1 y consulta de T-ST-1 a T-ST-3 |
| GE-001 | Gerente | Todas |
| AD-001 | Administrador | — (no opera inventario) |
| OP-003 | Operador **pendiente de aprobación** | — (para demostrar el flujo del Administrador) |

Los PIN son ficticios y **no se publican aquí**: se escriben solo en la carga inicial del backend (`DatosIniciales.java`), se guardan como hash BCrypt y están en la guía de demostración.

### Lista de revisión en un computador nuevo (por ejemplo, el del instituto)
Síntoma típico: el login funciona y después aparece **"Sin conexión"**. Significa que la app llegó a usuarios (8081) pero no a inventario (8082). P16 muestra cuál servicio no respondió.

- [ ] Java 21 o superior (`java -version`; si existe `JAVA_HOME`, debe apuntar a ese JDK).
- [ ] Los puertos 8081 y 8082 libres. Internet no es obligatorio: sin él, el script usa los `.jar` (para una modificación en vivo del backend, usar el modo fuente o regenerar los `.jar`).
- [ ] Los **dos** microservicios encendidos y sus ventanas abiertas.
- [ ] Teléfono conectado por USB, con la depuración USB **autorizada** en su pantalla.
- [ ] **Un solo dispositivo** o, si hay varios, ejecutar `iniciar_demo.cmd`, que redirige los puertos en todos.
- [ ] Puertos redirigidos: `adb reverse --list` muestra `tcp:8081` y `tcp:8082`. Se pierden al desconectar el cable o reiniciar adb: volver a ejecutar `iniciar_demo.cmd`.
- [ ] En Android Studio, al compilar, revisar los mensajes que empiezan con `BYTO:` (avisan si falta un microservicio o un puerto).

### Otras demostraciones
- **Escáner (P17):** abrir `docs/anexos/codigos_prueba_EAN13.html` en el navegador y escanear un código desde *Buscar por código › Escanear con cámara* (en el emulador, cámara trasera = *Webcam0*).
- **Sin conexión:** apagar el microservicio de inventario: las pantallas muestran la copia local con un aviso. O mantener presionado el título "BYTO" en el login (interruptor de demostración).
- **API externa sin internet:** la tarjeta de feriados muestra el último dato guardado.

---

## Pruebas

```bash
gradlew testDebugUnitTest            # 258 pruebas unitarias de la app (JVM, segundos)
gradlew jacocoTestReport             # pruebas + reporte de cobertura
gradlew connectedDebugAndroidTest    # 11 pruebas instrumentadas (con un emulador encendido)
cd backend/usuarios   && mvnw.cmd test   # 36 pruebas del microservicio de usuarios
cd backend/inventario && mvnw.cmd test   # 29 pruebas del microservicio de inventario
```
- Reporte de cobertura: `app/build/reports/jacoco/jacocoTestReport/html/index.html` — **93,1 % de líneas y 76,2 % de ramas** de la lógica (ViewModels, repositorios y `domain/`; se excluyen las funciones que solo dibujan).
- Herramientas: JUnit 4, **MockK** (dobles de los repositorios), kotlinx-coroutines-test y **Robolectric** (Room en la JVM). En el backend: JUnit 5, Mockito y MockMvc.
- Desde Android Studio: clic derecho sobre `app/src/test` › **Run 'Tests in…' with Coverage**.

---

## Firma del APK

| Pieza | Ubicación |
|---|---|
| APK firmado | `release/BYTO-v2.1-release.apk` |
| Almacén de firma | `keystore/byto-release.jks` (PKCS12, alias `byto`, RSA 4096) |
| Configuración | `signingConfigs` en `app/build.gradle.kts` y reglas de R8 en `app/src/main/keepRules/rules.keep` |
| Contraseñas | `keystore.properties` en la raíz — **no se sube** (plantilla: `keystore.properties.ejemplo`) |

Para generarlo: copiar `keystore.properties.ejemplo` como `keystore.properties`, completar las contraseñas y ejecutar `gradlew assembleRelease`. Verificar con `apksigner verify --print-certs app/build/outputs/apk/release/app-release.apk`. Paso a paso y problemas resueltos en [`docs/decisiones_ET.md`](docs/decisiones_ET.md#apk-firmado-fase-8).

> El `.jks` se incluye solo porque la pauta lo exige y es exclusivo de este MVP académico. En un proyecto real nunca se publicaría.

---

## Trabajo colaborativo

- **GitHub:** historial con commits técnicos de ambos integrantes; el EFT se desarrolló en la rama `eft` y se integra a `main` mediante pull request. Commits por persona: `git shortlog -sn --all`.
- **Trello:** tablero con las tareas repartidas por fase — [App Inventario Multitienda DSY1105](https://trello.com/b/iwxFG3TX/app-inventario-multitienda-dsy1105).
- **Plan de trabajo:** [`docs/plan_ET.md`](docs/plan_ET.md), con las fases y su avance.

---

## Seguridad y privacidad (Leyes 19.628 y 21.719)

- Solo datos ficticios e IDs anonimizados (`OP-001`, `AD-001`…); sin nombres, RUT ni correos.
- PIN guardados con hash BCrypt; nunca viajan de vuelta a la app ni aparecen en registros, textos ni capturas.
- Token de sesión aleatorio, solo en memoria; vence a las 12 horas. Los permisos se validan en el backend.
- HTTP sin cifrar solo hacia el backend local de desarrollo; todo lo demás, solo HTTPS. El token nunca se envía a la API externa.
- La copia local se borra al iniciar y al cerrar sesión; el respaldo automático de Android está desactivado.
- Permisos de Android: `CAMERA` (pedido al usarlo), `VIBRATE` e `INTERNET`.
