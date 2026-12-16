package nzbcast.jellyfin

import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.server.response.respond
import nzbcast.api.NzbCore
import io.ktor.server.application.ApplicationCall
import io.ktor.server.response.respondText
import io.ktor.server.routing.Route
import io.ktor.server.routing.get
import io.ktor.server.routing.post

/**
 * Finding the server and signing in. Any name signs in as the one user, with the server's password when it has one.
 */
internal fun Route.systemRoutes(core: NzbCore) {
    // With no password set, signing in with none works.
    fun user() = (!core.isSignedIn(null)).let { password ->
        UserDto(
            hasPassword = password,
            hasConfiguredPassword = password,
        )
    }

    get("/System/Info/Public") { call.respondJellyfin(PublicSystemInfo(localAddress = call.jellyfinAddress())) }
    get("/System/Info") { call.respondJellyfin(PublicSystemInfo(localAddress = call.jellyfinAddress())) }
    get("/System/Ping") { call.respondText("\"Jellyfin Server\"") }
    get("/Users/Public") { call.respondJellyfin(listOf(user())) }
    post("/Users/AuthenticateByName") {
        val password = call.receiveJellyfin<AuthenticateUserByName>().pw.orEmpty()
        val token = core.signIn(password) ?: return@post call.respond(HttpStatusCode.Unauthorized)
        call.respondJellyfin(
            AuthenticationResult(
                user = user(),
                sessionInfo = SessionInfoDto(id = call.deviceId()),
                accessToken = token,
            ),
        )
    }
    get("/Users/Me") { call.respondJellyfin(user()) }
    get("/Users/{userId}") { call.respondJellyfin(user()) }
}

/** The address clients reach this API at, as they asked for it. */
internal fun ApplicationCall.jellyfinAddress(): String =
    "http://${request.headers[HttpHeaders.Host].orEmpty()}/jellyfin"

/** The DeviceId in the client's `Authorization: MediaBrowser ...` header, which names its session. */
private fun ApplicationCall.deviceId(): String =
    Regex("""DeviceId="([^"]*)"""").find(request.headers[HttpHeaders.Authorization].orEmpty())?.groupValues?.get(1)
        ?: "nzbcast"
