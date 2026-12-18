plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

val signingReady = listOf("HAYALOS_KEYSTORE_PATH", "HAYALOS_STORE_PASSWORD", "HAYALOS_KEY_ALIAS", "HAYALOS_KEY_PASSWORD").all { !System.getenv(it).isNullOrBlank() }
android {
    namespace = "com.hayalos.components.speech"
    compileSdk = 36
    defaultConfig {
        applicationId = "com.hayalos.launcher.component.speech"
        minSdk = 26
        targetSdk = 34
        versionCode = 1
        versionName = "1.0"
    }
    signingConfigs {
        if (signingReady) create("release") {
            storeFile = file(System.getenv("HAYALOS_KEYSTORE_PATH")!!)
            storePassword = System.getenv("HAYALOS_STORE_PASSWORD")!!
            keyAlias = System.getenv("HAYALOS_KEY_ALIAS")!!
            keyPassword = System.getenv("HAYALOS_KEY_PASSWORD")!!
        }
    }
    buildTypes {
        release {
            if (signingReady) signingConfig = signingConfigs.getByName("release")
            isMinifyEnabled = false
        }
    }
    sourceSets["main"].java.srcDir(rootProject.file("component-api/src/main/java"))
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }
    packaging {
        resources { excludes += "/META-INF/{AL2.0,LGPL2.1}" }
        jniLibs { useLegacyPackaging = true }
    }
}
dependencies {
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.7")
    implementation("com.alphacephei:vosk-android:0.3.47")
    implementation("net.java.dev.jna:jna:5.13.0@aar")
}
