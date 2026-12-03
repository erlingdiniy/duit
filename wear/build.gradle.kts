// Wear OS companion. Only QA ids are built here (debug = com.diniy.duit, benchmark = com.diniy.duit.bench),
// both signed with this machine's debug key so they pair with the matching phone build over the Data Layer.
// A watch build for production com.diniy.duit.beta would need the production key and is not made here.
plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
}

android {
    namespace = "com.diniy.duit.wear"
    compileSdk = 35
    sourceSets.getByName("main").java.srcDir("../shared-wear/src/main/java")

    defaultConfig {
        applicationId = "com.diniy.duit"
        minSdk = 30
        targetSdk = 34
        versionCode = 12000000
        versionName = "12.0.0"
    }
    buildTypes {
        create("benchmark") {
            signingConfig = signingConfigs.getByName("debug")
            applicationIdSuffix = ".bench"
            isMinifyEnabled = false
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    buildFeatures { compose = true }
}

kotlin { compilerOptions { jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17) } }

dependencies {
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.activity.compose)
    implementation(libs.wear.compose.material)
    implementation(libs.wear.compose.foundation)
    implementation(libs.play.services.wearable)
    implementation(libs.kotlinx.coroutines.play.services)
    testImplementation(libs.junit)
}
