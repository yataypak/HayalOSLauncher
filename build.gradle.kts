plugins {
    id("com.android.application") version "8.7.3" apply false
    id("org.jetbrains.kotlin.android") version "2.2.10" apply false
    id("org.jetbrains.kotlin.plugin.compose") version "2.2.10" apply false
    id("com.google.devtools.ksp") version "2.2.10-2.0.2" apply false
}

subprojects {
    // OpenGateVPN ships ProfileEncryption.kt; ensure its Android library module
    // compiles Kotlin sources before Java classes that reference it.
    pluginManager.withPlugin("com.android.library") {
        if (name == "vpnLib") pluginManager.apply("org.jetbrains.kotlin.android")
    }
}
