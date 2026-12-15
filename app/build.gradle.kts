plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.compose.compiler)
}

android {
    namespace = "top.schlen.terminal"
    compileSdk = 37

    defaultConfig {
        ndkVersion = "27.0.12077973"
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

    sourceSets {
        getByName("main") {
            jniLibs.srcDir(rootProject.file("prebuilt/qemu"))
            jniLibs.srcDir(rootProject.file("prebuilt/proot"))
            assets.srcDir(rootProject.file("prebuilt/qemu/guest"))
            assets.srcDir(rootProject.file("prebuilt/agent-packages"))
            assets.srcDir(rootProject.file("prebuilt/alpine-extra"))
        }
    }

    packaging {
        jniLibs.useLegacyPackaging = true
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }
}

dependencies {
    implementation(project(":ipc"))
    implementation(project(":runtime"))
    implementation(project(":terminal"))
    implementation(project(":third_party:vtfx:vtfx-compose"))
    implementation(project(":third_party:vtfx:vtfx-session"))
    implementation(project(":third_party:vtfx:vtfx-gate"))
    implementation(project(":agent-core"))
    implementation(project(":plugin-api"))
    implementation(project(":plugin-host"))
    implementation(project(":shizuku-bridge"))
    implementation(project(":native-runtime"))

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
