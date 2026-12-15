plugins {
    alias(libs.plugins.android.library)
}

android {
    namespace = "top.schlen.terminal.runtime"
    compileSdk = 37

    defaultConfig {
        minSdk = 29
    }
}

dependencies {
    implementation(project(":ipc"))
    implementation(project(":runtime-api"))
    implementation(project(":runtime-qemu"))
    implementation(project(":core-model"))
    implementation(project(":credential-store"))
    implementation(project(":agent-core"))
    implementation(project(":plugin-api"))
    implementation(project(":plugin-host"))
    implementation(project(":shizuku-bridge"))
    implementation(project(":native-runtime"))
    implementation(libs.androidx.core.ktx)
    implementation(libs.commons.compress)

    testImplementation(libs.junit)
}
