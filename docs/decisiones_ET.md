# BYTO — Registro de decisiones (Examen Final Transversal)

Complementa `docs/decisiones_E1.md` (E2), que sigue vigente salvo en lo que este documento cambia.
El plan y el avance están en `docs/plan_ET.md`; el contrato de la API, en `docs/arquitectura_API.md`.

## Resumen de decisiones confirmadas
| Tema | Decisión |
|---|---|
| Roles | 4: Operador, Encargado de bodega, Gerente y **Administrador** |
| Contraseña | Se mantiene el **PIN de 6 dígitos** |
| Backend | **2 microservicios Spring Boot**: `usuarios` (puerto 8081) e `inventario` (puerto 8082) |
| Base de datos del backend | **H2 en archivo**, una por microservicio (sin instalación; se puede cambiar a Oracle o MySQL solo con configuración) |
| Java del backend | **Java 21** (LTS) |
| API externa | **Feriados de Chile** (Nager.Date), pública, sin clave, HTTPS |
| Librerías nuevas | Permitidas si son necesarias y se justifican (ver `CLAUDE.md`) |

## Roles y privilegios
El Gerente gestiona el **negocio**; el Administrador gestiona el **sistema**. Sus permisos no se repiten.

| Acción | Operador | Encargado | Gerente | Administrador |
|---|---|---|---|---|
| Consultar inventario y detalle | Sus tiendas | Su bodega y tiendas | Todas | — |
| Registrar movimientos | Sus tiendas activas | — | — | — |
| Declarar reposición | — | Sus tiendas | — | — |
| Ver alertas | Sus tiendas | Sus ubicaciones | Todas | — |
| Marcar descalce revisado | — | Sí | Sí | — |
| Historial / auditoría | Propios | Sus ubicaciones | Todos | — |
| Tablero global y exportar CSV | — | Exportar sus ubicaciones | Sí | — |
| Activar / desactivar ubicaciones (P14) | — | — | **No (pasa al Administrador)** | Sí |
| Aprobar o rechazar registros, asignar perfil y ubicaciones | — | — | — | Sí |
| Desactivar usuarios, generar PIN temporal | — | — | — | Sí |
| Editar su propio perfil y PIN | Sí | Sí | Sí | Sí |

- Los permisos se revisan en la app (`domain/Permisos`, para mostrar u ocultar acciones) **y en el backend** (autoridad: responde 403 si el rol no corresponde).

## Usuarios de demostración
Se agregan al conjunto de E2 (los PIN ficticios se escriben solo en la carga inicial del backend y en la guía de demostración):

| ID | Etiqueta | Perfil | Estado | Ubicaciones |
|---|---|---|---|---|
| OP-001 | Operario Santiago | Operador | Activo | T-ST-1, T-ST-2, T-ST-3 |
| OP-002 | Operario La Serena | Operador | Activo | T-LS-1, T-LS-2, T-LS-3 |
| EB-001 | Encargado Bodega Santiago | Encargado de bodega | Activo | B-ST-1 + T-ST-1..3 (consulta) |
| GE-001 | Gerente BYTO | Gerente | Activo | Todas |
| **AD-001** | Administrador BYTO | **Administrador** | Activo | — (no opera inventario) |
| **OP-003** | Operario Concepción (solicitud) | Operador | **Pendiente** | — (para demostrar la aprobación) |

## Pantallas del Administrador (sin mockup)
| Pantalla | Qué hace |
|---|---|
| P18 Inicio del Administrador | Contadores de cuentas (pendientes, piden PIN, activas, inactivas); cada tarjeta abre P19 ya filtrada. Accesos a "Gestionar usuarios" y "Ubicaciones" (P14). |
| P19 Gestión de usuarios | Lista de cuentas con filtros (Pendientes, Piden PIN, Activas, Inactivas, Todas); el estado siempre va en texto. |
| P20 Editar cuenta | Aprobar o rechazar una solicitud, asignar ubicaciones (tiendas del Operador; bodega y tiendas de consulta del Encargado), desactivar o reactivar, y generar un PIN temporal. |

