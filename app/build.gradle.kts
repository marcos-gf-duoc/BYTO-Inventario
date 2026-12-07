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
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildTypes {
        debug {
            // Registra qué código recorren las pruebas unitarias, para el reporte de JaCoCo.
            enableUnitTestCoverage = true
        }
        release {
            optimization {
                enable = true
                packageScope = setOf("androidx.**", "kotlin.**", "kotlinx.**")
            }
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    buildFeatures {
        compose = true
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
    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)
    // MockK: crea dobles de prueba ("mocks") de interfaces como InventarioRepository, para probar
    // un ViewModel sin base de datos ni red y verificar qué llamadas hizo.
    testImplementation(libs.mockk)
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
