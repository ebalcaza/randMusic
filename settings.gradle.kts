// =====================================================================
// settings.gradle.kts
// ---------------------------------------------------------------------
// Archivo raíz de configuración de Gradle.
//  - Declara de dónde se descargan los plugins y las librerías.
//  - Declara qué módulos forman el proyecto (solo ":app").
//
// Módulos (capas de Clean Architecture):
//   :domain  -> Kotlin puro. Modelos, contratos (interfaces) y casos de uso.
//   :data    -> Implementa los repositorios (MediaStore, Room, DataStore).
//   :player  -> Implementa la reproducción (ExoPlayer, ecualizador, visualizador).
//   :app     -> Interfaz (Compose + MVVM) y armado de dependencias.
// Regla de dependencias: app -> data/player -> domain. domain no depende de nadie.
//
// TIP: para agregar una funcionalidad grande y aislada (ej. radio online),
// creá un módulo nuevo (":radio") y agregalo con include(":radio").
// =====================================================================

pluginManagement {
    repositories {
        google()            // Plugins de Android (AGP)
        mavenCentral()
        gradlePluginPortal()
    }
}

dependencyResolutionManagement {
    // Obliga a que todos los repositorios se declaren aquí (y no en cada módulo).
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
    }
}

rootProject.name = "RandMusic"
include(":app", ":domain", ":data", ":player")
