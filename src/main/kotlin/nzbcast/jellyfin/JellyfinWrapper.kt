package nzbcast.jellyfin

import io.ktor.server.routing.Route
import nzbcast.api.NzbCore
import nzbcast.api.NzbWrapper

/** Jellyfin apps such as Swiftfin, at /jellyfin. Listed in META-INF/services, so the server finds it. */
class JellyfinWrapper : NzbWrapper {
    override val name = "Jellyfin"

    override fun Route.install(core: NzbCore) = jellyfinApiRoutes(core)
}
