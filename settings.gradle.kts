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

includeBuild("libs/schlen-runtime-api") {
    dependencySubstitution {
        substitute(module("top.schlen.terminal:runtime-api")).using(project(":runtime-api"))
        substitute(module("top.schlen.terminal:ipc")).using(project(":ipc"))
        substitute(module("top.schlen.terminal:core-model")).using(project(":core-model"))
    }
}
includeBuild("libs/schlen-agent") {
    dependencySubstitution {
        substitute(module("top.schlen.terminal:agent-core")).using(project(":agent-core"))
        substitute(module("top.schlen.terminal:plugin-api")).using(project(":plugin-api"))
        substitute(module("top.schlen.terminal:plugin-host")).using(project(":plugin-host"))
        substitute(module("top.schlen.terminal:shizuku-bridge")).using(project(":shizuku-bridge"))
    }
}
includeBuild("libs/schlen-runtime") {
    dependencySubstitution {
        substitute(module("top.schlen.terminal:runtime")).using(project(":runtime"))
        substitute(module("top.schlen.terminal:runtime-qemu")).using(project(":runtime-qemu"))
        substitute(module("top.schlen.terminal:native-runtime")).using(project(":native-runtime"))
        substitute(module("top.schlen.terminal:credential-store")).using(project(":credential-store"))
    }
}
includeBuild("libs/schlen-terminal-core") {
    dependencySubstitution {
        substitute(module("top.schlen.terminal:terminal")).using(project(":terminal"))
    }
}
