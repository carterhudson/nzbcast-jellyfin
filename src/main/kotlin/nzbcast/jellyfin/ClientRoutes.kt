package nzbcast.jellyfin

import io.ktor.http.HttpStatusCode
import io.ktor.server.response.respond
import io.ktor.server.response.respondText
import io.ktor.server.routing.Route
import io.ktor.server.routing.get
import io.ktor.server.routing.post
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

/** Calls clients make on start that NzbCast has nothing behind: answered empty so the client carries on. */
internal fun Route.clientRoutes() {
    for (prefix in listOf("", "/Users/{userId}")) {
        get("$prefix/Views") { call.respondJellyfin(JellyfinItemPage(libraryViews())) }
    }
    get("/UserViews") { call.respondJellyfin(JellyfinItemPage(libraryViews())) }
    for (prefix in listOf("", "/Users/{userId}")) {
        get("$prefix/Items/{itemId}/LocalTrailers") { call.respondJellyfin(emptyList<JellyfinItem>()) }
        get("$prefix/Items/{itemId}/SpecialFeatures") { call.respondJellyfin(emptyList<JellyfinItem>()) }
    }
    get("/Persons") { call.respondJellyfin(JellyfinItemPage.EMPTY) }
    get("/LiveTv/Programs/Recommended") { call.respondJellyfin(JellyfinItemPage.EMPTY) }
    get("/Localization/Cultures") { call.respondJellyfin(emptyList<String>()) }
    get("/Items/Filters2") {
        call.respondJellyfin(
            buildJsonObject {
                put("Genres", JsonArray(emptyList()))
                put("Tags", JsonArray(emptyList()))
            },
        )
    }
    get("/Branding/Configuration") { call.respondJellyfin(buildJsonObject { put("SplashscreenEnabled", false) }) }
    get("/QuickConnect/Enabled") { call.respondText("false") }
    post("/Sessions/Capabilities") { call.respond(HttpStatusCode.NoContent) }
    post("/Sessions/Capabilities/Full") { call.respond(HttpStatusCode.NoContent) }
    get("/DisplayPreferences/{id}") {
        call.respondJellyfin(
            buildJsonObject {
                put("Id", call.parameters["id"].orEmpty())
                put("SortBy", "SortName")
                put("CustomPrefs", buildJsonObject {})
            },
        )
    }
}
