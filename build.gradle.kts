// =====================================================================
// build.gradle.kts (raíz)
// ---------------------------------------------------------------------
// Solo declara los plugins con "apply false": cada módulo decide cuáles
// usa. Las versiones están centralizadas en gradle/libs.versions.toml.
// =====================================================================

plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.android.library) apply false
    alias(libs.plugins.kotlin.android) apply false
    alias(libs.plugins.kotlin.jvm) apply false
    alias(libs.plugins.kotlin.compose) apply false
    alias(libs.plugins.ksp) apply false
}
