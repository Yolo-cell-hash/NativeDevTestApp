pluginManagement {
    repositories {
        google {
            content {
                includeGroupByRegex("com\\.android.*")
                includeGroupByRegex("com\\.google.*")
                includeGroupByRegex("androidx.*")
            }
        }
        mavenCentral()
        gradlePluginPortal()
    }
}

dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.PREFER_SETTINGS)
    repositories {
        google()
        mavenCentral()
        maven ( url = "https://jitpack.io" )
        maven("https://storage.googleapis.com/download.flutter.io")
        maven(url = "C:/Users/admin/StudioProjects/vdp-sdk/build/host/outputs/repo")

    }
}


rootProject.name = "Dev App"
include(":app")