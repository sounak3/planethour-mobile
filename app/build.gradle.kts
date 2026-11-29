plugins {
    id("com.android.application")
}

val planetHourVersionCode = project.findProperty("planethour.versionCode")
    ?.toString()?.toIntOrNull() ?: 1
val planetHourVersionName = project.findProperty("planethour.versionName")
    ?.toString() ?: "1.0.0"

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
}

dependencies {
    implementation(files("libs/ephemera.jar"))
}
