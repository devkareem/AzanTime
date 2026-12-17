plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
}

// A development tool only: it plays sound like a video app and logs how it is interrupted. Never installed on the TV.
android {
    namespace = "com.azantime.testplayer"
    compileSdk = 35
    defaultConfig { applicationId = "com.azantime.testplayer"; minSdk = 34; targetSdk = 34 }
    compileOptions { sourceCompatibility = JavaVersion.VERSION_17; targetCompatibility = JavaVersion.VERSION_17 }
    // Emulator only, so it needs no launcher banner.
    lint { disable += "MissingTvBanner" }
}

kotlin { compilerOptions { jvmTarget = org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17 } }
