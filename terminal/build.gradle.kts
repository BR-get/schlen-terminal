plugins {
    alias(libs.plugins.android.library)
}

android {
    namespace = "top.schlen.terminal.terminal"
    compileSdk = 37

    defaultConfig {
        minSdk = 29
    }
}

dependencies {
    api(project(":third_party:vtfx:vtfx-compose"))
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.foundation)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.core.ktx)
    testImplementation(libs.junit)
}
