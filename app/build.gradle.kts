import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    id("com.google.gms.google-services")
}

// Baca API key dari local.properties (tidak di-commit) atau gradle.properties
val localProperties = Properties().apply {
    val localPropsFile = rootProject.file("local.properties")
    if (localPropsFile.exists()) {
        localPropsFile.inputStream().use { load(it) }
    }
}

fun secretKey(name: String, fallback: String = ""): String =
    (localProperties.getProperty(name) ?: providers.gradleProperty(name).orNull ?: fallback).trim()

fun buildConfigString(value: String): String =
    "\"" + value.replace("\\", "\\\\").replace("\"", "\\\"") + "\""

android {
    namespace = "com.example.behealthy"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.example.behealthy"
        minSdk = 24
        targetSdk = 36
        versionCode = 1
        versionName = "1.0"
        // API key diambil dari local.properties / gradle.properties (tidak hardcode)
        buildConfigField("String", "GEMINI_API_KEY", "\"${secretKey("GEMINI_API_KEY")}\"")
        buildConfigField("String", "NEWS_API_KEY", "\"${secretKey("NEWS_API_KEY")}\"")
        buildConfigField("String", "GROQ_API_KEY", "\"${secretKey("GROQ_API_KEY")}\"")
        buildConfigField("String", "GROQ_MODEL", "\"${secretKey("GROQ_MODEL", "qwen/qwen3.8-27b")}\"")
        buildConfigField("String", "MIDTRANS_CLIENT_KEY", "\"${secretKey("MIDTRANS_CLIENT_KEY")}\"")
        buildConfigField("String", "MIDTRANS_SERVER_KEY", "\"${secretKey("MIDTRANS_SERVER_KEY")}\"")
        buildConfigField("String", "GEMINI_SECOND_API_KEY", "\"${secretKey("GEMINI_SECOND_API_KEY")}\"")
        buildConfigField("String", "GEMINI_MODEL", "\"${secretKey("GEMINI_MODEL", "gemini-3.8-flash")}\"")
        buildConfigField(
            "String",
            "CAPTCHA_SERVER_URL",
            buildConfigString(secretKey("CAPTCHA_SERVER_URL"))
        )



        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }

    buildFeatures {
        viewBinding = true
        buildConfig = true
    }

    packaging {
        resources {
            excludes += "META-INF/LICENSE.md"
            excludes += "META-INF/LICENSE.txt"
            excludes += "META-INF/NOTICE.md"
            excludes += "META-INF/NOTICE.txt"
        }
    }
}

dependencies {

    implementation(libs.appcompat)
    implementation(libs.material)
    implementation(libs.activity)
    implementation(libs.constraintlayout)
    implementation(libs.navigation.fragment)
    implementation(libs.navigation.ui)
    implementation(libs.generativeai)
    testImplementation(libs.junit)
    androidTestImplementation(libs.ext.junit)
    androidTestImplementation(libs.espresso.core)
    implementation("com.google.firebase:firebase-auth:22.3.1")
// Untuk login
    implementation("com.google.firebase:firebase-firestore:24.10.3")
// Database
    implementation("com.squareup.retrofit2:retrofit:2.9.0")
// Untuk API News
    implementation("com.squareup.retrofit2:converter-gson:2.9.0")
    implementation("androidx.recyclerview:recyclerview:1.3.2")
// Untuk list
// Material Design
    implementation("com.google.android.material:material:1.12.0")
// atau versi terbaru
    implementation("androidx.constraintlayout:constraintlayout:2.1.4")
    implementation("androidx.navigation:navigation-fragment-ktx:2.7.7")
    implementation("androidx.navigation:navigation-ui-ktx:2.7.7")

    implementation ("com.github.bumptech.glide:glide:4.16.0")
    annotationProcessor ("com.github.bumptech.glide:compiler:4.16.0")  // optional untuk generated API

    implementation ("com.google.firebase:firebase-firestore")
    implementation(platform("com.google.firebase:firebase-bom:34.10.0"))
    implementation("com.google.firebase:firebase-analytics")
    implementation("com.google.android.gms:play-services-auth:20.7.0")

    // Retrofit for Groq API
    implementation("com.squareup.retrofit2:retrofit:2.9.0")
    implementation("com.squareup.retrofit2:converter-gson:2.9.0")
    implementation("com.squareup.okhttp3:logging-interceptor:4.12.0")
    implementation("com.squareup.okhttp3:okhttp:4.12.0")

    // Midtrans UI Kit (Snap checkout) - Sandbox
    implementation("com.midtrans:uikit:2.5.0-SANDBOX")

    // ZXing core - generate QR code untuk struk
    implementation("com.google.zxing:core:3.5.3")

    // JavaMail untuk kirim OTP email saat registrasi
    implementation("com.sun.mail:android-mail:1.6.7")
    implementation("com.sun.mail:android-activation:1.6.7")
}
