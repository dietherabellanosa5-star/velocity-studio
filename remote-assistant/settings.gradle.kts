pluginManagement { repositories { google(); mavenCentral(); gradlePluginPortal() } }
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories { google(); mavenCentral(); maven("https://maven.rikka.dev/repository/maven-releases/") }
}
rootProject.name = "VelocityRemoteAssistant"
include(":app")
