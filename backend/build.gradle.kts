// Configuración del backend Spring Boot: plugins, versión de Java y dependencias.
plugins {
    java
    // Plugin de Spring Boot: genera el comando para ejecutar la aplicación (bootRun).
    id("org.springframework.boot") version "3.5.15"
    // Maneja las versiones de las dependencias de Spring, así no las escribimos a mano.
    id("io.spring.dependency-management") version "1.1.7"
}

group = "com.byto.inventario"
version = "0.0.1"

java {
    // Java 25 es compatible con Spring Boot 3.5.x (rango 17 a 25).
    toolchain {
        languageVersion = JavaLanguageVersion.of(25)
    }
}

repositories {
    mavenCentral()
}

dependencies {
    // Web: permite exponer endpoints REST (GET, POST, PUT, DELETE).
    implementation("org.springframework.boot:spring-boot-starter-web")
    // JPA: convierte las clases Java en tablas de la base de datos.
    implementation("org.springframework.boot:spring-boot-starter-data-jpa")
    // PostgreSQL: driver para conectarse a la base de datos en Supabase.
    runtimeOnly("org.postgresql:postgresql")
    // Crypto: cifra las contraseñas de los usuarios con BCrypt.
    implementation("org.springframework.security:spring-security-crypto")

    // Pruebas del backend.
    testImplementation("org.springframework.boot:spring-boot-starter-test")
}

tasks.withType<Test> {
    useJUnitPlatform()
}