- El Administrador ingresa directo a P18: no elige ubicación y no ve la barra inferior del inventario.
- P20 valida por campo con `domain/ValidacionCuenta`: un Operador activo necesita al menos una tienda; un Encargado activo, su bodega. Al elegir la bodega se proponen sus tiendas para consulta.
- Rechazar, desactivar y generar un PIN temporal piden confirmación. El PIN temporal se muestra una sola vez, en un diálogo que no se cierra tocando fuera.
- Las cuentas de Administrador no aparecen como editables (el backend las protege).

## Flujos de usuario
### Registro (desde P01)
1. La persona elige el perfil que solicita (Operador, Encargado de bodega o Gerente), escribe una etiqueta descriptiva (sin nombres reales) y un PIN de 6 dígitos con su confirmación.
2. El backend asigna el ID anonimizado según el perfil (`OP-003`, `EB-002`…) y crea la cuenta en estado **Pendiente**. La app muestra el ID asignado.
3. Una cuenta pendiente no puede ingresar ("Tu cuenta espera la aprobación del Administrador").
4. El Administrador la aprueba asignando perfil y ubicaciones, o la rechaza (se elimina).
- El perfil Administrador **no se puede solicitar** por registro: solo existe el de la carga inicial. Evita que alguien pida privilegios de sistema.

### Recuperación de PIN ("¿Olvidaste tu PIN?" en P01)
1. La persona escribe su ID y envía la solicitud. La respuesta es la misma exista o no el ID, para no revelar qué usuarios existen.
2. El Administrador ve las solicitudes y genera un **PIN temporal** de 6 dígitos al azar, que se muestra una sola vez para entregarlo.
3. Al ingresar con el PIN temporal, la app obliga a definir un PIN nuevo antes de continuar.

### PIN seguro (registro y cambio de PIN)
- Se rechazan los **PIN débiles**: todos los dígitos iguales (111111) o seguidos (123456, 654321), código `PIN_DEBIL`. Lo revisan la app (para avisar mientras se escribe) y el backend (autoridad).
- Los PIN de demostración de la carga inicial no pasan por esta regla (se crean directamente en la base).
- El cambio obligatorio del PIN temporal lo exige la app: después del login se abre P24 y "atrás" cierra la sesión.

### Pantallas de la propia cuenta (sin mockup)
| Pantalla | Qué hace |
|---|---|
| P21 Crear cuenta | Desde P01. Perfil (Operador, Encargado, Gerente), descripción (3 a 40 caracteres, sin nombres reales), PIN y su confirmación. Muestra el ID asignado en un diálogo. |
| P22 Recuperar PIN | Desde P01. Pide el ID y muestra siempre el mismo aviso. |
| P23 Mi perfil | Ícono de persona en la barra superior. Datos de la cuenta, cambio de descripción y acceso a P24. |
| P24 Cambiar PIN | PIN actual (o temporal), nuevo y confirmación. Obligatoria tras ingresar con PIN temporal. |

- El login muestra bajo el ID "Tu cuenta espera la aprobación del Administrador" (`CUENTA_PENDIENTE`) o "Tu cuenta está desactivada" (`CUENTA_INACTIVA`).

### Modificación de perfil
- Cambiar la etiqueta visible.
- Cambiar el PIN: pide el PIN actual, el nuevo y su confirmación. El nuevo debe ser distinto del actual.

