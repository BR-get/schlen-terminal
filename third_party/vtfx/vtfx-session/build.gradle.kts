plugins {
    alias(libs.plugins.kotlin.jvm)
    `java-test-fixtures`
}
kotlin { jvmToolchain(17) }
dependencies {
    api(project(":third_party:vtfx:vtfx-core"))
    api(project(":third_party:vtfx:vtfx-gate"))
    api(project(":third_party:vtfx:vtfx-input"))
    testImplementation(libs.junit)
    testImplementation(libs.kotlin.test)
    testImplementation(testFixtures(project(":third_party:vtfx:vtfx-core")))
}
