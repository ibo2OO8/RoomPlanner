import java.util.Properties

// Настройки ИИ берутся из local.properties (файл не попадает в git):
//   ai.apiKey=...        ключ Gemini API из Google AI Studio
//   ai.model=...         модель для режима «Лучше», можно несколько через запятую (актуальные имена смотрите в AI Studio)
//   ai.fastModel=...     быстрая лёгкая модель для режима «Быстро» (по умолчанию gemini-3.5-flash-lite)
//   ai.baseUrl=...       адрес API или своего прокси (по умолчанию официальный адрес Google)
val localProperties = Properties().apply {
    val file = rootProject.file("local.properties")
    if (file.exists()) file.inputStream().use { load(it) }
}

fun localProp(name: String, default: String = ""): String =
    (localProperties.getProperty(name) ?: default).trim()
        .replace("\\", "\\\\").replace("\"", "\\\"")

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.ksp)
}

android {
    namespace = "com.ibrohimapk3.roomplanner"
    compileSdk {
        version = release(37) {
            minorApiLevel = 1
        }
    }

    defaultConfig {
        applicationId = "com.ibrohimapk3.roomplanner"
        minSdk = 26
        targetSdk = 36
        versionCode = 1
        versionName = "1.0"

        buildConfigField("String", "AI_BASE_URL", "\"${localProp("ai.baseUrl", "https://generativelanguage.googleapis.com/v1beta")}\"")
        buildConfigField("String", "AI_MODEL", "\"${localProp("ai.model", "gemini-3.8-flash,gemini-3.6-flash,gemini-3.5-flash-lite")}\"")
        buildConfigField("String", "AI_FAST_MODEL", "\"${localProp("ai.fastModel", "gemini-3.5-flash-lite")}\"")
        buildConfigField("String", "AI_API_KEY", "\"${localProp("ai.apiKey")}\"")

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildTypes {
        release {
            optimization {
                enable = false
            }
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    buildFeatures {
        buildConfig = true
        compose = true
    }
}

dependencies {
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.material.icons.extended)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.sceneview)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.navigation.compose)
    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.room.ktx)
    ksp(libs.androidx.room.compiler)
    implementation(libs.kotlinx.serialization.json)
    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.junit)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
    debugImplementation(libs.androidx.compose.ui.tooling)
}
