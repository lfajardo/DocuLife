plugins {
    id("com.android.application")
    kotlin("android")
}

android {
    namespace = "com.doculife.app"
    compileSdk = 34

    defaultConfig {
        applicationId = "com.doculife.app"
        minSdk = 26
        targetSdk = 34
        versionCode = 1
        versionName = "1.0"
    }

    buildTypes {
        release {
            isMinifyEnabled = false
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

kotlin {
    jvmToolchain(17)
}
