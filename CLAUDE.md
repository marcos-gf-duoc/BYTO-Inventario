# CLAUDE.md — Proyecto BYTO

Instrucciones para Claude Code en este repositorio. Léelas completas antes de cada tarea.

## Qué es este proyecto
- App Android **BYTO**: inventario multitienda (MVP académico, asignatura DSY1105, Duoc UC). Proyecto **grupal** de dos estudiantes que están aprendiendo.
- Simulación pedagógica: **todos los datos son ficticios**.
- Entrega actual: **Examen Final Transversal (EFT)** de DSY1105: encargo (20 %) y defensa técnica individual (80 %).
  - El plan de trabajo, el avance y las decisiones pendientes están en `docs/plan_ET.md`. **Revísalo al empezar cada tarea y actualízalo al terminar cada paso.**
- Las decisiones de negocio están en `docs/decisiones_E1.md` (E2) y `docs/decisiones_ET.md` (EFT, cuando exista). La arquitectura y el contrato de la API están en `docs/arquitectura_API.md`. **Esos documentos mandan**: no inventes requisitos, ubicaciones, usuarios, productos ni reglas que no estén ahí. Si algo falta o es ambiguo, pregunta antes de decidir.
- Material de referencia **solo local** (excluido en `.gitignore`, puede no existir en otro clon):
  - `docs/002_Formato_Caso_MultiTienda.pdf`: el Caso.
  - `docs/BYTO_mockups_1080x2400/`: los mockups P01 a P16.
  - `docs/docs - ET Aplicaciones Moviles/`: pautas del encargo y de la presentación del EFT, 4 guías de pruebas unitarias (JUnit, MockK, JaCoCo, Compose UI Test con Robolectric) y la plantilla de PowerPoint "Hito 3".

## Requisitos del EFT (resumen de la pauta)
- Al menos **4 roles** con privilegios diferenciados: Operador, Encargado de bodega, Gerente y **Administrador**. El Administrador gestiona el sistema (usuarios, PIN, ubicaciones); el Gerente gestiona el negocio (tablero, auditoría, reportes). Sus permisos no deben repetirse.
- **Login, registro de usuarios, recuperación de contraseña y modificación de perfil.** La "contraseña" es el PIN de 6 dígitos.
- **Backend propio**: microservicios Spring Boot con base de datos, CRUD y endpoints expuestos, consumidos desde la app.
- **Almacenamiento local (Room) y externo (base de datos del backend)** bien diferenciados y justificados.
- **API externa pública** consumida con Retrofit, mostrada en la interfaz y sin mezclarse con los datos propios.
- **POO**: clases, herencia y polimorfismo explícitos, y manejo de excepciones con `try`/`catch` y mensajes claros en la interfaz.
- **Pruebas unitarias** que cubran al menos el **80 %** de la lógica (ViewModels, repositorios, `domain/`), con JUnit y MockK, y un reporte de cobertura JaCoCo.
- **APK firmado** con `.jks`, con su configuración en el repositorio.
- README con: nombre de la app, integrantes, funcionalidades, endpoints (propios y externos), instrucciones, ubicación del APK firmado y del `.jks`, y evidencia de trabajo colaborativo.

## Stack
- App: Kotlin, Jetpack Compose, Material 3, MVVM, Navigation Compose. Un solo módulo (`app`). Paquete raíz: `com.byto.inventario`. `minSdk` 26.
- Datos de la app:
  - `InventarioRepository` (interfaz) es el único contrato que conocen los ViewModels.
  - `RemoteInventarioRepository`: Retrofit hacia el backend; es la fuente de verdad compartida.
  - `LocalInventarioRepository` / Room: almacenamiento local del teléfono (caché para consultar sin conexión y datos propios del dispositivo). La justificación de qué se guarda dónde va en `docs/decisiones_ET.md`.
  - `FakeInventarioRepository` (en memoria) queda para pruebas.
