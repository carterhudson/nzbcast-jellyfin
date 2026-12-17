package nzbcast.jellyfin

import nzbcast.api.NzbCore
import io.ktor.http.HttpStatusCode
import io.ktor.server.application.ApplicationCall
import io.ktor.server.response.respond
import io.ktor.server.routing.Route
import io.ktor.server.routing.delete
import io.ktor.server.routing.get
import io.ktor.server.routing.post
import nzbcast.api.Outcome
import nzbcast.shared.MediaType
import nzbcast.shared.PlayTarget
import nzbcast.shared.SeriesWatchedChange
import nzbcast.shared.WatchedChange

/**
 * The viewer's marks, shared with the TV. A favorite is My List. Played marks a movie, episode, season or whole show
 * watched, as the TV's own buttons do, and unmarking clears it. Removing from Resume hides from Continue watching.
 */
internal fun Route.userDataRoutes(
    core: NzbCore,
    images: ItemImages,
) {
    /** False when TMDB cannot be reached for the title. Only shows and movies can be favorites. */
    suspend fun setFavorite(
        ref: ItemRef,
        favorite: Boolean,
    ): Boolean {
        if (ref !is ItemRef.Series && ref !is ItemRef.Movie) return true
        val [type, tmdbId] = titleOf(ref) ?: return true
        if (!favorite) {
            core.removeFromMyList(
                type = type,
                tmdbId = tmdbId,
            )
            return true
        }
        val title = (
            core.detail(
                type = type,
                tmdbId = tmdbId,
            ) as? Outcome.Ok
        )?.value ?: return false
        core.addToMyList(title.summary)
        return true
    }

    /** False when TMDB cannot be reached for the title. */
    suspend fun setPlayed(
        ref: ItemRef,
        played: Boolean,
    ): Boolean {
        val [type, tmdbId] = titleOf(ref) ?: return true
        val title = (
            core.detail(
                type = type,
                tmdbId = tmdbId,
            ) as? Outcome.Ok
        )?.value?.summary ?: return false
        if (ref is ItemRef.Series || ref is ItemRef.Season) {
            val change = SeriesWatchedChange(
                title = title,
                season = (ref as? ItemRef.Season)?.season,
                watched = played,
            )
            return core.setSeriesWatched(change) is Outcome.Ok
        }
        val target = when (ref) {
            is ItemRef.Episode -> PlayTarget.Episode(
                tmdbId = ref.tmdbId,
                season = ref.season,
                episode = ref.episode,
            )
            else -> PlayTarget.Movie(tmdbId)
        }
        core.setWatched(
            WatchedChange(
                title = title,
                target = target,
                watched = played,
            ),
        )
        return true
    }

    /** Makes [change] to the item, then answers with all its marks, the ones the change left alone included. */
    suspend fun ApplicationCall.respondMarks(change: suspend (ItemRef) -> Boolean) {
        val ref = itemRef(parameters["itemId"].orEmpty()) ?: return respond(HttpStatusCode.NotFound)
        if (!change(ref)) return respond(HttpStatusCode.ServiceUnavailable)
        val marks = core.userData(
            ref = ref,
            images = images,
        ) ?: return respond(HttpStatusCode.ServiceUnavailable)
        respondJellyfin(marks)
    }

    for (path in listOf("/UserFavoriteItems/{itemId}", "/Users/{userId}/FavoriteItems/{itemId}")) {
        post(path) {
            call.respondMarks { ref ->
                setFavorite(
                    ref = ref,
                    favorite = true,
                )
            }
        }
        delete(path) {
            call.respondMarks { ref ->
                setFavorite(
                    ref = ref,
                    favorite = false,
                )
            }
        }
    }
    for (path in listOf("/UserPlayedItems/{itemId}", "/Users/{userId}/PlayedItems/{itemId}")) {
        post(path) {
            call.respondMarks { ref ->
                setPlayed(
                    ref = ref,
                    played = true,
                )
            }
        }
        delete(path) {
            call.respondMarks { ref ->
                setPlayed(
                    ref = ref,
                    played = false,
                )
            }
        }
    }
    for (path in listOf("/UserItems/{itemId}/UserData", "/Users/{userId}/Items/{itemId}/UserData")) {
        get(path) {
            val ref = itemRef(call.parameters["itemId"].orEmpty())
                ?: return@get call.respond(HttpStatusCode.NotFound)
            val marks = core.userData(
                ref = ref,
                images = images,
            ) ?: return@get call.respond(HttpStatusCode.ServiceUnavailable)
            call.respondJellyfin(marks)
        }
        // Jellyfin's general change. A position of zero with no other change is how clients drop an item from Resume:
        // here it hides the title from Continue watching, as the TV's remove does, until it is played again.
        post(path) {
            val update = call.receiveJellyfin<UpdateUserItemDataDto>()
            call.respondMarks { ref ->
                val [type, tmdbId] = titleOf(ref) ?: return@respondMarks true
                if (update.played == null && update.isFavorite == null && update.playbackPositionTicks == 0L) {
                    core.hideFromContinueWatching(
                        type = type,
                        tmdbId = tmdbId,
                    )
                }
                val favoriteUpdated = update.isFavorite?.let { favorite ->
                    setFavorite(
                        ref = ref,
                        favorite = favorite,
                    )
                } ?: true
                val playedUpdated = update.played?.let { played ->
                    setPlayed(
                        ref = ref,
                        played = played,
                    )
                } ?: true
                favoriteUpdated && playedUpdated
            }
        }
    }
}

/** The viewer's marks on [ref] as they are now; null when TMDB cannot be reached. */
internal suspend fun NzbCore.userData(
    ref: ItemRef,
    images: ItemImages,
): UserItemDataDto? {
    val unmarked = UserItemDataDto(key = ref.id())
    val [type, tmdbId] = titleOf(ref) ?: return unmarked
    val title = (
        detail(
            type = type,
            tmdbId = tmdbId,
        ) as? Outcome.Ok
    )?.value ?: return null
    return when (ref) {
        is ItemRef.Movie -> title.toJellyfinItem(images).userData
        is ItemRef.Series -> title.toJellyfinItem(images).userData
        is ItemRef.Season -> title.seasons.firstOrNull { it.number == ref.season }
            ?.let {
                it.toJellyfinItem(
                    show = title,
                    images = images,
                ).userData
            }
        is ItemRef.Episode -> {
            val episodes = episodes(
                tmdbId = ref.tmdbId,
                season = ref.season,
            ) as? Outcome.Ok ?: return null
            episodes.value.firstOrNull { it.number == ref.episode }?.let {
                it.toJellyfinItem(
                    show = title,
                    images = images,
                ).userData
            }
        }
        else -> null
    } ?: unmarked
}

/** The show or movie [ref] belongs to; null for a view. */
private fun titleOf(ref: ItemRef): Pair<MediaType, Int>? = when (ref) {
    is ItemRef.Movie -> MediaType.MOVIE to ref.tmdbId
    is ItemRef.Series -> MediaType.SHOW to ref.tmdbId
    is ItemRef.Season -> MediaType.SHOW to ref.tmdbId
    is ItemRef.Episode -> MediaType.SHOW to ref.tmdbId
    else -> null
}
