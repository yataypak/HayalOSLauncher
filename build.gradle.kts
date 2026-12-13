plugins {
    id("com.android.application") version "8.7.3" apply false
    id("org.jetbrains.kotlin.android") version "2.2.10" apply false
    id("org.jetbrains.kotlin.plugin.compose") version "2.2.10" apply false
    id("com.google.devtools.ksp") version "2.2.10-2.0.2" apply false
}

subprojects {
    if (project.name == "vpnLib") {
        // The pinned OpenGateVPN module applies only the Android library plugin.
        // Apply Kotlin after its Android plugin/build script is configured so the
        // ProfileEncryption.kt source is compiled and visible to ProfileManager.java.
        project.afterEvaluate {
            project.pluginManager.apply("org.jetbrains.kotlin.android")
        }
    }
}
