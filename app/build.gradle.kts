plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

// Release signing (ADR 0006): one Twinport key for every app. Each value comes from ~/.gradle/gradle.properties or from an
// environment variable of the same name; nothing about the key lives in this repo.
fun twinportSigningValue(name: String): String? =
    (providers.gradleProperty(name).orNull ?: providers.environmentVariable(name).orNull)?.takeIf { it.isNotBlank() }
val twinportKeystore = twinportSigningValue("TWINPORT_KEYSTORE")
val twinportKeyAlias = twinportSigningValue("TWINPORT_KEY_ALIAS")
val twinportStorePassword = twinportSigningValue("TWINPORT_STORE_PASSWORD")
val twinportKeyPassword = twinportSigningValue("TWINPORT_KEY_PASSWORD")
val twinportCanSign = listOf(twinportKeystore, twinportKeyAlias, twinportStorePassword, twinportKeyPassword).all { it != null } &&
    file(twinportKeystore!!).isFile

android {
    namespace = "io.github.twinportgames.sisyphus"
    compileSdk = 36
    buildToolsVersion = "36.0.0"
    defaultConfig {
        applicationId = "io.github.twinportgames.sisyphus"
        minSdk = 30
        targetSdk = 36
        versionCode = 3
        versionName = "0.2.1"
        buildConfigField("String", "UPDATE_API_BASE", "null")
        ndk { abiFilters += "arm64-v8a" }
    }
    signingConfigs {
        if (twinportCanSign) {
            create("release") {
                storeFile = file(twinportKeystore!!)
                keyAlias = twinportKeyAlias
                storePassword = twinportStorePassword
                keyPassword = twinportKeyPassword
            }
        }
    }
    buildTypes {
        release {
            isDebuggable = false
            isMinifyEnabled = false
            // Without the signing properties the release APK is left unsigned (the build still succeeds).
            signingConfigs.findByName("release")?.let { signingConfig = it }
        }
        // Update-flow test only (ADR 0021): a separate, debuggable app id signed with the series key, so the shared updater can
        // be run against the local test server without touching the installed Sisyphus. Never released.
        create("updtest") {
            initWith(getByName("debug"))
            applicationIdSuffix = ".updtest"
            buildConfigField("String", "UPDATE_API_BASE", "\"http://127.0.0.1:8000\"")
            isDebuggable = true
            matchingFallbacks += listOf("debug")
            signingConfigs.findByName("release")?.let { signingConfig = it }
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    buildFeatures { buildConfig = true }
    kotlinOptions { jvmTarget = "17" }
    sourceSets["main"].java.srcDir("src/main/kotlin")
    sourceSets["test"].java.srcDir("src/test/kotlin")
}

dependencies {
    implementation(project(":puzzlescript"))
    implementation(project(":core"))
    implementation(project(":twinport-updater"))
    implementation(project(":twinport-companion-focus"))
    implementation(project(":twinport-notebook")) // DeleteConfirm for the launcher's delete
    implementation("androidx.drawerlayout:drawerlayout:1.1.1")
    testImplementation("junit:junit:4.13.2")
    testImplementation("org.json:json:20231013")
}

if (!twinportCanSign) {
    gradle.taskGraph.whenReady {
        if (allTasks.any { it.path.startsWith(":app:") && (it.name == "assembleRelease" || it.name == "packageRelease") }) {
            logger.warn(
                "\nTwinport: release signing is not configured, so the release APK will be UNSIGNED and cannot be installed.\n" +
                    "  Set TWINPORT_KEYSTORE, TWINPORT_KEY_ALIAS, TWINPORT_STORE_PASSWORD and TWINPORT_KEY_PASSWORD in ~/.gradle/gradle.properties\n" +
                    "  (or as environment variables).\n",
            )
        }
    }
}

// Update-flow test: build an older "installed" copy with -PupdtestVersionCode=1, then the normal one as the offered update.
providers.gradleProperty("updtestVersionCode").orNull?.toInt()?.let { code ->
    androidComponents.onVariants(androidComponents.selector().withBuildType("updtest")) { v ->
        v.outputs.forEach { it.versionCode.set(code) }
    }
}
