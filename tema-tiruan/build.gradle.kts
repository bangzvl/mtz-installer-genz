plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

// Pengganti aplikasi Tema Xiaomi di emulator. Hanya untuk uji, tidak pernah dirilis.
android {
    namespace = "com.android.thememanager"
    compileSdk = 35
    defaultConfig {
        applicationId = "com.android.thememanager"
        minSdk = 29
        targetSdk = 29
    }
    flavorDimensions += "pintu"
    productFlavors {
        create("terbuka") { versionName = "3.0.5.6"; versionCode = 1; manifestPlaceholders["pintu"] = "true" }
        create("hilang") { versionName = "4.0.0.1"; versionCode = 1; manifestPlaceholders["pintu"] = "false" }
        create("terkunci") { versionName = "3.0.6.8"; versionCode = 1; manifestPlaceholders["pintu"] = "false" }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }
}
