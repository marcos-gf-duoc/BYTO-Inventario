# BYTO — Plan de trabajo del Examen Final Transversal (EFT)

Documento de trabajo: orden de los pasos, avance y decisiones. Se actualiza al terminar cada paso.
Plazo: **entrega esta semana** (semana del 2026-12-07). Después de la fecha límite no se toca el repositorio.

Leyenda: `[ ]` pendiente · `[~]` en curso · `[x]` listo · `[?]` falta una decisión.

## Pesos de la pauta (dónde está la nota)
**Encargo (20 % del EFT)**

| Indicador | Peso | Cómo se cubre | Fase |
|---|---|---|---|
| IE 1.3.1 POO: clases, herencia, polimorfismo | 10 % | Jerarquías de excepciones y de tipos de movimiento | 3 |
| IE 2.3.1 Modularidad y persistencia local | 10 % | MVVM por capas, Room (ya está) | — |
| IE 2.3.2 GitHub y Trello | 10 % | Commits de ambos, ramas e issues por fase | Todas |
| IE 2.4.1 Recursos nativos | 15 % | Cámara con linterna, archivos, compartir, vibración (ya está) | — |
| IE 3.1.1 App completa sin errores | 15 % | Pantallas nuevas de usuarios y revisión final | 5, 9 |
| IE 3.1.2 Microservicios con base de datos | 20 % | `backend/` Spring Boot | 1 |
| IE 3.1.3 API externa con Retrofit | 5 % | Pantalla o tarjeta con la API elegida | 6 |
| IE 3.2.1 Pruebas con ≥ 80 % de cobertura | 10 % | JUnit + MockK + JaCoCo | 0, 7 |
| IE 3.3.1 APK firmado con `.jks` | 5 % | Firma en Gradle y APK en el repositorio | 8 |

**Defensa individual (80 % del EFT)**: lo que más pesa es la **modificación en vivo** (20 %), **construir un formulario nuevo en vivo** (12 %) y **ejecutar y explicar una prueba unitaria** (15 %). Se prepara en la fase 10.

## Requisitos mínimos obligatorios (pauta)
- [x] 4 roles con privilegios diferenciados
- [x] Login · [x] registro · [x] recuperación de contraseña (PIN) · [x] modificación de perfil
- [x] Backend propio con CRUD y endpoints · [x] almacenamiento local y externo justificados
- [x] API externa pública vía Retrofit (feriados)
- [x] 2 o más recursos nativos · [x] formularios validados · [x] animaciones · [x] estado desacoplado
- [x] Pruebas ≥ 80 % (93,1 %) · [x] APK firmado · [x] README completo · [x] personalización visual revisada (tema propio, ícono y splash; revisado en un teléfono físico el 2026-12-09)

## Decisiones
| # | Tema | Decisión |
|---|---|---|
| 1 | Plazo | Esta semana: avanzar rápido, pasos pequeños |
| 2 | 4.º rol | **Administrador**, diferenciado del Gerente (ver propuesta abajo) |
| 3 | Backend | **2 microservicios** (usuarios e inventario), **H2 en archivo**, **Java 21** |
| 4 | Librerías nuevas | Aprobadas si son necesarias y se justifican |
| 5 | Credenciales | Backend con PIN en BCrypt; `.jks` en el repositorio y contraseñas fuera (ver `CLAUDE.md`) |
| 6 | Contraseña | Se mantiene el PIN de 6 dígitos |
| 7 | API externa | **Feriados de Chile** (Nager.Date, pública, sin clave, HTTPS) |

### Roles (aprobado)
| Rol | Hace | No hace |
|---|---|---|
| Operador | Registra movimientos en sus tiendas, consulta inventario y alertas, ve sus movimientos | Administrar nada |
| Encargado de bodega | Declara reposiciones, revisa descalces, consulta su bodega y tiendas | Registrar movimientos, administrar |
| Gerente (negocio) | Tablero global, todas las alertas, auditoría, reportes CSV, revisa descalces | Gestionar usuarios, PIN ni ubicaciones |
| **Administrador (sistema)** | Aprueba registros, asigna rol y ubicaciones, desactiva usuarios, restablece PIN, activa/desactiva ubicaciones (P14 pasa del Gerente al Administrador) | Ver stock, registrar movimientos, reportes de negocio |

