plugins {
    alias(libs.plugins.kotlin.jvm)
    alias(libs.plugins.kotlin.serialization)
}

kotlin { jvmToolchain(17) }

// The server provides api, Ktor and kotlinx.serialization at runtime, so the jar holds only this wrapper's classes.
dependencies {
    compileOnly("nzbcast:api")
    compileOnly(libs.ktor.server.core)
    compileOnly(libs.ktor.server.websockets)
    compileOnly(libs.serialization.json)
    testImplementation("nzbcast:api")
    testImplementation(libs.ktor.server.core)
    testImplementation(libs.ktor.server.websockets)
    testImplementation(libs.serialization.json)
    testImplementation(kotlin("test"))
}

// Builds the jar, then copies it to the box with deploy.sh. Another host: ./gradlew deploy -Phost=user@host
tasks.register<Exec>("deploy") {
    group = "distribution"
    description = "Builds the wrapper's jar and deploys it to the box with deploy.sh."
    dependsOn(tasks.jar)
    environment("SKIP_BUILD", "1")
    commandLine(listOfNotNull("./deploy.sh", providers.gradleProperty("host").orNull))
}
