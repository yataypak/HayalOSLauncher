pluginManagement {
    repositories {
        mavenCentral()
        google()
        gradlePluginPortal()
    }
    resolutionStrategy {
        eachPlugin {
            if (requested.id.id == "com.google.devtools.ksp") {
                useModule("com.google.devtools.ksp:symbol-processing-gradle-plugin:${requested.version}")
            }
        }
    }
}
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        // Maven Central can temporarily rate-limit hosted CI runners; use its mirror first.
        maven("https://maven.aliyun.com/repository/central")
        mavenCentral()
        maven("https://jitpack.io")
    }
}
rootProject.name = "HayalOS"
include(":app")
include(":updater")

// OpenGateVPN's GPL-3.0 OpenVPN engine, pinned as a source submodule.
include(":vpnLib")
project(":vpnLib").projectDir = file("third_party/OpenGateVPN/vpnLib")

// Apply Kotlin to the source VPN module before its Android build script is evaluated.
// Use Gradle's Action overload explicitly; the untyped Kotlin DSL lambda resolves
// to the Groovy Closure overload on some Gradle versions and fails type inference.
gradle.beforeProject(org.gradle.api.Action<org.gradle.api.Project> { project ->
    if (project.name == "vpnLib") {
        project.pluginManager.apply("org.jetbrains.kotlin.android")
    }
})
