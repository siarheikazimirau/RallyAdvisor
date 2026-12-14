plugins {
    alias(libs.plugins.androidApplication)
    alias(libs.plugins.kotlinAndroid)
    alias(libs.plugins.composeCompiler)
}

android {
    namespace = "com.kazimirau.rallyadvisor.android"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.kazimirau.rallyadvisor"
        minSdk = 24
        targetSdk = 36
        versionCode = 23
        versionName = "0.6.1"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    // Upload key for Google Play. The keystore stays outside the repository; the path, alias and
    // password come from environment variables (see the build script in dev/bash). Without them
    // the release build is simply left unsigned, so debug builds and tests are unaffected.
    val uploadKeystore = System.getenv("RALLY_KEYSTORE_FILE")
    val uploadPassword = System.getenv("RALLY_KEYSTORE_PASSWORD")
    if (uploadKeystore != null && uploadPassword != null) {
        signingConfigs {
            create("release") {
                storeFile = file(uploadKeystore)
                storePassword = uploadPassword
                keyAlias = System.getenv("RALLY_KEY_ALIAS") ?: "upload"
                keyPassword = uploadPassword
            }
        }
        buildTypes {
            getByName("release") {
                signingConfig = signingConfigs.getByName("release")
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"))
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        compose = true
    }

    kotlinOptions {
        jvmTarget = "17"
    }
}

dependencies {
    implementation(project(":shared"))
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.kotlinx.coroutines.android)

    androidTestImplementation(libs.androidx.test.runner)
    androidTestImplementation(libs.androidx.test.ext.junit)
    androidTestImplementation(libs.kotlinx.coroutines.core)
}
