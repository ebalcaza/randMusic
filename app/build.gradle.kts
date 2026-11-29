// =====================================================================
// app/build.gradle.kts
// ---------------------------------------------------------------------
// Configuración del módulo de la aplicación:
//  - Identificador del paquete, versiones de Android soportadas.
//  - Firma del APK instalador (release).
//  - Dependencias (librerías).
//
// TIP: para publicar una versión nueva, subí versionCode (+1) y
//      cambiá versionName (ej. "1.1").
// =====================================================================

import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
}

// ---------------------------------------------------------------------
// Firma del instalador.
// Si existe "keystore.properties" en la raíz del proyecto, el APK release
// se firma con esa llave (la crea el script scripts/crear-keystore.ps1).
// Si no existe, el release se firma con la llave de debug (sirve para
// instalar y compartir, pero NO para publicar en Google Play).
// ---------------------------------------------------------------------
val keystorePropsFile = rootProject.file("keystore.properties")
val keystoreProps = Properties().apply {
    if (keystorePropsFile.exists()) keystorePropsFile.inputStream().use { load(it) }
}

android {
    namespace = "com.reproductor.musica"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.reproductor.musica"
        minSdk = 26          // Android 8.0 en adelante (~97% de los teléfonos)
        targetSdk = 35       // Android 15
        versionCode = 4
        versionName = "1.3"
    }

    signingConfigs {
        if (keystorePropsFile.exists()) {
            create("release") {
                storeFile = rootProject.file(keystoreProps.getProperty("storeFile"))
                storePassword = keystoreProps.getProperty("storePassword")
                keyAlias = keystoreProps.getProperty("keyAlias")
                keyPassword = keystoreProps.getProperty("keyPassword")
            }
        }
    }

    buildTypes {
        release {
            // R8 elimina código no usado y reduce mucho el tamaño del APK.
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
            signingConfig = if (keystorePropsFile.exists())
                signingConfigs.getByName("release")
            else
                signingConfigs.getByName("debug")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions {
        jvmTarget = "17"
    }
    buildFeatures {
        compose = true
    }
}

dependencies {
    // ---- Capas de la arquitectura ----
    // La interfaz solo usa los contratos de :domain. :data y :player se
    // necesitan únicamente para ARMAR las dependencias en di/AppContainer.kt.
    implementation(project(":domain"))
    implementation(project(":data"))
    implementation(project(":player"))

    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.activity.compose)

    // Interfaz (Jetpack Compose + Material 3)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.material.icons.extended)
    implementation(libs.androidx.navigation.compose)
    debugImplementation(libs.androidx.compose.ui.tooling)

    // Imágenes (portadas) y corrutinas
    implementation(libs.coil.compose)
    implementation(libs.coil.video)   // miniaturas de videos (fix3)
    implementation(libs.kotlinx.coroutines.android)
}
