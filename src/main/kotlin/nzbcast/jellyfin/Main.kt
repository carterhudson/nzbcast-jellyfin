package nzbcast.jellyfin

import nzbcast.server.runNzbcast

/** The NzbCast server with Jellyfin's API at /jellyfin, for Jellyfin apps such as Swiftfin. */
fun main() = runNzbcast { core -> jellyfinApiRoutes(core) }
