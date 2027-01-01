plugins {
    id("com.android.application")
}
android {
    namespace = "pl.catandroid.cybercat"
    compileSdk = 36
    defaultConfig {
        applicationId = "pl.catandroid.cybercat"
        minSdk = 26
        targetSdk = 36
        versionCode = 25
        versionName = "2.4.0"
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

dependencies {
    // Local unit tests only; the app itself stays dependency-free and offline.
    testImplementation("junit:junit:4.13.2")
}
