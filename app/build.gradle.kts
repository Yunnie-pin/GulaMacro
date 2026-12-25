plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
}

// Release signing comes only from environment variables (CI secrets), never from the repo.
val releaseKeystore: String? = System.getenv("GULA_KEYSTORE_FILE")

/** The newest release tag, or 0 in a copy without tags. Only for builds outside the release workflow. */
val lastRelease = providers.exec {
    commandLine("git", "describe", "--tags", "--abbrev=0")
    isIgnoreExitValue = true
}.standardOutput.asText.map { it.trim().removePrefix("v").ifEmpty { "0" } }

android {
    namespace = "id.gulamacro"
    compileSdk {
        version = release(37) { minorApiLevel = 1 }
    }

    defaultConfig {
        applicationId = "id.gulamacro"
        minSdk = 26
        targetSdk = 35
        versionCode = System.getenv("GULA_VERSION_CODE")?.toInt() ?: 1
        versionName = System.getenv("GULA_VERSION_NAME") ?: "${lastRelease.get()}-dev"
    }

    signingConfigs {
        if (releaseKeystore != null) {
            create("release") {
                storeFile = file(releaseKeystore)
                storePassword = System.getenv("GULA_KEYSTORE_PASSWORD")
                keyAlias = System.getenv("GULA_KEY_ALIAS")
                keyPassword = System.getenv("GULA_KEY_PASSWORD")
            }
        }
    }

    buildTypes {
        debug {
            // Installs next to the release app, whose signature and macros it must not touch.
            applicationIdSuffix = ".debug"
        }
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            signingConfig = signingConfigs.findByName("release")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        compose = true
    }

    androidResources {
        generateLocaleConfig = true
    }

    packaging {
        resources.excludes += "/META-INF/{AL2.0,LGPL2.1}"
    }

    dependenciesInfo {
        includeInApk = false
        includeInBundle = false
    }
}

dependencies {
    implementation(platform(libs.compose.bom))
    implementation(libs.androidx.activity.compose)
    implementation(libs.compose.material3)
    implementation(libs.compose.material.icons)
    implementation(libs.kotlinx.coroutines.core)
    implementation(libs.kotlinx.serialization.json)

    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)
}

// MacroTextTest reads these. Without this, Gradle would reuse an old result after they change.
tasks.withType<Test>().configureEach {
    inputs.files(rootProject.files("README.md", "docs/MACRO-FORMAT.md")).withPathSensitivity(PathSensitivity.RELATIVE)
}
