plugins {
    id("com.android.application")
}

android {
    namespace = "com.sounaks.planethour"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.sounaks.planethour"
        minSdk = 23
        targetSdk = 36
        versionCode = 1
        versionName = "1.0"
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

dependencies {
    implementation(files("libs/ephemera.jar"))
    implementation(files("libs/kotlin-stdlib.jar"))
}
