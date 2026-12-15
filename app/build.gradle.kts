plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.compose.compiler)
}

android {
    namespace = "top.schlen.terminal"
    compileSdk = 37

    defaultConfig {
        ndkVersion = "27.0.12077973"
        ndk {
            abiFilters += "arm64-v8a"
        }
        applicationId = "top.schlen.terminal"
        minSdk = 29
        targetSdk = 37
        versionCode = 2
        versionName = "0.2.0"
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    packaging {
        jniLibs.useLegacyPackaging = true
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }
}

dependencies {
    implementation("top.schlen.terminal:ipc")
    implementation("top.schlen.terminal:runtime")
    implementation("top.schlen.terminal:terminal")
    implementation("top.schlen.terminal:agent-core")
    implementation("top.schlen.terminal:plugin-api")
    implementation("top.schlen.terminal:plugin-host")
    implementation("top.schlen.terminal:shizuku-bridge")
    implementation("top.schlen.terminal:native-runtime")

    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.material3.windowsizeclass)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.datastore.preferences)
    implementation(libs.kotlinx.coroutines.android)

    testImplementation(libs.junit)
}
