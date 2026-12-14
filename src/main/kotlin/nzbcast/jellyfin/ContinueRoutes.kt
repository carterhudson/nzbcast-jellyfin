package nzbcast.jellyfin

import nzbcast.api.NzbCore
import io.ktor.server.application.ApplicationCall
import io.ktor.server.routing.Route
import io.ktor.server.routing.get
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import nzbcast.api.Outcome
import nzbcast.shared.MediaType
import nzbcast.shared.PlayTarget

/**
 * Resume and Next Up, from the same progress as the TV's Continue watching. Each show there has one episode to play
 * next: one stopped part way goes to Resume, one not yet started to Next Up. Movies stopped part way go to Resume.
 * A show page asks for its own show only.
 */
internal fun Route.continueRoutes(
    core: NzbCore,
    items: JellyfinItems,
) {
    suspend fun nextEpisode(tmdbId: Int): BaseItemDto? {
        val show = (core.detail(type = MediaType.SHOW, tmdbId = tmdbId) as? Outcome.Ok)?.value ?: return null
        val target = show.resume?.target as? PlayTarget.Episode ?: return null
        val episodes = core.episodes(
            tmdbId = tmdbId,
            season = target.season,
        )
        val episode = (episodes as? Outcome.Ok)?.value?.firstOrNull { it.number == target.episode } ?: return null
        return items.episode(show, episode)
    }

    suspend fun movie(tmdbId: Int): BaseItemDto? =
        (core.detail(type = MediaType.MOVIE, tmdbId = tmdbId) as? Outcome.Ok)?.value?.let(items::movie)

    /** What each title in Continue watching plays next; movies only when [started], as Next Up is for shows. */
    suspend fun ApplicationCall.nextUp(started: Boolean): BaseItemDtoQueryResult = coroutineScope {
        val only = (query("SeriesId") ?: query("ParentId"))?.let(::itemRef)
        val found = core.continueWatching()
            .filter { title ->
                when (only) {
                    null -> title.type == MediaType.SHOW || started
                    is ItemRef.Series -> title.type == MediaType.SHOW && title.tmdbId == only.tmdbId
                    ItemRef.ShowsView -> title.type == MediaType.SHOW
                    ItemRef.MoviesView -> title.type == MediaType.MOVIE && started
                    else -> false
                }
            }
            .map { title ->
                async {
                    when (title.type) {
                        MediaType.SHOW -> nextEpisode(title.tmdbId)
                        MediaType.MOVIE -> movie(title.tmdbId)
                    }
                }
            }
            .awaitAll()
            .filterNotNull()
            .filter { ((it.userData?.playbackPositionTicks ?: 0) > 0) == started }
        BaseItemDtoQueryResult(found.take(query("Limit")?.toIntOrNull() ?: found.size))
    }

    get("/UserItems/Resume") { call.respondJellyfin(call.nextUp(started = true)) }
    get("/Users/{userId}/Items/Resume") { call.respondJellyfin(call.nextUp(started = true)) }
    get("/Shows/NextUp") { call.respondJellyfin(call.nextUp(started = false)) }
}
