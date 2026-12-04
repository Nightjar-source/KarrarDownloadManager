pluginManagement {
    repositories {
        google()
        gradlePluginPortal()
        mavenCentral()
    }
}

dependencyResolutionManagement {
    repositories {
        google()
        mavenCentral()
    }
}

rootProject.name = "KarrarDownloadManager"
include(":app")
include(":karrar-downloader")
// Fresh Karrar project: no legacy modules, no poc-extraction, no old build outputs.
