plugins {
    id("com.android.library")
    id("org.jetbrains.kotlin.android")
}

// Engine-independent pieces shared by every game type: touch-controls setting, notepad, pixel-styled
// panels, companion screen host and per-game companion registry. Meant to move to a shared core
// library when other apps need it (ADR 0013).
android {
    namespace = "io.github.twinportgames.sisyphus.core"
    compileSdk = 36
    buildToolsVersion = "36.0.0"
    defaultConfig { minSdk = 30 }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }
    sourceSets["main"].java.srcDir("src/main/kotlin")
    sourceSets["test"].java.srcDir("src/test/kotlin")
}

dependencies {
    implementation(project(":twinport-notebook"))
    testImplementation("junit:junit:4.13.2")
    testImplementation("org.json:json:20231013") // android.jar org.json is a stub in JVM tests
}