- Backend: microservicios Spring Boot en `backend/`, dentro de este mismo repositorio. Siguen el contrato de `docs/arquitectura_API.md` (base `/api/v1`, JSON camelCase, errores `{ "codigo", "mensaje" }`).
- Recursos nativos: **cámara** (escáner EAN-13 con linterna), **guardado de archivos** (CSV), **compartir** el CSV y **vibración**.
- Dependencias creadas a mano en `di/AppContainer.kt` (sin Hilt ni Koin).
- **Librerías nuevas**: se pueden agregar si son **necesarias para un requisito del EFT y se justifican** (para qué sirven y por qué esa y no otra). Antes de agregarlas, avisa cuáles son y por qué; regístralas en la tabla "Librerías" de `docs/arquitectura_API.md`. Aprobadas:
  - las de la plantilla de Android Studio, Navigation Compose, Room (con KSP), CameraX, ML Kit Barcode Scanning (modelo incluido), Core SplashScreen;
  - Retrofit con su convertidor JSON (backend y API externa);
  - para pruebas: `kotlinx-coroutines-test`, MockK, JaCoCo (plugin de Gradle) y, si se usa, Robolectric;
  - en el backend: Spring Boot (Web, Data JPA, Validation), el driver de la base de datos elegida y Spring Security Crypto (BCrypt) para los PIN.

## Estructura de paquetes
```
com.byto.inventario
├── BytoApp.kt, MainActivity.kt
├── di/AppContainer.kt
├── domain/                           (lógica pura: ReglasInventario, ValidadorEan, ValidacionLogin, ValidacionReposicion, Permisos, Fechas, Regiones, ReporteCsv)
├── data/model/                       (Ubicacion, Producto, Existencia, Movimiento, Alerta, Usuario, enums)
├── data/repository/                  (InventarioRepository, SesionRepository)
├── data/local/                       (Room: BytoDatabase, entidades, DAOs, LocalInventarioRepository)
├── data/remote/                      (Retrofit: servicios, DTO, RemoteInventarioRepository, cliente de la API externa)
├── data/fake/                        (FakeInventarioRepository para pruebas, DatosSinteticos)
├── dispositivo/                      (Vibrador, EscritorArchivos: recursos del teléfono)
└── ui/theme, ui/navigation, ui/components, ui/screens/<pantalla>/ (Pantalla + ViewModel)

backend/                              (microservicios Spring Boot: entidades, repositorios JPA, servicios, controladores)
```

## Reglas de arquitectura
- Los Composables solo dibujan y envían eventos; **nunca** acceden a repositorios.
- Cada pantalla tiene su ViewModel, que expone el estado con `StateFlow` y recibe las acciones del usuario.
- Los ViewModels dependen de la **interfaz** `InventarioRepository` (y de otras interfaces), no de la implementación.
- Las reglas de negocio (umbrales, cálculo de stock, validaciones, permisos por rol) viven en `domain/` en la app y se vuelven a verificar en el backend, que es la autoridad. Los ViewModels validan cada campo con `domain/`, y la pantalla solo muestra el error que recibe en el estado.
- Las entidades y DAOs de Room no salen de `data/local/`; los DTO de Retrofit no salen de `data/remote/`. Los repositorios los convierten a los modelos de `data/model/`.
- La API externa tiene su propio servicio y su propio repositorio: no se mezcla con los datos del backend ni con Room (salvo una caché propia, si se decide).
- Los errores de red y del servidor se convierten en excepciones propias del proyecto (sin conexión, regla de negocio, no autorizado) dentro del repositorio; el ViewModel las captura y la pantalla muestra un mensaje claro.
- Los recursos nativos se usan a través de `dispositivo/`. Los permisos y los selectores del sistema se lanzan desde la pantalla y su resultado se entrega al ViewModel como evento.
- Cada formulario valida **por campo**, con mensaje e ícono de error. Toda pantalla nueva debe incluir animaciones que den retroalimentación (ver "Animaciones" en `docs/decisiones_E1.md`).
- Las fechas se guardan en UTC (`java.time.Instant`) y se muestran en hora de Chile (`America/Santiago`).
- Los movimientos guardan el **ID anonimizado** del operador (por ejemplo `OP-001`), nunca un nombre.

## Accesibilidad (obligatoria, Caso §3.3)
- Elementos táctiles de **48 dp** como mínimo.
- Contraste de texto de al menos **4,5:1** (3:1 en textos grandes e íconos). No uses texto gris claro sobre fondos claros.
- Todo ícono o imagen con significado lleva `contentDescription` en español; los decorativos, `null`.
- El estado del stock nunca se comunica solo con color: siempre con texto ("Bajo", "Crítico", "Sin stock") además del color.
- Textos en `sp` y que soporten el aumento de tamaño de letra del sistema.
- Los errores de formulario nunca se comunican solo con color: siempre ícono y texto.
- La vibración nunca es la única señal: siempre va con un aviso visual.
- La vista de la cámara tiene `contentDescription` y botón Volver de 48 dp.

