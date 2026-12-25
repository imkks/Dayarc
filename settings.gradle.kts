pluginManagement {
    repositories {
        // Optional offline mirror used in sandboxed build environments.
        val localMaven = java.io.File("/home/hatch/workspace/toolchain/local-maven")
        if (localMaven.exists()) maven { url = localMaven.toURI() }
        google()
        mavenCentral()
        gradlePluginPortal()
    }
}
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        val localMaven = java.io.File("/home/hatch/workspace/toolchain/local-maven")
        if (localMaven.exists()) maven { url = localMaven.toURI() }
        google()
        mavenCentral()
    }
}
rootProject.name = "Dayarc"
include(":app")
