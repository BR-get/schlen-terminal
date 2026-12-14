plugins {
    alias(libs.plugins.kotlin.jvm)
    `java-test-fixtures`
}
kotlin { jvmToolchain(17) }
dependencies {
    testImplementation(libs.junit)
    testImplementation(libs.kotlin.test)
}