## Estilo de código
- Nombres de clases, funciones y variables de dominio en **español** (`Existencia`, `registrarMovimiento`), coherentes con los documentos. Vale también para el backend.
- Comentarios en español, breves, explicando el **porqué**. Los estudiantes deben poder defender el código sin ayuda (la defensa no permite IA): comenta lo que no sea obvio para un principiante y prefiere código simple antes que ingenioso.
- Textos visibles al usuario en `res/values/strings.xml`.

## Forma de trabajar
- **Responde siempre en español**, incluidos los resúmenes y las explicaciones.
- La entrega es **esta semana**: avanza rápido, pero **un paso a la vez** y siguiendo el orden de `docs/plan_ET.md`. Al terminar cada paso:
  1. Resume qué archivos creaste o cambiaste y por qué.
  2. Explica en pocas líneas los conceptos nuevos (pensando en que deberán explicarlos en la defensa).
  3. Indica cómo ejecutarlo y **qué debería verse** en el emulador (y en el backend, si aplica).
  4. Marca el paso en `docs/plan_ET.md`.
- El proyecto (app y backend) debe **compilar y pasar sus pruebas al final de cada paso**. Si cambias algo de Gradle, avisa que hay que sincronizar.
- **Commits:** Claude hace el commit de cada paso terminado (que compile y pase sus pruebas), en la rama `eft`, con un mensaje técnico y descriptivo en español (la pauta penaliza los mensajes no técnicos). **Sin líneas de coautoría** (`Co-Authored-By` ni similares) y con el autor configurado en git. **No hagas push** ni fusiones a `main`: eso lo hacen los estudiantes.
- Después de la fecha de entrega no se toca el repositorio (la pauta lo sanciona con nota 1.0 grupal e individual). Si se pide un cambio en esa situación, advierte antes de hacerlo.
- No borres ni reescribas archivos que no tengan relación con la tarea.

## Seguridad y privacidad (Leyes 19.628 y 21.719, Caso §5.1)
- Nada de datos personales reales: ni nombres, ni RUT, ni correos, ni direcciones, ni marcas comerciales reales. Los usuarios se identifican con un ID anonimizado (`OP-001`, `AD-001`…).
- **Credenciales, con los estándares actuales:**
  - Los PIN nunca se guardan en texto plano en el backend: se guardan con hash **BCrypt**. Nunca viajan de vuelta a la app ni aparecen en registros (logs), mensajes de error, `strings.xml` ni capturas.
  - Los PIN **ficticios** de los usuarios de demostración se escriben en un solo lugar del código (la carga inicial de datos) y se listan en la guía de demostración. `Usuario`, los ViewModels y las pantallas no los contienen ni los reciben: solo los formularios de login, registro, cambio y restablecimiento de PIN los envían al backend.
  - Las acciones protegidas se autorizan **en el backend** según el rol de la sesión, no solo ocultando botones en la app.
  - Sin claves, tokens ni contraseñas reales en el código. Las contraseñas del almacén de firma (`.jks`) y cualquier secreto van en archivos ignorados por git (por ejemplo `keystore.properties`) o en variables de entorno, nunca en `build.gradle.kts`.
  - El `.jks` se sube al repositorio solo porque la pauta lo exige, y es exclusivo de este MVP académico; el README lo explica.
  - Si la API externa necesitara una clave, no se sube: va en `local.properties` (ignorado). Se prefieren APIs públicas sin clave.
- **Red:** permiso `INTERNET`. HTTP sin cifrar solo hacia el backend local de desarrollo (`127.0.0.1`, `localhost`, `10.0.2.2`), mediante `network_security_config`; todo lo demás, solo HTTPS. Android 17 bloquea la red local sin permiso especial: la app usa `127.0.0.1` + `adb reverse` (tarea de Gradle `redirigirPuertosBackend`).
- Permisos de Android permitidos: `CAMERA` (pedido al usarlo, con manejo del rechazo), `VIBRATE` e `INTERNET`. No pidas otros (ni ubicación ni almacenamiento: el CSV se guarda con el selector del sistema).
- No subas al repositorio el material de referencia de `docs/` que está en `.gitignore`.
- El respaldo automático de Android está desactivado (`allowBackup="false"` y reglas en `res/xml/` que excluyen todo). No lo vuelvas a activar.
