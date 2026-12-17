package nzbcast.jellyfin

import io.ktor.http.HttpStatusCode
import io.ktor.server.request.httpMethod
import io.ktor.server.request.path
import io.ktor.server.request.uri
import io.ktor.server.response.respond
import io.ktor.server.routing.Route
import io.ktor.server.routing.route
import nzbcast.api.NzbCore

private val IGNORED_UNANSWERED_PATHS = setOf("/favicon.ico", "/robots.txt")

internal fun shouldLogUnanswered(path: String): Boolean = path.lowercase() !in IGNORED_UNANSWERED_PATHS

/**
 * The part of Jellyfin's API that Jellyfin apps such as Swiftfin need, served at both http://<server>:8700 and
 * http://<server>:8700/jellyfin. Requests it does not answer yet are logged, which is how the next piece is chosen.
 */
internal fun Route.jellyfinApiRoutes(core: NzbCore) {
    val images = ItemImages()
    val items = JellyfinItems(images)
    val picked = PickedStreams(core)

    fun Route.mountJellyfin(basePath: String) {
        jellyfinCors {
            signInRequired(core) {
                systemRoutes(
                    core = core,
                    basePath = basePath,
                )
                clientRoutes(items)
                continueRoutes(
                    core = core,
                    items = items,
                )
                userDataRoutes(
                    core = core,
                    items = items,
                )
                browseRoutes(
                    core = core,
                    items = items,
                    images = images,
                )
                playbackRoutes(
                    core = core,
                    picked = picked,
                )
                socketRoutes()
            }
            route("{...}") {
                handle {
                    if (shouldLogUnanswered(call.request.path())) {
                        println("Jellyfin API not answered: ${call.request.httpMethod.value} ${call.request.uri}")
                    }
                    call.respond(HttpStatusCode.NotFound)
                }
            }
        }
    }

    mountJellyfin(basePath = "")
    route("/jellyfin") { mountJellyfin(basePath = "/jellyfin") }
}