### Flujos de usuario (aprobado)
- **Registro** (desde el login): la persona elige el rol que solicita y un PIN; el backend asigna el ID anonimizado (por ejemplo `OP-003`) y la cuenta queda **pendiente** hasta que el Administrador la aprueba y asigna ubicaciones. No se piden nombres, correos ni RUT.
- **Recuperación de PIN** ("¿Olvidaste tu PIN?"): la persona ingresa su ID y crea una solicitud; el Administrador genera un PIN temporal, que se debe cambiar al ingresar.
- **Modificación de perfil**: cambiar la etiqueta visible y cambiar el PIN (pide el PIN actual).

## Fases y pasos

### Fase 0 · Preparación
- [x] 0.1 Ignorar `docs/docs - ET Aplicaciones Moviles/` en `.gitignore`
- [x] 0.2 Actualizar `CLAUDE.md` al EFT
- [x] 0.3 Crear este plan
- [x] 0.4 Configurar MockK y JaCoCo (`jacocoTestReport`) y medir la cobertura inicial → **26,2 % de líneas** (2026-12-07)
- [x] 0.5 Crear `docs/decisiones_ET.md` con roles, flujos y almacenamiento local frente al externo

### Fase 1 · Backend Spring Boot (`backend/`)
- [x] 1.1 Estructura del proyecto, base de datos y datos iniciales iguales a `DatosSinteticos` (PIN con BCrypt)
- [x] 1.2 Usuarios: login, registro, aprobación, restablecimiento de PIN, perfil, CRUD del Administrador (32 pruebas al cerrar la fase; 36 en la versión final)
- [x] 1.3 Inventario: ubicaciones, productos, existencias, movimientos (reglas con herencia y polimorfismo: `ReglaMovimiento`), alertas y tablero (29 pruebas)
- [x] 1.4 Errores con el formato del contrato, autorización por rol y pruebas del backend (61 pruebas al cerrar la fase; 65 en la versión final)
- [x] 1.5 Actualizar `docs/arquitectura_API.md` con los endpoints definitivos

### Fase 2 · Conexión de la app con el backend
- [x] 2.1 Retrofit, permiso `INTERNET` y `network_security_config` (HTTP solo hacia el backend local); `127.0.0.1` + `adb reverse` por la restricción de red local de Android 17
- [x] 2.2 `RemoteInventarioRepository` (DTO, mapeos, errores convertidos a excepciones propias) con pruebas MockK
- [x] 2.3 `AppContainer` usa `InventarioConCopiaLocal` (backend + copia en Room) con aviso visual y pruebas MockK
- [x] 2.4 Pantalla "Sin conexión" (P16) con fallos de red reales; el interruptor oculto queda para la demostración

### Fase 3 · POO
- [x] 3.1 Jerarquía de excepciones propias (`sealed class ErrorByto` + `AccionSugerida`): token vencido → vuelta automática al login
- [x] 3.2 Tipos de movimiento con clase base y subclases (`domain/ReglaMovimiento`, polimorfismo en lugar de `when`)

### Fase 4 · Rol Administrador
- [x] 4.1 `Perfil.ADMINISTRADOR`, `Permisos` y navegación (P18, inicio propio, sin elegir ubicación)
- [x] 4.2 Gestión de usuarios: P19 (lista con filtros) y P20 (aprobar, rechazar, asignar ubicaciones, desactivar, PIN temporal)
- [x] 4.3 P14 Administrar ubicaciones pasa al Administrador

### Fase 5 · Registro, recuperación y perfil
- [x] 5.1 Formulario de registro P21 (validación por campo, PIN débil, ID asignado)
- [x] 5.2 Recuperación de PIN P22 y cambio obligatorio del PIN temporal P24
- [x] 5.3 Pantalla Mi perfil P23 (descripción y cambio de PIN)

### Fase 6 · API externa (feriados)
- [x] 6.1 Servicio Retrofit propio (cliente sin token), repositorio, modelo y lógica pura `domain/Feriados`
- [x] 6.2 Tarjeta "Próximo feriado" en P04 y P05, con respaldo en Room y aviso "Dato guardado"

