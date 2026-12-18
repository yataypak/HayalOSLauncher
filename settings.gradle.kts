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

include(":speechcomponent", ":gamecomponent")
