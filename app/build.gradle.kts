import java.io.IOException
import java.net.InetSocketAddress
import java.net.Socket
import java.util.Properties

/** Lee un archivo .properties de la raíz del proyecto (vacío si no existe). */
fun propiedades(nombre: String): Properties = Properties().apply {
    val archivo = rootProject.file(nombre)
    if (archivo.exists()) archivo.inputStream().use { load(it) }
}

/** local.properties (no se sube a git): ahí cada integrante puede poner su IP. */
fun localProperties(): Properties = propiedades("local.properties")

/**
 * keystore.properties (no se sube a git): contraseñas del almacén de firma del APK.
 * Las contraseñas nunca se escriben en este archivo, que sí está en el repositorio.
 */
val firma = propiedades("keystore.properties")
val hayFirma = firma.getProperty("storeFile") != null

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    // KSP lee las anotaciones de Room (@Entity, @Dao, @Database) y genera su código al compilar.
    alias(libs.plugins.ksp)
    // JaCoCo (incluido en Gradle): mide qué líneas del código ejecutan las pruebas unitarias.
    jacoco
}

android {
    namespace = "com.byto.inventario"
    compileSdk {
        version = release(37)
    }

    defaultConfig {
        applicationId = "com.byto.inventario"
        minSdk = 26
        targetSdk = 37
        // EFT: la E2 fue la 1.0 y la primera entrega del EFT, la 2.0. La 2.1 agrega el
        // diagnóstico de conexión de P16 (entrega aplazada). Instala encima de la 2.0.
        versionCode = 3
        versionName = "2.1"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"

        // Direcciones de los microservicios. Se usa 127.0.0.1 (el propio teléfono) porque
        // Android 17 bloquea el acceso de las apps a la red local (10.0.2.2, IPs 192.168...) sin
        // un permiso especial. La tarea "redirigirPuertosBackend" (abajo) usa "adb reverse" para
        // que 127.0.0.1:8081/8082 del emulador o del teléfono USB lleguen al computador.
        // Otra dirección: en local.properties, byto.backend.host=<IP> (requiere permitirla en network_security_config).
        val hostBackend = providers.gradleProperty("byto.backend.host").orNull
            ?: localProperties().getProperty("byto.backend.host", "127.0.0.1")
        buildConfigField("String", "URL_USUARIOS", "\"http://$hostBackend:8081/\"")
        buildConfigField("String", "URL_INVENTARIO", "\"http://$hostBackend:8082/\"")
        buildConfigField("String", "URL_FERIADOS", "\"https://date.nager.at/\"")
    }

    // Firma del APK de release (pauta del EFT: APK firmado con .jks).
    // El .jks está en keystore/; las contraseñas, en keystore.properties (ignorado por git).
    signingConfigs {
        if (hayFirma) {
            create("release") {
                storeFile = rootProject.file(firma.getProperty("storeFile"))
                storePassword = firma.getProperty("storePassword")
                keyAlias = firma.getProperty("keyAlias")
                keyPassword = firma.getProperty("keyPassword")
            }
        }
    }

    buildTypes {
        debug {
            // Registra qué código recorren las pruebas unitarias, para el reporte de JaCoCo.
            enableUnitTestCoverage = true
        }
        release {
            if (hayFirma) {
                signingConfig = signingConfigs.getByName("release")
            } else {
                // Sin keystore.properties (por ejemplo, un clon nuevo) se genera sin firma y se avisa.
                logger.warn("keystore.properties no existe: el APK de release quedará SIN FIRMA.")
            }
            // R8 reduce y optimiza el APK. Se optimiza toda la app (sin "packageScope"): limitarlo a
            // androidx/kotlin dejaba clases inaccesibles y el APK se caía al abrir Room.
            optimization {
                enable = true
            }
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    testOptions {
        // En las pruebas de JVM no existe Android: las llamadas como Log.w devuelven un valor
        // por defecto en vez de fallar (configuración de la guía 2 de pruebas del curso).
        unitTests.isReturnDefaultValues = true
        // Robolectric (guía 3): permite usar recursos de Android en las pruebas de la JVM.
        unitTests.isIncludeAndroidResources = true
    }
    buildFeatures {
        compose = true
        // Genera la clase BuildConfig con las direcciones del backend (ver defaultConfig).
        buildConfig = true
    }
}

dependencies {
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.core.ktx)
    // Splash del sistema (SplashScreen API), igual desde Android 8: ver MainActivity y themes.xml.
    implementation(libs.androidx.core.splashscreen)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.navigation.compose)
    // Room: base de datos local (SQLite). room-ktx agrega el soporte de corrutinas (withTransaction).
    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.room.ktx)
    ksp(libs.androidx.room.compiler)
    // CameraX: muestra la cámara (camera-view) y entrega cada imagen al lector de códigos.
    implementation(libs.androidx.camera.core)
    implementation(libs.androidx.camera.camera2)
    implementation(libs.androidx.camera.lifecycle)
    implementation(libs.androidx.camera.view)
    // ML Kit con el modelo incluido en la app: lee los códigos sin conexión ni Google Play.
    // (El lector detecta todos los formatos; la app solo acepta EAN-13.)
    implementation(libs.mlkit.barcode.scanning)
    // Retrofit: cliente HTTP que convierte cada endpoint en una función de Kotlin.
    // El convertidor Gson transforma el JSON en objetos (DTO) y viceversa.
    implementation(libs.retrofit)
    implementation(libs.retrofit.converter.gson)
    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)
    // MockK: crea dobles de prueba ("mocks") de interfaces como InventarioRepository, para probar
    // un ViewModel sin base de datos ni red y verificar qué llamadas hizo.
    testImplementation(libs.mockk)
    // Robolectric: simula Android en la JVM. Se usa para probar Room (la copia local) sin
    // emulador, así esas pruebas también cuentan en el reporte de cobertura de JaCoCo.
    testImplementation(libs.robolectric)
    testImplementation(libs.androidx.test.core)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.junit)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
    debugImplementation(libs.androidx.compose.ui.tooling)
}
// ---------- Cobertura de pruebas (JaCoCo) ----------
// Versión que entiende el Java con que corren las pruebas.
jacoco {
    toolVersion = libs.versions.jacoco.get()
}

