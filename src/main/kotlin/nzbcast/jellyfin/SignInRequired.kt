package nzbcast.jellyfin

import io.ktor.http.Headers
import io.ktor.http.HttpStatusCode
import io.ktor.http.Parameters
import io.ktor.server.application.createRouteScopedPlugin
import io.ktor.server.application.install
import io.ktor.server.request.httpMethod
import io.ktor.server.request.path
import io.ktor.server.response.respond
import io.ktor.server.routing.Route
import nzbcast.api.NzbCore

// What a client needs before it has signed in: finding the server, its users and branding, and signing in. Images
// too, which clients load without a token, as Jellyfin serves them; and the socket, which carries only keep-alives.
private val PUBLIC_PATH = Regex(
    """(?i)^/jellyfin/(System/Info/Public|System/Ping|Users/Public|Users/AuthenticateByName|Branding/.*|""" +
        """QuickConnect/Enabled|Items/[^/]+/Images(/.*)?|UserImage|socket)$""",
)

internal fun isPublicPath(path: String) = PUBLIC_PATH.matches(path)

/**
 * Answers 401 to requests under this route without a token from signing in, and to all of them until the server has
 * a password.
 */
internal fun Route.signInRequired(core: NzbCore) {
    install(
        createRouteScopedPlugin("SignInRequired") {
            onCall { call ->
                if (isPublicPath(call.request.path())) return@onCall
                val token = jellyfinToken(call.request.headers, call.request.queryParameters)
                if (core.isSignedIn(token)) return@onCall
                val reason = if (token == null) "no token" else "a token from an old sign-in"
                println("Jellyfin request refused, $reason: ${call.request.httpMethod.value} ${call.request.path()}")
                call.respond(HttpStatusCode.Unauthorized)
            }
        },
    )
}

/**
 * The access token a Jellyfin client sends: in its `Authorization: MediaBrowser ... Token="..."` header (or the older
 * X-Emby-Authorization), an X-Emby-Token or X-MediaBrowser-Token header, or an api_key or ApiKey query parameter, as
 * on video URLs.
 */
internal fun jellyfinToken(
    headers: Headers,
    query: Parameters,
): String? {
    listOf(JellyfinHeader.AUTHORIZATION, JellyfinHeader.EMBY_AUTHORIZATION).forEach { name ->
        headers[name]?.let {
            mediaBrowserField(
                header = it,
                name = JellyfinHeader.TOKEN_FIELD,
            )
        }?.let { return it }
    }
    listOf(JellyfinHeader.EMBY_TOKEN, JellyfinHeader.MEDIA_BROWSER_TOKEN).forEach { name ->
        headers[name]?.let { return it }
    }
    val keyNames = setOf(JellyfinQuery.API_KEY, JellyfinQuery.API_KEY_ALT)
    return query.entries()
        .firstOrNull { [name, _] -> name.lowercase() in keyNames }
        ?.value
        ?.firstOrNull()
}

/**
 * A field of an `Authorization: MediaBrowser ...` header, such as Token or DeviceId. Clients quote the values
 * (`Token="abc"`) or not (Swiftfin 1.7: `Token=abc`), and Jellyfin reads the names in any case.
 */
internal fun mediaBrowserField(
    header: String,
    name: String,
): String? {
    val field = Regex("""(?i)(?:^|[\s,])${Regex.escape(name)}=(?:"([^"]*)"|([^,\s]*))""").find(header) ?: return null
    return field.groupValues[1].ifEmpty { field.groupValues[2] }
}
