plugins {
    id("com.android.application") version "8.7.3" apply false
    id("org.jetbrains.kotlin.android") version "2.2.10" apply false
    id("org.jetbrains.kotlin.plugin.compose") version "2.2.10" apply false
    id("com.google.devtools.ksp") version "2.2.10-2.0.2" apply false
}

// OpenGateVPN's pinned vpnLib module is an Android library but contains
// ProfileEncryption.kt. Apply Kotlin during project configuration (before the
// vpnLib build script is evaluated), not from afterEvaluate.
subprojects {
    if (project.name == "vpnLib") {
        project.pluginManager.apply("org.jetbrains.kotlin.android")
    }
}