// Robolectric carga las clases de la app con su propio cargador; sin esta opción, JaCoCo no
// registraría lo que ejecutan las pruebas de Room en la JVM (RoomEnJvmTest).
tasks.withType<Test>().configureEach {
    extensions.configure(JacocoTaskExtension::class) {
        isIncludeNoLocationClasses = true
        excludes = listOf("jdk.internal.*")
    }
}

/**
 * ./gradlew jacocoTestReport → corre las pruebas unitarias y genera el reporte en
 * app/build/reports/jacoco/jacocoTestReport/html/index.html
 *
 * Se mide la lógica (ViewModels, repositorios, domain). Se excluye lo que no es lógica propia:
 * código generado por Android, Room y Compose, y las funciones @Composable que solo dibujan
 * (esas se prueban en el emulador, no en la JVM).
 */
tasks.register<JacocoReport>("jacocoTestReport") {
    dependsOn("testDebugUnitTest")
    group = "verification"
    description = "Reporte de cobertura de las pruebas unitarias (debug)."

    reports {
        xml.required.set(true)
        html.required.set(true)
    }

    val excluidos = listOf(
        // Generado por Android y Compose
        "**/R.class", "**/R$*.class", "**/BuildConfig.*", "**/Manifest*.*",
        "**/*ComposableSingletons*.*", "**/*\$\$*.*",
        // Generado por Room
        "**/*_Impl*.*",
        // Interfaz visual: pantallas, componentes, tema y navegación (solo dibujan)
        "**/ui/theme/**", "**/ui/components/**",
        "**/ui/screens/**/Pantalla*Kt*.*", "**/ui/navigation/BytoNavegacion*.*",
        // Arranque de Android y acceso directo al hardware
        "**/MainActivity*.*", "**/BytoApp*.*", "**/di/**",
        "**/dispositivo/**", "**/escaner/AnalizadorCodigos*.*"
    )
    val clases = layout.buildDirectory.dir("intermediates/built_in_kotlinc/debug/compileDebugKotlin/classes")
    classDirectories.setFrom(files(clases).asFileTree.matching { exclude(excluidos) })
    sourceDirectories.setFrom(files("src/main/java"))
    executionData.setFrom(
        layout.buildDirectory.file("outputs/unit_test_code_coverage/debugUnitTest/testDebugUnitTest.exec")
    )
}

