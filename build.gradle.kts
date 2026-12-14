plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.android.library) apply false
    alias(libs.plugins.kotlin.jvm) apply false
    alias(libs.plugins.compose.compiler) apply false
}

subprojects {
    if (project.path.startsWith(":third_party:vtfx")) {
        tasks.matching { task ->
            task.name in setOf(
                "test",
                "testDebugUnitTest",
                "compileTestKotlin",
                "compileTestJava",
                "compileDebugUnitTestKotlin",
                "compileDebugUnitTestJavaWithJavac",
                "lint",
                "lintDebug",
                "lintRelease",
            )
        }.configureEach {
            enabled = false
        }
    }
}
