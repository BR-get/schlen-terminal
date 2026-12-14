plugins {
    alias(libs.plugins.android.library)
}

android {
    namespace = "top.schlen.terminal.ipc"
    compileSdk = 37

    defaultConfig {
        minSdk = 29
    }

    buildFeatures {
        aidl = true
        buildConfig = true
    }
}

dependencies {
    testImplementation(libs.junit)
}
