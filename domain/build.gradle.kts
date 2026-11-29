// =====================================================================
// :domain — capa de DOMINIO (el "corazón" de la app)
// ---------------------------------------------------------------------
// Es un módulo Kotlin PURO: no conoce Android, ni bases de datos, ni la
// interfaz. Solo define:
//   - model/       qué es una canción, un álbum, una lista...
//   - repository/  contratos (interfaces) para obtener datos.
//   - player/      contratos para reproducir, ecualizar y visualizar.
//   - usecase/     reglas de negocio (qué hace la app).
// Gracias a esto, la lógica se puede probar con tests rápidos en la PC
// y se puede cambiar Android/ExoPlayer/Room sin tocar este módulo.
// =====================================================================

plugins {
    alias(libs.plugins.kotlin.jvm)
}

java {
    sourceCompatibility = JavaVersion.VERSION_17
    targetCompatibility = JavaVersion.VERSION_17
}

kotlin {
    compilerOptions {
        jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17)
    }
}

dependencies {
    // Flow / corrutinas (Kotlin puro, sin Android).
    api(libs.kotlinx.coroutines.core)

    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)
}
