plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
    id("com.google.devtools.ksp")
}

val ciRunNumber = System.getenv("GITHUB_RUN_NUMBER")
val hayalSigningReady = listOf("HAYALOS_KEYSTORE_PATH", "HAYALOS_STORE_PASSWORD", "HAYALOS_KEY_ALIAS", "HAYALOS_KEY_PASSWORD").all { !System.getenv(it).isNullOrBlank() }

android {
    namespace = "com.hayalos.launcher"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.hayalos.launcher"
        minSdk = 26
        targetSdk = 34
        versionCode = 9 + (ciRunNumber?.toIntOrNull() ?: 0)
        versionName = "4.4.0"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        vectorDrawables { useSupportLibrary = true }
    }

    signingConfigs {
        if (hayalSigningReady) create("release") {
            storeFile = file(System.getenv("HAYALOS_KEYSTORE_PATH")!!)
            storePassword = System.getenv("HAYALOS_STORE_PASSWORD")!!
            keyAlias = System.getenv("HAYALOS_KEY_ALIAS")!!
            keyPassword = System.getenv("HAYALOS_KEY_PASSWORD")!!
            enableV1Signing = true
            enableV2Signing = true
        }
    }
    buildTypes {
        debug {
            applicationIdSuffix = ".debug"
            versionNameSuffix = "-debug.${ciRunNumber ?: "local"}"
            // Keep CI debug updates installable over one another when the persistent signing key is configured.
            if (hayalSigningReady) signingConfig = signingConfigs.getByName("release")
        }
        release {
            versionNameSuffix = ciRunNumber?.let { "-ci.$it" } ?: ""
            if (hayalSigningReady) signingConfig = signingConfigs.getByName("release")
            isMinifyEnabled = false
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
        }
    }
    lint {
        // AGP 8.7 / Kotlin 2.x compatibility workaround for the
        // Lifecycle NullSafeMutableLiveData detector's UAST binary crash.
        disable += "NullSafeMutableLiveData"
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }
    sourceSets["main"].java.srcDir(rootProject.file("component-api/src/main/java"))
    buildFeatures { compose = true; buildConfig = true }
    packaging {
        resources { excludes += "/META-INF/{AL2.0,LGPL2.1}" }
        jniLibs { useLegacyPackaging = false }
    }
}

dependencies {
    // Resumable GitHub release downloads and system-installer handoff are maintained in :updater.
    implementation(project(":updater"))
    implementation(platform("androidx.compose:compose-bom:2025.01.00"))
    implementation("androidx.activity:activity-compose:1.10.0")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-graphics")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.compose.animation:animation")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.7")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.8.7")
    implementation("androidx.work:work-runtime-ktx:2.10.0")
    implementation("androidx.datastore:datastore-preferences:1.1.2")
    implementation("androidx.room:room-runtime:2.8.5")
    implementation("androidx.room:room-ktx:2.8.5")
    ksp("androidx.room:room-compiler:2.8.5")
    implementation("androidx.core:core-ktx:1.15.0")
    implementation("androidx.appcompat:appcompat:1.7.0")
    implementation("androidx.security:security-crypto:1.1.0-alpha06")
    // Verify APK signer certificates directly; Android TV vendor PackageManager APIs can omit archive signatures.
    implementation("com.android.tools.build:apksig:8.7.3")
    // Nuvio-compatible JS plugin engine and its HTML/network bridge.
    implementation("io.github.dokar3:quickjs-kt-android:1.0.0-alpha13")
    implementation("com.google.code.gson:gson:2.10.1")
    implementation("org.jsoup:jsoup:1.17.2")
    implementation("com.squareup.okhttp3:okhttp:4.12.0")
    // Apache-2.0 prebuilt WebRTC core used for consent-based HayCast screen streaming.
    implementation("io.getstream:stream-webrtc-android:1.3.9")
    implementation("org.nanohttpd:nanohttpd:2.3.1")
    implementation("com.google.zxing:core:3.5.3")
    implementation("com.google.mlkit:translate:17.0.3")
    implementation("com.tom-roush:pdfbox-android:2.0.27.0")
    implementation("com.google.mlkit:text-recognition:16.0.1")
    implementation("io.coil-kt:coil-compose:2.7.0")
    implementation("androidx.media3:media3-exoplayer:1.11.1")
    implementation("androidx.media3:media3-exoplayer-hls:1.11.1")
    implementation("androidx.media3:media3-exoplayer-dash:1.11.1")
    implementation("androidx.media3:media3-exoplayer-smoothstreaming:1.11.1")
    implementation("androidx.media3:media3-exoplayer-rtsp:1.11.1")
    implementation("androidx.media3:media3-ui:1.11.1")
    implementation("com.pierfrancescosoffritti.androidyoutubeplayer:core:13.1.0")
    debugImplementation("androidx.compose.ui:ui-tooling")
    debugImplementation("androidx.compose.ui:ui-test-manifest")
    testImplementation("junit:junit:4.13.2")
    androidTestImplementation(platform("androidx.compose:compose-bom:2025.01.00"))
    androidTestImplementation("androidx.compose.ui:ui-test-junit4")
    androidTestImplementation("androidx.test:runner:1.6.2")
    androidTestImplementation("androidx.test.ext:junit:1.2.1")
}
