pluginManagement {
    repositories {
        maven { url = uri("https://mirrors.cloud.tencent.com/nexus/repository/gradle-plugins/") }
        maven { url = uri("https://maven.aliyun.com/repository/gradle-plugin") }
        google()
        mavenCentral()
        gradlePluginPortal()
    }
}

dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        maven { url = uri("https://mirrors.cloud.tencent.com/nexus/repository/maven-public/") }
        maven { url = uri("https://maven.aliyun.com/repository/public") }
        google()
        mavenCentral()
    }
}

rootProject.name = "SchlenTerminal"
include(":app")
include(":ipc")
include(":runtime")
include(":core-model")
include(":credential-store")
include(":terminal")
include(":agent-core")
include(":plugin-api")
include(":plugin-host")
include(":shizuku-bridge")
include(":native-runtime")
include(":runtime-api")
include(":runtime-qemu")
include(":third_party:vtfx:vtfx-core")
include(":third_party:vtfx:vtfx-input")
include(":third_party:vtfx:vtfx-gate")
include(":third_party:vtfx:vtfx-gate-android")
include(":third_party:vtfx:vtfx-session")
include(":third_party:vtfx:vtfx-compose")
include(":third_party:vtfx:vtfx-font")
include(":third_party:vtfx:vtfx-font-gate")
include(":third_party:vtfx:vtfx-font-gate-android")
