plugins {
    alias(libs.plugins.kotlin.jvm)
    `java-test-fixtures`
}
kotlin { jvmToolchain(17) }
dependencies {
    implementation(project(":third_party:vtfx:vtfx-core"))
    testImplementation(libs.junit)
    testImplementation(libs.kotlin.test)
    testImplementation(testFixtures(project(":third_party:vtfx:vtfx-core")))
}
