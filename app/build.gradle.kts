plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "com.screenprojectorai"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.screenprojectorai"
        minSdk = 26
        targetSdk = 35
        versionCode = 2
        versionName = "1.1.0"
    }

    buildFeatures { buildConfig = true }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }
}

dependencies {
    implementation("androidx.core:core-ktx:1.15.0")
    implementation("androidx.activity:activity-ktx:1.10.0")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.7")
    implementation("androidx.media3:media3-exoplayer:1.11.1")
    implementation("androidx.media3:media3-ui:1.11.1")
    implementation("androidx.media3:media3-cast:1.11.1")
    implementation("androidx.media3:media3-session:1.11.1")
    implementation("androidx.fragment:fragment-ktx:1.8.6")
    implementation("org.nanohttpd:nanohttpd:2.3.1")
    implementation("com.google.ar:core:1.47.0")
}
