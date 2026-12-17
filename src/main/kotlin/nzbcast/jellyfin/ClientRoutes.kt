package nzbcast.jellyfin

import io.ktor.http.ContentType
import io.ktor.http.HttpStatusCode
import io.ktor.server.response.respond
import io.ktor.server.response.respondText
import io.ktor.server.routing.Route
import io.ktor.server.routing.get
import io.ktor.server.routing.post

/**
 * Calls clients make on start or while browsing that NzbCast has nothing behind: answered empty so clients carry on.
 */
internal fun Route.clientRoutes() {
    for (prefix in listOf("", "/Users/{userId}")) {
        get("$prefix/Views") { call.respondJellyfin(JellyfinItemPage(libraryViews())) }
        get("$prefix/Items/{itemId}/LocalTrailers") { call.respondJellyfin(emptyList<JellyfinItem>()) }
        get("$prefix/Items/{itemId}/SpecialFeatures") { call.respondJellyfin(emptyList<JellyfinItem>()) }
        get("$prefix/Items/{itemId}/Intros") { call.respondJellyfin(JellyfinItemPage.EMPTY) }
        get("$prefix/Items/{itemId}/AdditionalParts") { call.respondJellyfin(JellyfinItemPage.EMPTY) }
    }
    get("/UserViews") { call.respondJellyfin(JellyfinItemPage(libraryViews())) }
    get("/Users/{userId}/GroupingOptions") { call.respondJellyfin(emptyList<String>()) }
    get("/Items/Counts") { call.respondJellyfin(ItemCounts()) }
    get("/Items/{itemId}/ThemeMedia") { call.respondJellyfin(ThemeMediaResult()) }
    get("/Items/{itemId}/ThemeSongs") { call.respondJellyfin(JellyfinItemPage.EMPTY) }
    get("/Items/{itemId}/ThemeVideos") { call.respondJellyfin(JellyfinItemPage.EMPTY) }
    get("/Persons") { call.respondJellyfin(JellyfinItemPage.EMPTY) }
    get("/Genres") { call.respondJellyfin(JellyfinItemPage.EMPTY) }
    get("/Studios") { call.respondJellyfin(JellyfinItemPage.EMPTY) }
    get("/Years") { call.respondJellyfin(JellyfinItemPage.EMPTY) }
    get("/LiveTv/Programs/Recommended") { call.respondJellyfin(JellyfinItemPage.EMPTY) }
    get("/Localization/Cultures") { call.respondJellyfin(emptyList<String>()) }
    get("/Localization/Options") { call.respondJellyfin(emptyList<String>()) }
    get("/Localization/Countries") { call.respondJellyfin(emptyList<String>()) }
    get("/Localization/ParentalRatings") { call.respondJellyfin(emptyList<String>()) }
    get("/Items/Filters") { call.respondJellyfin(ItemFilters()) }
    get("/Items/Filters2") { call.respondJellyfin(ItemFilters()) }
    get("/Branding/Configuration") { call.respondJellyfin(BrandingConfiguration()) }
    get("/Branding/Css") {
        call.respondText(
            text = "",
            contentType = ContentType.Text.CSS,
        )
    }
    get("/Branding/Css.css") {
        call.respondText(
            text = "",
            contentType = ContentType.Text.CSS,
        )
    }
    get("/QuickConnect/Enabled") { call.respondText("false") }
    post("/Sessions/Capabilities") { call.respond(HttpStatusCode.NoContent) }
    post("/Sessions/Capabilities/Full") { call.respond(HttpStatusCode.NoContent) }
    post("/ClientLog/Document") { call.respond(HttpStatusCode.NoContent) }
    get("/DisplayPreferences/{id}") {
        call.respondJellyfin(DisplayPreferences(id = call.parameters["id"].orEmpty()))
    }
    post("/DisplayPreferences/{id}") { call.respond(HttpStatusCode.NoContent) }
}
