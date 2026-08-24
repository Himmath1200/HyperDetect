import java.io.FileInputStream
import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.google.services)
}

/**
 * Loads `.env` from the repository root into a [Properties] bag.
 *
 * Secrets never live in source: they are read at build time and injected into
 * `BuildConfig`, so the Kotlin code only ever sees `BuildConfig.GEMINI_API_KEY`.
 * A missing `.env` is not fatal — the app boots into a clearly-labelled
 * "credentials not configured" state instead of crashing.
 */
fun loadEnv(): Properties {
    val props = Properties()
    val envFile = rootProject.file(".env")
    if (envFile.exists()) {
        FileInputStream(envFile).use { stream ->
            stream.bufferedReader().forEachLine { rawLine ->
                val line = rawLine.trim()
                if (line.isEmpty() || line.startsWith("#")) return@forEachLine
                val separator = line.indexOf('=')
                if (separator <= 0) return@forEachLine
                val key = line.substring(0, separator).trim()
                val value = line.substring(separator + 1).trim().trim('"', '\'')
                props[key] = value
            }
        }
    } else {
        logger.warn("HyperDetect: no .env found at ${envFile.absolutePath}. Copy .env.example to .env.")
    }
    return props
}

val env = loadEnv()

fun envOr(key: String, fallback: String = ""): String =
    (System.getenv(key) ?: env.getProperty(key) ?: fallback)

/** Wraps a value so it can be pasted straight into generated Java source. */
fun quoted(value: String): String = "\"" + value.replace("\\", "\\\\").replace("\"", "\\\"") + "\""

android {
    namespace = "com.mevonics.hyperdetect"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.mevonics.hyperdetect"
        minSdk = 26
        targetSdk = 35
        versionCode = 1
        versionName = "4.0.2"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        vectorDrawables.useSupportLibrary = true

        // ---- Credentials injected from .env -------------------------------
        buildConfigField("String", "GEMINI_API_KEY", quoted(envOr("GEMINI_API_KEY")))
        buildConfigField("String", "GEMINI_MODEL", quoted(envOr("GEMINI_MODEL", "gemini-2.0-flash")))
        buildConfigField("String", "GEMINI_BASE_URL", quoted(envOr("GEMINI_BASE_URL", "https://generativelanguage.googleapis.com/")))
        buildConfigField("String", "FIREBASE_PROJECT_ID", quoted(envOr("FIREBASE_PROJECT_ID")))
        buildConfigField("String", "FIREBASE_STORAGE_BUCKET", quoted(envOr("FIREBASE_STORAGE_BUCKET")))
        buildConfigField("String", "MODEL_ASSET_NAME", quoted(envOr("MODEL_ASSET_NAME", "hyperdetect_yolov8.tflite")))
        buildConfigField("String", "LABELS_ASSET_NAME", quoted(envOr("LABELS_ASSET_NAME", "labels.txt")))
        buildConfigField("int", "MODEL_INPUT_SIZE", envOr("MODEL_INPUT_SIZE", "640"))
        buildConfigField("float", "DEFAULT_CONFIDENCE_THRESHOLD", envOr("DEFAULT_CONFIDENCE_THRESHOLD", "0.40") + "f")
        buildConfigField("float", "DEFAULT_IOU_THRESHOLD", envOr("DEFAULT_IOU_THRESHOLD", "0.45") + "f")
    }

    signingConfigs {
        // Release signing is opt-in: if the keystore properties are absent from
        // .env we fall back to the debug key so `assembleRelease` still produces
        // an installable APK for demos.
        create("release") {
            val storePath = envOr("RELEASE_STORE_FILE")
            if (storePath.isNotBlank() && rootProject.file(storePath).exists()) {
                storeFile = rootProject.file(storePath)
                storePassword = envOr("RELEASE_STORE_PASSWORD")
                keyAlias = envOr("RELEASE_KEY_ALIAS")
                keyPassword = envOr("RELEASE_KEY_PASSWORD")
            }
        }
    }

    buildTypes {
        debug {
            applicationIdSuffix = ".debug"
            isMinifyEnabled = false
        }
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            val releaseSigning = signingConfigs.getByName("release")
            signingConfig = if (releaseSigning.storeFile != null) {
                releaseSigning
            } else {
                signingConfigs.getByName("debug")
            }
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
        isCoreLibraryDesugaringEnabled = false
    }

    kotlinOptions {
        jvmTarget = "17"
        freeCompilerArgs += listOf("-opt-in=kotlin.RequiresOptIn")
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
            excludes += "/META-INF/DEPENDENCIES"
        }
    }

    androidResources {
        // .tflite models must never be compressed or the interpreter cannot mmap them.
        noCompress += listOf("tflite", "lite")
    }

    lint {
        abortOnError = false
        checkReleaseBuilds = false
    }
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.activity.compose)

    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.material.icons.extended)
    implementation(libs.androidx.navigation.compose)
    debugImplementation(libs.androidx.compose.ui.tooling)

    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.kotlinx.coroutines.play.services)
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.androidx.datastore.preferences)

    implementation(platform(libs.firebase.bom))
    implementation(libs.firebase.auth)
    implementation(libs.firebase.firestore)
    implementation(libs.firebase.storage)
    implementation(libs.firebase.analytics)

    implementation(libs.tensorflow.lite)
    implementation(libs.tensorflow.lite.gpu)
    // GpuDelegateFactory.Options — returned by CompatibilityList.bestOptionsForThisDevice()
    // — lives in the gpu-api artifact, not in tensorflow-lite-gpu itself.
    implementation(libs.tensorflow.lite.gpu.api)
    implementation(libs.tensorflow.lite.support)

    implementation(libs.camera.core)
    implementation(libs.camera.camera2)
    implementation(libs.camera.lifecycle)
    implementation(libs.camera.view)

    implementation(libs.coil.compose)

    implementation(libs.retrofit)
    implementation(libs.retrofit.scalars)
    implementation(libs.okhttp)
    implementation(libs.okhttp.logging)

    // MainActivity extends FragmentActivity so BiometricPrompt can attach.
    implementation(libs.androidx.fragment.ktx)
    implementation(libs.androidx.biometric)
    implementation(libs.play.services.location)
    implementation(libs.accompanist.permissions)
    implementation(libs.androidx.exifinterface)

    testImplementation(libs.junit)
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
}
