import java.util.Properties

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
    id("org.jetbrains.kotlin.plugin.serialization")
}

// Release imzası: proje kökündeki release-signing.properties (repo dışı, izin 600) varsa okunur.
// Dosya yoksa "release" signingConfig tanımlanmaz; release çıktısı imzasız kalır, debug etkilenmez.
val releaseImzaDosyasi = rootProject.file("release-signing.properties")
val releaseImzaOzellikleri = Properties().apply {
    if (releaseImzaDosyasi.isFile) {
        releaseImzaDosyasi.inputStream().use { load(it) }
    }
}

android {
    namespace = "com.huseyin.durak46"
    compileSdk = 35

    signingConfigs {
        create("debugLocal") {
            storeFile = rootProject.file("debug.keystore")
            storePassword = "android"
            keyAlias = "androiddebugkey"
            keyPassword = "android"
        }
        if (releaseImzaDosyasi.isFile) {
            create("release") {
                storeFile = rootProject.file(releaseImzaOzellikleri.getProperty("storeFile"))
                storePassword = releaseImzaOzellikleri.getProperty("storePassword")
                keyAlias = releaseImzaOzellikleri.getProperty("keyAlias")
                keyPassword = releaseImzaOzellikleri.getProperty("keyPassword")
            }
        }
    }

    defaultConfig {
        applicationId = "com.huseyin.durak46"
        minSdk = 26
        targetSdk = 35
        versionCode = 11
        versionName = "1.4.3"
        ndk {
            // Yalnız arm64-v8a (Redmi Note 13); x86/x86_64 emülatör ABI'leri pakete alınmaz.
            abiFilters += listOf("arm64-v8a")
        }
    }

    buildTypes {
        debug {
            signingConfig = signingConfigs.getByName("debugLocal")
        }
        release {
            isDebuggable = false
            isMinifyEnabled = true
            isShrinkResources = true
            if (releaseImzaDosyasi.isFile) {
                signingConfig = signingConfigs.getByName("release")
            }
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions {
        jvmTarget = "17"
    }
    buildFeatures {
        compose = true
    }
    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }
}

dependencies {
    implementation("androidx.core:core-ktx:1.13.1")
    implementation("androidx.activity:activity-compose:1.9.3")
    implementation(platform("androidx.compose:compose-bom:2024.10.01"))
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-graphics")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.6")
    implementation("com.squareup.okhttp3:okhttp:4.12.0")
    implementation("org.jetbrains.kotlinx:kotlinx-serialization-json:1.7.3")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.9.0")
    implementation("androidx.work:work-runtime-ktx:2.10.5")
    implementation("org.maplibre.gl:android-sdk:13.0.1")
    debugImplementation("androidx.compose.ui:ui-tooling")
    testImplementation("junit:junit:4.13.2")
}
