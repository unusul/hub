pluginManagement {
    includeBuild("build-logic")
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

rootProject.name = "hub"

// Shared libraries
include(":libs:notifications")
include(":libs:ui")
include(":libs:update")

// Apps
include(":apps:notilog")

// Local test tools, never built by CI: gradle ... -Phub.devtools
if (providers.gradleProperty("hub.devtools").isPresent) {
    include(":devtools:fakerevolut")
}