## Sesión y seguridad
- Login (`POST /api/v1/sesion` en `usuarios`): devuelve el usuario (sin PIN) y un **token de sesión** aleatorio. La app lo envía en cada petición (`Authorization: Bearer …`) y lo guarda solo en memoria; al cerrar la app hay que volver a ingresar (igual que en E2).
- El microservicio `inventario` no guarda usuarios: valida el token preguntándole a `usuarios` (comunicación entre microservicios) y obtiene así el ID, el perfil y las ubicaciones de quien llama. El operador de un movimiento sale de la sesión, no del cuerpo de la petición.
- PIN guardados con hash **BCrypt**; nunca se devuelven ni se escriben en registros.
- HTTP sin cifrar solo hacia el backend local de desarrollo (`127.0.0.1`, `localhost` y `10.0.2.2`, en `network_security_config.xml`); todo lo demás, incluida la API externa, solo HTTPS.
- **Android 17 y la red local:** con `targetSdk 37`, Android bloquea que una app se conecte a direcciones de la red local (`10.0.2.2`, `192.168.x.x`) sin el permiso de acceso a la red local (la conexión simplemente se agota). En vez de pedir ese permiso, la app usa `127.0.0.1` y `adb reverse` lleva los puertos 8081 y 8082 del dispositivo al computador (tarea de Gradle `redirigirPuertosBackend`, que corre en cada compilación). Funciona igual en el emulador y en un teléfono por USB, sin configurar IPs.

## Almacenamiento local y externo
| Dónde | Qué guarda | Por qué |
|---|---|---|
| **Backend (H2 de cada microservicio)** | Usuarios, PIN (hash), sesiones; ubicaciones, productos, existencias, movimientos y alertas | Es la **fuente de verdad compartida**: todos los teléfonos y perfiles ven los mismos datos y las reglas se aplican en un solo lugar |
| **Room (teléfono)** | Copia de lo último que se descargó (ubicaciones, productos, existencias, alertas, movimientos) y la última respuesta de feriados | **Consulta sin conexión**: si el backend no responde, la app muestra los datos guardados con un aviso de "datos sin actualizar". Registrar o modificar exige conexión |

- La sesión (usuario, ubicación y token) sigue en memoria, no en Room.
- La copia local **se borra al iniciar y al cerrar sesión**: son los datos que vio un usuario y no deben quedar a la vista del siguiente.
- El interruptor oculto de la demo (mantener presionado el título en P01 o P16) sigue disponible: fuerza el modo sin conexión sin apagar el backend.
- Los feriados se guardan aparte del inventario: no se mezclan con los datos del backend.

## Diagnóstico de "Sin conexión" (fase 11)
- La app usa `127.0.0.1` + `adb reverse` (ver arriba). Si falta un microservicio o un puerto, el login (8081) puede funcionar y el inventario (8082) no: la app muestra P16.
- Para diagnosticar sin Logcat, cada cliente Retrofit propio tiene un interceptor (`VigilanteConexion`) que anota en `RegistroFallasConexion` qué servicio no respondió, o si inventario respondió 503 porque no alcanza a usuarios. P16 lo muestra en texto. Se hizo en el cliente HTTP (un solo lugar) y no en cada repositorio, para no repetir código. La API externa no se vigila: tiene respaldo en Room.
- Con el corte simulado de la demostración (interruptor oculto) no se muestra el detalle, porque no hubo una falla real.
- **Backend sin internet:** los dos microservicios se guardan empaquetados en `release/backend/*.jar` (unos 55 MB cada uno; se aceptó el aumento de tamaño del repositorio para que un clon nuevo funcione sin internet). `iniciar_demo.cmd` usa el código fuente si alcanza el repositorio de Maven (así se ven los cambios en vivo) y los `.jar` si no; se puede forzar con `fuente` o `jar`. `empaquetar_backend.cmd` los regenera y corre antes las pruebas.
- Las revisiones locales del script usan `curl --noproxy "*"` (en redes con proxy, `127.0.0.1` iría al proxy) y `.\mvnw.cmd` (equipos con la política `NoDefaultCurrentDirectoryInExePath`).
- `iniciar_demo.cmd` prepara el computador de la demostración en un solo paso. La tarea de Gradle `redirigirPuertosBackend` solo avisa y no detiene la compilación, porque las pruebas unitarias no necesitan el backend.

