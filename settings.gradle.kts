
pluginManagement {
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
}

dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)

    repositories {
        google()

        // Google-hosted Maven Central mirror
        maven {
            url = uri("https://maven-central.storage-download.googleapis.com/maven2/")
        }

        mavenCentral()
    }
}

rootProject.name = "LIFTTRACK"
include(":app")
