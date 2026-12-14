rootProject.name = "nzbcast-swiftfin"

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

// The server, nzbcast:server, comes from its checkout beside this repo (../nzbcast-server).
includeBuild("../nzbcast-server") {
    dependencySubstitution {
        substitute(module("nzbcast:server")).using(project(":server"))
    }
}
