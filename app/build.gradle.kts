plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
}

android {
    namespace = "com.azantime.tv"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.azantime.tv"
        minSdk = 34
        targetSdk = 34
        versionCode = 1
        versionName = "0.1"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }
    buildTypes {
        // What goes on the TV: optimised and shrunk, which matters on a set with under 2 GB of memory. Signed with the
        // debug key, because it is installed by hand and never published.
        create("tv") {
            initWith(getByName("release"))
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            signingConfig = signingConfigs.getByName("debug")
            matchingFallbacks += "release"
        }
    }
    buildFeatures { compose = true }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

kotlin { compilerOptions { jvmTarget = org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17 } }

dependencies {
    implementation(platform(libs.compose.bom))
    implementation(libs.compose.ui)
    implementation(libs.compose.foundation)
    implementation(libs.media3.exoplayer)
    implementation(libs.media3.hls)
    implementation(libs.coroutines)
    implementation(libs.androidx.core)
    implementation(libs.activity.compose)
    implementation(libs.adhan)

    testImplementation(libs.junit)
    testImplementation(libs.json)
    androidTestImplementation(libs.androidx.test.runner)
    androidTestImplementation(libs.androidx.junit)
}

// The on-device tests erase the app's settings, and Gradle removes the app afterwards. Run on a real TV they wipe
// its setup, so they only run when ANDROID_SERIAL names an emulator.
tasks.matching { it.name.startsWith("connected") && it.name.endsWith("AndroidTest") }.configureEach {
    doFirst {
        val serial = System.getenv("ANDROID_SERIAL").orEmpty()
        check(serial.startsWith("emulator-")) {
            "Set ANDROID_SERIAL to an emulator, for example ANDROID_SERIAL=emulator-5554. " +
                "These tests erase the app's settings and remove the app, so they must never run on a real TV."
        }
    }
}
