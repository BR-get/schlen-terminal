plugins {
    alias(libs.plugins.android.library)
    alias(libs.plugins.compose.compiler)
}
android { namespace = "com.google.vtfx.compose"; compileSdk = 37; defaultConfig { minSdk = 29 } }
dependencies {
    api(project(":third_party:vtfx:vtfx-core"))
    api(project(":third_party:vtfx:vtfx-gate"))
    api(project(":third_party:vtfx:vtfx-session"))
    api(project(":third_party:vtfx:vtfx-gate-android"))
    api(project(":third_party:vtfx:vtfx-font"))
    api(project(":third_party:vtfx:vtfx-font-gate"))
    implementation(project(":third_party:vtfx:vtfx-font-gate-android"))
    implementation(project(":third_party:vtfx:vtfx-input"))
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.foundation)
    implementation(libs.androidx.compose.ui)
    testImplementation(libs.junit)
    testImplementation(libs.kotlin.test)
    testImplementation(testFixtures(project(":third_party:vtfx:vtfx-core")))
}
