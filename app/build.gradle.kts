plugins {
    id("com.android.application")
}

val planetHourVersionCode = project.findProperty("planethour.versionCode")
    ?.toString()?.toIntOrNull() ?: 1
val planetHourVersionName = project.findProperty("planethour.versionName")
    ?.toString() ?: "1.0.0"
val uploadKeystorePath = System.getenv("ANDROID_UPLOAD_KEYSTORE")
val uploadKeystorePassword = System.getenv("ANDROID_UPLOAD_STORE_PASSWORD")
val uploadKeyAlias = System.getenv("ANDROID_UPLOAD_KEY_ALIAS")
val uploadKeyPassword = System.getenv("ANDROID_UPLOAD_KEY_PASSWORD")

android {
    namespace = "com.sounaks.planethour"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.sounaks.planethour"
        minSdk = 23
        targetSdk = 36
        versionCode = planetHourVersionCode
        versionName = planetHourVersionName
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    signingConfigs {
        create("release") {
            if (!uploadKeystorePath.isNullOrBlank()) {
                storeFile = file(uploadKeystorePath)
                storePassword = uploadKeystorePassword
                keyAlias = uploadKeyAlias
                keyPassword = uploadKeyPassword
            }
        }
    }

    buildTypes {
        getByName("release") {
            if (!uploadKeystorePath.isNullOrBlank()) {
                signingConfig = signingConfigs.getByName("release")
            }
        }
    }
}

dependencies {
    implementation(files("libs/ephemera.jar"))
}