### Fase 7 · Pruebas al 80 %
- [x] 7.1 Pruebas MockK de todos los ViewModels (encontró y corrigió un error real: `async` sin `coroutineScope` cerraba la app ante una falla)
- [x] 7.2 Pruebas de repositorios (remoto y compuesto con MockK; Room en la JVM con Robolectric)
- [ ] 7.3 (Opcional) Una prueba de componente Compose con Robolectric (guía 3) — Robolectric ya está configurado
- [x] 7.4 Reporte JaCoCo: **93,1 % de líneas, 75,9 % de ramas, 247 pruebas** (2026-12-07), documentado en el README

### Fase 8 · APK firmado
- [x] 8.1 Crear `.jks`, `keystore.properties` ignorado y `signingConfig` en `build.gradle.kts`
- [x] 8.2 Generar el APK de release, revisar las reglas de R8 y probarlo en el emulador (se corrigieron 2 caídas de R8)
- [x] 8.3 APK en `release/BYTO-v2.0-release.apk` (reemplazado por la 2.1 en el paso 11.5) y `.jks` en `keystore/`, citados en el README

### Fase 9 · Documentación y presentación
- [x] 9.1 README con todo lo exigido (endpoints propios y externos, APK, `.jks`, cómo ejecutar app y backend, commits por persona y enlace de Trello)
- [x] 9.2 PowerPoint con la plantilla Hito 3 (sin cifras inventadas): `docs/presentacion/BYTO_Hito3_DSY1105.pptx`
- [x] 9.3 Revisión final (2026-12-07): 247 + 65 pruebas unitarias y 11 instrumentadas sin fallas, cobertura 93,1 %, lint sin errores, APK firmado del repositorio probado con los 4 roles

### Fase 10 · Preparación de la defensa
- [x] 10.1 Guía de defensa siguiendo el guion de la pauta: `docs/guia_defensa/GUIA_DEFENSA.md` (local, ignorada por git porque contiene los PIN de demostración)
- [x] 10.2 Ejercicios de práctica (sección 7 de la guía); las recetas 7.1, 7.2 y 7.3 se verificaron compilando
- [x] 10.3 Reparto de temas entre los integrantes (sección 8 de la guía)

### Fase 11 · Ejecución en el computador del instituto (entrega aplazada)
En el entorno de pruebas del instituto, la app iniciaba sesión y luego mostraba solo "Sin conexión". Se reprodujo (2026-12-09): ocurre cuando el puerto 8082 (inventario) no llega al computador, porque el microservicio no está encendido o porque falta `adb reverse tcp:8082`. El código de la app y del backend funcionaba bien con los dos puertos disponibles.
- [x] 11.1 P16 muestra qué microservicio no respondió (`VigilanteConexion` en el cliente HTTP + `RegistroFallasConexion`), con pruebas
- [x] 11.2 La tarea `redirigirPuertosBackend` revisa que el backend esté encendido, redirige los puertos en cada dispositivo (`adb -s`) y comprueba que quedaron activos
- [x] 11.3 Script `iniciar_demo.cmd` (Java, microservicios, comunicación entre ellos y `adb reverse`) y lista de revisión en el README
- [x] 11.4 Verificación en un teléfono físico (Android 16): 258 pruebas unitarias (93,1 % de líneas, 76,2 % de ramas), 11 instrumentadas y 65 del backend sin fallas; recorrido con los 4 roles y reproducción de la falla
- [x] 11.5 APK firmado regenerado con estos cambios como versión 2.1 (`release/BYTO-v2.1-release.apk`, código 3, mismo certificado `.jks`) y probado en el teléfono con los 4 roles y la nueva P16 (compilado con R8)
- [x] 11.6 Backend sin internet: `.jar` en `release/backend/` (`empaquetar_backend.cmd`) y modo automático fuente/jar en `iniciar_demo.cmd`; probado sin internet (proxy inexistente), arranque en ~20 s
- [x] 11.7 Pendientes menores: casillas y notas desactualizadas de este plan, versión 2.1 (código 3; se instala encima de la 2.0)
- [x] 11.8 Documentación: README, decisiones, guía de defensa (local) y presentación Hito 3 (cifra de pruebas y notas de la demo) actualizados con el diagnóstico, los scripts y el modo jar
