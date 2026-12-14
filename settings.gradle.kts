rootProject.name = "nzbcast-jellyfin"

pluginManagement {
    repositories {
        gradlePluginPortal()
        mavenCentral()
    }
}

dependencyResolutionManagement {
    repositories {
        mavenCentral()
    }
}

// The contract, nzbcast:api, comes from the server checked out beside this repo (../nzbcast-server).
includeBuild("../nzbcast-server") {
    dependencySubstitution {
        substitute(module("nzbcast:api")).using(project(":api"))
    }
}
