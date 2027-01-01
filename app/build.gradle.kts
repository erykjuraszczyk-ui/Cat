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
        versionCode = 11
        versionName = "1.0.0"
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}
