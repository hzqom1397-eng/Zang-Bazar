
plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "ir.zangbazar.app"
    compileSdk = 35

    defaultConfig {
        applicationId = "ir.zangbazar.app.v2"
        minSdk = 23
        targetSdk = 35
        versionCode = 3
        versionName = "2.2"
    }

    signingConfigs {
        create("release") {
            storeFile = file("zang-bazar-release.jks")
            storePassword = System.getenv("KEYSTORE_PASSWORD")
            keyAlias = "zangbazar"
            keyPassword = System.getenv("KEYSTORE_PASSWORD")
        }
    }

    buildTypes {
        release {
            signingConfig = signingConfigs.getByName("release")
            isMinifyEnabled = false
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlinOptions {
        jvmTarget = "17"
    }
}

dependencies {
    implementation("androidx.work:work-runtime-ktx:2.10.0")
    implementation("androidx.core:core-ktx:1.15.0")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.9.0")
}
