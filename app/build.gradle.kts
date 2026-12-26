plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
    id("org.jetbrains.kotlin.plugin.serialization")
}

android {
    namespace = "com.cloudisle.music"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.netease.cloudmusic.iot"
        minSdk = 26
        targetSdk = 35
        versionCode = 68
        versionName = "1.8.23"
        vectorDrawables { useSupportLibrary = true }
    }

    signingConfigs {
        create("cloudisleRelease") {
            val storePath = System.getenv("CLOUDISLE_KEYSTORE")
            if (!storePath.isNullOrBlank()) {
                storeFile = file(storePath)
                storePassword = System.getenv("CLOUDISLE_STORE_PASSWORD") ?: "android"
                keyAlias = System.getenv("CLOUDISLE_KEY_ALIAS") ?: "androiddebugkey"
                keyPassword = System.getenv("CLOUDISLE_KEY_PASSWORD") ?: "android"
                enableV1Signing = true
                enableV2Signing = true
            }
        }
        getByName("debug") {
            enableV1Signing = true
            enableV2Signing = true
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            // 继续使用现有签名，保证可以直接覆盖安装并保留登录/播放数据
            signingConfig = if (!System.getenv("CLOUDISLE_KEYSTORE").isNullOrBlank()) {
                signingConfigs.getByName("cloudisleRelease")
            } else {
                signingConfigs.getByName("debug")
            }
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlinOptions {
        jvmTarget = "17"
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    packaging {
        resources.excludes += "/META-INF/{AL2.0,LGPL2.1}"
    }
}

dependencies {
    implementation(platform("androidx.compose:compose-bom:2024.12.01"))
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")
    debugImplementation("androidx.compose.ui:ui-tooling")

    implementation("androidx.core:core-ktx:1.15.0")
    implementation("androidx.activity:activity-compose:1.9.3")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.8.7")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.8.7")
    implementation("androidx.navigation:navigation-compose:2.8.5")
    implementation("androidx.datastore:datastore-preferences:1.1.1")

    implementation("androidx.media3:media3-exoplayer:1.7.0")
    implementation("androidx.media3:media3-session:1.7.0")
    implementation("androidx.media3:media3-common:1.7.0")
    implementation("androidx.media3:media3-database:1.7.0")

    implementation("io.coil-kt:coil-compose:2.7.0")
    implementation("com.google.zxing:core:3.5.3")
    implementation("com.squareup.okhttp3:okhttp:4.12.0")
    implementation("org.jetbrains.kotlinx:kotlinx-serialization-json:1.7.3")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.9.0")
}
