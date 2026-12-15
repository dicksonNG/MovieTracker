import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import org.jetbrains.kotlin.konan.properties.Properties
import kotlin.apply

plugins {
    alias(libs.plugins.androidApplication)
    alias(libs.plugins.composeMultiplatform)
    alias(libs.plugins.composeCompiler)
}

kotlin {
    compilerOptions {
        jvmTarget = JvmTarget.JVM_11
    }
}
dependencies {
    implementation(projects.shared)

    implementation(libs.androidx.activity.compose)

    implementation(libs.compose.uiToolingPreview)
    debugImplementation(libs.compose.uiTooling)
    implementation(libs.koin.android)
}

android {
    namespace = "com.example.movietracker"
    compileSdk = libs.versions.android.compileSdk.get().toInt()
    val localProperties = Properties().apply {
        val localPropertiesFile = rootProject.file("secrets.properties")
        if (localPropertiesFile.exists()) {
            localPropertiesFile.inputStream().use { load(it) }
        }
    }
    val apiKey = localProperties.getProperty("TMDB_API_KEY") ?: "\"\""
    // SerpApi key lives in local.properties (git-ignored), never in source.
    val sdkProperties = Properties().apply {
        val file = rootProject.file("local.properties")
        if (file.exists()) file.inputStream().use { load(it) }
    }
    val serpApiKey = sdkProperties.getProperty("SERPAPI_API_KEY") ?: ""

    buildFeatures{
        buildConfig = true
    }
    defaultConfig {
        applicationId = "com.example.movietracker"
        minSdk = libs.versions.android.minSdk.get().toInt()
        targetSdk = libs.versions.android.targetSdk.get().toInt()
        versionCode = 1
        versionName = "1.0"
        buildConfigField("String","TMDB_API_KEY","\"$apiKey\"")
        buildConfigField("String", "SERPAPI_API_KEY", "\"$serpApiKey\"")
    }
    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }
    buildTypes {
        getByName("release") {
            isMinifyEnabled = false
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
}