plugins {
    id("com.android.library")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "io.github.twinportgames.notebook"
    compileSdk = 36
    buildToolsVersion = "36.0.0"
    defaultConfig { minSdk = 30 }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }
}

dependencies {
    // No runtime dependencies and no Android classes beyond org.json (part of the platform): the whole module is JVM-tested.
    testImplementation("junit:junit:4.13.2")
    testImplementation("org.json:json:20231013")
}
