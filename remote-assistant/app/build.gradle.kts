plugins { id("com.android.application") }

android {
    namespace = "com.velocity.remoteassistant"
    compileSdk = 36
    defaultConfig {
        applicationId = "com.velocity.remoteassistant"
        minSdk = 24
        targetSdk = 35
        versionCode = 1
        versionName = "1.0.0"
    }
}

dependencies {
    implementation("dev.rikka.shizuku:api:13.1.5")
}
