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
        mavenCentral()
    }
}
rootProject.name = "twinport-sisyphus"
include(":app", ":puzzlescript", ":core", ":twinport-updater", ":twinport-companion-focus", ":twinport-notebook")