## API externa: feriados de Chile
- Servicio: Nager.Date, `GET https://date.nager.at/api/v3/PublicHolidays/{año}/CL`. Pública, sin clave.
- Uso: tarjeta "Próximo feriado" en el inicio del Encargado y del Gerente, con los días que faltan y el aviso "Planifica la reposición antes del feriado".
- Tiene su propio servicio Retrofit y su propio cliente HTTP (sin el token de BYTO, solo HTTPS) y su propio repositorio (`RemoteFeriadosRepository`). Se carga en una corrutina aparte: si falla, el resto del inicio no se ve afectado.
- Solo se consideran los feriados nacionales (`global = true`); los regionales de otras zonas se descartan.
- Si ya no quedan feriados en el año (fines de diciembre), se piden los del año siguiente.
- Respaldo: la respuesta se guarda en la tabla `feriados` de Room (versión 2 de la base). Sin conexión se muestra el último dato guardado con el aviso "Dato guardado". Si no hay ninguno, un aviso discreto. Los feriados no son datos de un usuario: no se borran al cerrar sesión.
- Con 7 días o menos, la tarjeta se destaca (color y texto) con "Planifica la reposición antes del feriado". La lógica (próximo feriado, días que faltan, si está cerca) es pura, en `domain/Feriados`.
- La tarjeta indica la fuente de los datos ("Fuente: Nager.Date").

## APK firmado (fase 8)
| Pieza | Dónde | ¿En git? |
|---|---|---|
| APK firmado | `release/BYTO-v2.1-release.apk` (versión 2.1, código 3; la 2.0 fue la primera entrega del EFT) | Sí |
| Almacén de firma | `keystore/byto-release.jks` (PKCS12, alias `byto`, RSA 4096, válido ~27 años) | Sí (lo exige la pauta; exclusivo del MVP académico) |
| Contraseñas | `keystore.properties` en la raíz | **No** (ignorado). Plantilla: `keystore.properties.ejemplo`. La contraseña va en la guía de demostración |
| Configuración | `app/build.gradle.kts` (`signingConfigs`) y `app/src/main/keepRules/rules.keep` (reglas de R8) | Sí |

Cómo se generó (para explicarlo en la defensa):
1. `keytool -genkeypair -storetype PKCS12 -keystore keystore/byto-release.jks -alias byto -keyalg RSA -keysize 4096 -validity 10000` con un certificado de datos ficticios (`CN=BYTO MVP Academico, O=BYTO (organizacion ficticia), C=CL`).
2. Las contraseñas se escribieron en `keystore.properties`; `build.gradle.kts` las lee desde ahí. Si el archivo no existe, el APK de release se genera sin firma y Gradle lo avisa.
3. `gradlew assembleRelease` compila con R8 (reduce y optimiza el código) y firma el APK (esquema v2, suficiente desde Android 7; `minSdk` es 26).
4. Verificación: `apksigner verify --print-certs app/build/outputs/apk/release/app-release.apk`.
5. También se puede hacer desde Android Studio: *Build › Generate Signed App Bundle or APK › APK*, eligiendo el mismo `.jks`.

Problemas que aparecieron al probar el APK de release en el emulador (por eso siempre se prueba el release, no solo el debug):
- **El APK se caía al abrir Room.** La plantilla limitaba la optimización de R8 a `androidx`/`kotlin` (`packageScope`) y dejaba una clase inaccesible. Solución: optimizar toda la app.
- **El escáner se caía al abrir la cámara.** R8 alteraba clases internas de ML Kit y CameraX, que se crean por reflexión. Solución: reglas `-keep` para esas librerías (y para los DTO de Gson).
- Para leer un error ofuscado se usa `app/build/outputs/mapping/release/mapping.txt` (el "diccionario" de nombres que genera R8).
- El APK de release y el de depuración están firmados con claves distintas: para pasar de uno a otro en el mismo teléfono hay que desinstalar el anterior.
