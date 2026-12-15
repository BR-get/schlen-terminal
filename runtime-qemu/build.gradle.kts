plugins { alias(libs.plugins.android.library) }

android {
    namespace = "top.schlen.terminal.qemu"
    compileSdk = 37
    defaultConfig { minSdk = 29 }
}

dependencies {
    implementation(project(":runtime-api"))
    implementation(project(":native-runtime"))
    implementation(project(":ipc"))
    implementation(libs.androidx.core.ktx)
    testImplementation(libs.junit)
}
