plugins { alias(libs.plugins.android.library) }
android { namespace = "com.google.vtfx.font.gate.android"; compileSdk = 37; defaultConfig { minSdk = 29 } }
dependencies {
    api(project(":third_party:vtfx:vtfx-font-gate"))
    compileOnly(project(":third_party:vtfx:vtfx-core"))
}
