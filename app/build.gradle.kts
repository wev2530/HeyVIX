plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("com.google.gms.google-services")
}

import java.io.File

val runNumber: Int =
    System.getenv("GITHUB_RUN_NUMBER")?.toIntOrNull() ?: 1

val keystorePath: String? = System.getenv("VIX_KEYSTORE_PATH")
val keystorePassword: String? = System.getenv("VIX_KEYSTORE_PASSWORD")

val useVixKey: Boolean =
    !keystorePath.isNullOrBlank() &&
    !keystorePassword.isNullOrBlank() &&
    File(keystorePath).exists()

android {
    namespace = "com.vix.heyvix"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.vix.heyvix"
        minSdk = 26
        targetSdk = 35
        versionCode = runNumber
        versionName = "1.0.$runNumber"
    }

    signingConfigs {
        if (useVixKey) {
            create("vix") {
                storeFile = File(keystorePath!!)
                storePassword = keystorePassword
                keyAlias = "vix"
                keyPassword = keystorePassword
            }
        }
    }

    buildTypes {
        getByName("debug") {
            if (useVixKey) {
                signingConfig = signingConfigs.getByName("vix")
            }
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
    implementation(platform("com.google.firebase:firebase-bom:35.3.0"))
    implementation("com.google.firebase:firebase-messaging")
}