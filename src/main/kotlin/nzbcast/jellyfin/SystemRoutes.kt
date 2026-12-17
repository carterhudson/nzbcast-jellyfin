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
 * Finding the server and signing in. Any name signs in as the one user, with the server's password. Until the
 * password is set on the server's settings page, signing in is refused.
 */
internal fun Route.systemRoutes(
    core: NzbCore,
    basePath: String = "",
) {
    fun user() = UserDto(
        hasPassword = true,
        hasConfiguredPassword = true,
    )

    get("/System/Info/Public") { call.respondJellyfin(PublicSystemInfo(localAddress = call.jellyfinAddress(basePath))) }
    get("/System/Info") { call.respondJellyfin(PublicSystemInfo(localAddress = call.jellyfinAddress(basePath))) }
    get("/System/Ping") { call.respondText("\"Jellyfin Server\"") }
    get("/Users/Public") { call.respondJellyfin(listOf(user())) }
    post("/Users/AuthenticateByName") {
        val password = call.receiveJellyfin<AuthenticateUserByName>().pw.orEmpty()
        val token = core.signIn(password)
        if (token == null) {
            // The length only, never the password, so a client sending something else shows in the log.
            println("Jellyfin sign-in refused: wrong password, ${password.length} characters")
            return@post call.respond(HttpStatusCode.Unauthorized)
        }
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
internal fun ApplicationCall.jellyfinAddress(basePath: String = ""): String =
    "http://${request.headers[HttpHeaders.Host].orEmpty()}$basePath"

/** The DeviceId in the client's `Authorization: MediaBrowser ...` header, which names its session. */
private fun ApplicationCall.deviceId(): String =
    request.headers[HttpHeaders.Authorization]
        ?.let {
            mediaBrowserField(
                header = it,
                name = JellyfinHeader.DEVICE_ID_FIELD,
            )
        }
        ?.ifEmpty { null }
        ?: "nzbcast"
