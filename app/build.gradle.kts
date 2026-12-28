import java.io.File

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("com.google.gms.google-services")
}

val runNumber =
    System.getenv("GITHUB_RUN_NUMBER")?.toIntOrNull() ?: 1

val keystorePath = System.getenv("VIX_KEYSTORE_PATH")
val signingStorePassword = System.getenv("VIX_KEYSTORE_PASSWORD")
val signingKeyPassword = System.getenv("VIX_KEY_PASSWORD")

val releaseKeystore = keystorePath?.let { File(it) }

val hasReleaseKey =
    releaseKeystore != null &&
    releaseKeystore.exists() &&
    !signingStorePassword.isNullOrBlank() &&
    !signingKeyPassword.isNullOrBlank()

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
        if (hasReleaseKey) {
            create("vixRelease") {
                storeFile = releaseKeystore!!
                storePassword = signingStorePassword
                keyAlias = "vix"
                keyPassword = signingKeyPassword
            }
        }
    }

    buildTypes {
        getByName("debug")

        getByName("release") {
            isMinifyEnabled = false

            if (hasReleaseKey) {
                signingConfig = signingConfigs.getByName("vixRelease")
            } else {
                throw GradleException(
                    "Permanent VIX release signing credentials are missing."
                )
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