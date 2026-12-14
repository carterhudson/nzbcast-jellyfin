package nzbcast.jellyfin

import io.ktor.http.HttpHeaders
import io.ktor.server.application.ApplicationCall
import io.ktor.server.response.respondText
import io.ktor.server.routing.Route
import io.ktor.server.routing.get
import io.ktor.server.routing.post

/** Finding the server and signing in. Any name and password sign in as the one user. */
internal fun Route.systemRoutes() {
    get("/System/Info/Public") { call.respondJellyfin(PublicSystemInfo(localAddress = call.jellyfinAddress())) }
    get("/System/Info") { call.respondJellyfin(PublicSystemInfo(localAddress = call.jellyfinAddress())) }
    get("/System/Ping") { call.respondText("\"Jellyfin Server\"") }
    get("/Users/Public") { call.respondJellyfin(listOf(UserDto())) }
    post("/Users/AuthenticateByName") {
        call.respondJellyfin(AuthenticationResult(sessionInfo = SessionInfoDto(id = call.deviceId())))
    }
    get("/Users/Me") { call.respondJellyfin(UserDto()) }
    get("/Users/{userId}") { call.respondJellyfin(UserDto()) }
}

/** The address clients reach this API at, as they asked for it. */
internal fun ApplicationCall.jellyfinAddress(): String =
    "http://${request.headers[HttpHeaders.Host].orEmpty()}/jellyfin"

/** The DeviceId in the client's `Authorization: MediaBrowser ...` header, which names its session. */
private fun ApplicationCall.deviceId(): String =
    Regex("""DeviceId="([^"]*)"""").find(request.headers[HttpHeaders.Authorization].orEmpty())?.groupValues?.get(1)
        ?: "nzbcast"
