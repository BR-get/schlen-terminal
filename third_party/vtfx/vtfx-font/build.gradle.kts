plugins { alias(libs.plugins.kotlin.jvm) }
kotlin { jvmToolchain(17) }
dependencies {
    api(project(":third_party:vtfx:vtfx-font-gate"))
    testImplementation(libs.junit)
    testImplementation(libs.kotlin.test)
}

