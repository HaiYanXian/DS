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
rootProject.name = "ds-toolbox"
include(
    ":app",
    ":core:common",
    ":core:data",
    ":core:designsystem",
    ":feature:home",
    ":feature:games",
    ":feature:tools",
    ":feature:music",
    ":feature:overlay",
    ":feature:ai",
)
