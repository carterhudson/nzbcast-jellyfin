package nzbcast.jellyfin

import nzbcast.api.NzbCore
import io.ktor.http.HttpStatusCode
import io.ktor.server.request.httpMethod
import io.ktor.server.request.uri
import io.ktor.server.response.respond
import io.ktor.server.routing.Route
import io.ktor.server.routing.route

/**
 * The part of Jellyfin's API that Jellyfin apps such as Swiftfin need, so they browse and play NzbCast at
 * http://<server>:8700/jellyfin. Requests it does not answer yet are logged, which is how the next piece is chosen.
 */
internal fun Route.jellyfinApiRoutes(core: NzbCore) {
    val images = ItemImages()
    val items = JellyfinItems(images)
    route("/jellyfin") {
        signInRequired(core)
        systemRoutes(core)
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
        playbackRoutes(core)
        socketRoutes()
        route("{...}") {
            handle {
                println("Jellyfin API not answered: ${call.request.httpMethod.value} ${call.request.uri}")
                call.respond(HttpStatusCode.NotFound)
            }
        }
    }
}
