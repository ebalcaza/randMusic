// =====================================================================
// :data — capa de DATOS
// ---------------------------------------------------------------------
// Implementa los contratos de :domain usando tecnologías de Android:
//   - MediaStore (canciones del teléfono)
//   - Room       (listas del usuario)
//   - DataStore  (preferencias: tema, ecualizador, visualizador)
// TIP: si algún día la música viene de un servidor, se agrega aquí un
// "RemoteDataSource" sin tocar ni la interfaz ni el dominio.
// =====================================================================

plugins {
    alias(libs.plugins.android.library)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.ksp)
}

android {
    namespace = "com.reproductor.musica.data"
    compileSdk = 35
    defaultConfig {
        minSdk = 26
        consumerProguardFiles("consumer-rules.pro")
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }
}

// Guarda el esquema de la base de datos (necesario para escribir migraciones).
ksp {
    arg("room.schemaLocation", "$projectDir/schemas")
}

dependencies {
    implementation(project(":domain"))

    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.room.ktx)
    ksp(libs.androidx.room.compiler)
    implementation(libs.androidx.datastore.preferences)
    implementation(libs.kotlinx.coroutines.android)
}
