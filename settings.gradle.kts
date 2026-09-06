pluginManagement { repositories { google(); mavenCentral(); gradlePluginPortal() } }
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories { google(); mavenCentral() }
}
rootProject.name = "Pocketloom"
include(":app", ":core:domain", ":core:device-capabilities", ":core:inference", ":core:model-manager", ":core:input", ":core:storage")
