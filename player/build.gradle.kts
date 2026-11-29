// =====================================================================
// :player — capa de REPRODUCCIÓN (infraestructura de audio)
// ---------------------------------------------------------------------
// Implementa los contratos de reproducción de :domain:
//   - PlaybackService        servicio en segundo plano con ExoPlayer.
//   - Media3MusicPlayer      MusicPlayer (fachada sobre MediaController).
//   - AndroidAudioEffects    AudioEffectsController (ecualizador + visualizador).
//   - AndroidVolumeController VolumeController (volumen del sistema).
// TIP: si quisieras cambiar ExoPlayer por otro motor, solo se reescribe
// este módulo; la interfaz y el dominio no cambian.
// =====================================================================

plugins {
    alias(libs.plugins.android.library)
    alias(libs.plugins.kotlin.android)
}

android {
    namespace = "com.reproductor.musica.player"
    compileSdk = 35
    defaultConfig {
        minSdk = 26
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }
}

dependencies {
    implementation(project(":domain"))

    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.media3.exoplayer)
    implementation(libs.androidx.media3.session)
    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.kotlinx.coroutines.guava)
}