// ---------- Conexión con el backend local ----------

/**
 * Prepara la conexión del teléfono con el backend antes de cada compilación (también con "Run"):
 *
 * 1. Revisa que los dos microservicios estén encendidos en este computador (8081 y 8082).
 * 2. Ejecuta "adb reverse tcp:8081 tcp:8081" (y 8082) en CADA teléfono o emulador conectado:
 *    lo que llega a su 127.0.0.1:8081 se envía al puerto 8081 del computador. Se usa "-s <serie>"
 *    porque, sin él, adb falla si hay más de un dispositivo conectado.
 * 3. Comprueba con "adb reverse --list" que los dos puertos quedaron redirigidos.
 *
 * Si algo falta, avisa con un mensaje "BYTO:" en la salida de la compilación, pero no la
 * detiene: las pruebas unitarias no necesitan el backend ni un teléfono.
 * Sin estos dos puertos la app inicia sesión (8081) y luego muestra "Sin conexión" (8082).
 */
val redirigirPuertosBackend = tasks.register("redirigirPuertosBackend") {
    group = "byto"
    description = "Revisa el backend y redirige los puertos 8081 y 8082 de cada dispositivo conectado (adb reverse)."
    val adb = androidComponents.sdkComponents.adb
    doLast {
        val puertos = mapOf(8081 to "usuarios", 8082 to "inventario")

        /** Ejecuta adb con los argumentos dados y devuelve su código de salida y su texto. */
        fun ejecutarAdb(vararg argumentos: String): Pair<Int, String> = try {
            val proceso = ProcessBuilder(adb.get().asFile.absolutePath, *argumentos)
                .redirectErrorStream(true)
                .start()
            val salida = proceso.inputStream.bufferedReader().readText().trim()
            proceso.waitFor() to salida
        } catch (e: IOException) {
            -1 to (e.message ?: "adb no se pudo ejecutar")
        }

        // 1. ¿Responde algo en cada puerto de este computador? (medio segundo como máximo)
        for ((puerto, nombre) in puertos) {
            val encendido = try {
                Socket().use { it.connect(InetSocketAddress("127.0.0.1", puerto), 500) }
                true
            } catch (e: IOException) {
                false
            }
            if (!encendido) {
                logger.warn("BYTO: el microservicio de $nombre (puerto $puerto) NO está encendido en este computador. " +
                    "La app mostrará \"Sin conexión\". Enciéndelo o usa iniciar_demo.cmd.")
            }
        }

        // 2. Dispositivos conectados. "adb devices" lista una línea "<serie>\t<estado>" por cada uno.
        val (codigo, lista) = ejecutarAdb("devices")
        if (codigo != 0) {
            logger.warn("BYTO: no se pudo ejecutar adb ($lista). No se redirigieron los puertos.")
            return@doLast
        }
        val filas = lista.lines().drop(1).map { it.trim().split(Regex("\\s+")) }.filter { it.size >= 2 }
        for (fila in filas.filter { it[1] == "unauthorized" }) {
            logger.warn("BYTO: el dispositivo ${fila[0]} no autorizó la depuración USB: acepta el aviso en su pantalla.")
        }
        val series = filas.filter { it[1] == "device" }.map { it[0] }
        if (series.isEmpty()) {
            logger.warn("BYTO: no hay ningún teléfono o emulador conectado. No se redirigieron los puertos.")
            return@doLast
        }

        // 3. Redirigir y comprobar en cada dispositivo.
        for (serie in series) {
            for (puerto in puertos.keys) {
                ejecutarAdb("-s", serie, "reverse", "tcp:$puerto", "tcp:$puerto")
            }
            val activas = ejecutarAdb("-s", serie, "reverse", "--list").second
            val faltan = puertos.keys.filter { "tcp:$it tcp:$it" !in activas }
            if (faltan.isEmpty()) {
                logger.lifecycle("BYTO: puertos 8081 y 8082 redirigidos en el dispositivo $serie.")
            } else {
                logger.warn("BYTO: en el dispositivo $serie NO quedaron redirigidos los puertos $faltan. " +
                    "Ejecuta: adb -s $serie reverse tcp:<puerto> tcp:<puerto>")
            }
        }
    }
}
tasks.named("preBuild") { dependsOn(redirigirPuertosBackend) }
