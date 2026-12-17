package nzbcast.jellyfin

import nzbcast.api.NzbCore
import io.ktor.http.HttpStatusCode
import io.ktor.server.application.ApplicationCall
import io.ktor.server.response.respond
import io.ktor.server.response.respondRedirect
import io.ktor.server.routing.Route
import io.ktor.server.routing.get
import nzbcast.api.Outcome
import nzbcast.shared.MediaType
import nzbcast.shared.TitleDetail

/**
 * Browsing shows: the Shows view (TMDB's trending shows), a show, its seasons and episodes, and their pictures.
 * Paths come in two forms, with and without `/Users/{userId}`, since clients use both.
 */
internal fun Route.browseRoutes(
    core: NzbCore,
    items: JellyfinItems,
    images: ItemImages,
) {
    /** [this] with the shows and movies in My List marked favorites, which lists from TMDB do not know. */
    suspend fun List<BaseItemDto>.withFavorites(): List<BaseItemDto> {
        val favorites = core.myList().map { title ->
            when (title.type) {
                MediaType.SHOW -> ItemRef.Series(title.tmdbId).id()
                MediaType.MOVIE -> ItemRef.Movie(title.tmdbId).id()
            }
        }.toSet()
        return map { item ->
            if (item.id !in favorites) return@map item
            item.copy(userData = (item.userData ?: UserItemDataDto(key = item.id)).copy(isFavorite = true))
        }
    }

    // Empty when TMDB cannot be reached, as search is.
    suspend fun trendingShows() = core.trending(MediaType.SHOW).orEmpty().map { items.series(it) }

    suspend fun trendingMovies() = core.trending(MediaType.MOVIE).orEmpty().map { items.movie(it) }

    suspend fun ApplicationCall.movie(tmdbId: Int): TitleDetail? {
        val outcome = core.detail(
            type = MediaType.MOVIE,
            tmdbId = tmdbId,
        )
        if (outcome is Outcome.Ok) return outcome.value
        respond(HttpStatusCode.ServiceUnavailable)
        return null
    }

    suspend fun ApplicationCall.show(tmdbId: Int): TitleDetail? {
        val outcome = core.detail(
            type = MediaType.SHOW,
            tmdbId = tmdbId,
        )
        if (outcome is Outcome.Ok) return outcome.value
        respond(HttpStatusCode.ServiceUnavailable)
        return null
    }

    suspend fun ApplicationCall.seasons(tmdbId: Int): List<BaseItemDto>? {
        val show = show(tmdbId) ?: return null
        return show.seasons.filter { it.episodeCount > 0 }.map { items.season(show, it) }
    }

    /** Episodes of [seasons], or of every regular season. */
    suspend fun ApplicationCall.episodes(
        tmdbId: Int,
        seasons: List<Int>?,
    ): List<BaseItemDto>? {
        val show = show(tmdbId) ?: return null
        return (seasons ?: show.seasons.filter { it.number > 0 }.map { it.number }).flatMap { season ->
            core.episodes(
                tmdbId = tmdbId,
                season = season,
            ).orEmpty().map { items.episode(show, it) }
        }
    }

    suspend fun search(
        query: String,
        shows: Boolean,
        movies: Boolean,
    ): List<BaseItemDto> = core.search(query).orEmpty().mapNotNull { title ->
        when (title.type) {
            MediaType.SHOW -> items.series(title).takeIf { shows }
            MediaType.MOVIE -> items.movie(title).takeIf { movies }
        }
    }

    for (prefix in listOf("", "/Users/{userId}")) {
        get("$prefix/Items") {
            val parent = call.query(JellyfinQuery.PARENT_ID)?.let(::itemRef)
            val types = call.queryValues(JellyfinQuery.INCLUDE_ITEM_TYPES).mapNotNull(BaseItemKind::parse)
            val wants = { type: BaseItemKind -> types.isEmpty() || type in types }
            val search = call.query(JellyfinQuery.SEARCH_TERM)
            val filters = call.queryValues(JellyfinQuery.FILTERS).mapNotNull(ItemFilter::parse)
            val favorites = call.query(JellyfinQuery.IS_FAVORITE) == "true" || ItemFilter.IS_FAVORITE in filters
            val found = when {
                favorites -> core.myList().mapNotNull { title ->
                    when (title.type) {
                        MediaType.SHOW -> items.series(title).takeIf { wants(BaseItemKind.SERIES) }
                        MediaType.MOVIE -> items.movie(title).takeIf { wants(BaseItemKind.MOVIE) }
                    }
                }
                search != null -> search(
                    query = search,
                    shows = wants(BaseItemKind.SERIES),
                    movies = wants(BaseItemKind.MOVIE),
                )
                parent == ItemRef.MoviesView -> if (wants(BaseItemKind.MOVIE)) trendingMovies() else emptyList()
                parent == null && types.isNotEmpty() && BaseItemKind.SERIES !in types ->
                    if (BaseItemKind.MOVIE in types) trendingMovies() else emptyList()
                parent == null || parent == ItemRef.ShowsView ->
                    if (wants(BaseItemKind.SERIES)) trendingShows() else emptyList()
                parent is ItemRef.Series && BaseItemKind.EPISODE in types -> return@get call.respondJellyfin(
                    core.episodePage(
                        show = call.show(parent.tmdbId) ?: return@get,
                        items = items,
                        startIndex = call.startIndex(),
                        limit = call.limit(),
                    ),
                )
                else -> when (parent) {
                    is ItemRef.Series -> call.seasons(parent.tmdbId) ?: return@get
                    is ItemRef.Season -> call.episodes(
                        tmdbId = parent.tmdbId,
                        seasons = listOf(parent.season),
                    ) ?: return@get
                    else -> emptyList()
                }
            }
            call.respondJellyfin(found.withFavorites().page(call))
        }
        get("$prefix/Items/Latest") {
            val latest = if (call.query(JellyfinQuery.PARENT_ID)?.let(::itemRef) == ItemRef.MoviesView) {
                trendingMovies()
            } else {
                trendingShows()
            }
            call.respondJellyfin(latest.take(call.limit() ?: 16).withFavorites())
        }
        get("$prefix/Items/{itemId}") {
            val item = when (val ref = itemRef(call.parameters["itemId"].orEmpty())) {
                null -> return@get call.respond(HttpStatusCode.NotFound)
                ItemRef.ShowsView -> items.showsView()
                ItemRef.MoviesView -> items.moviesView()
                is ItemRef.Movie -> items.movie(call.movie(ref.tmdbId) ?: return@get)
                is ItemRef.Series -> items.series(call.show(ref.tmdbId) ?: return@get)
                is ItemRef.Season -> call.seasons(ref.tmdbId)?.firstOrNull { it.indexNumber == ref.season }
                is ItemRef.Episode -> call.episodes(
                    tmdbId = ref.tmdbId,
                    seasons = listOf(ref.season),
                )?.firstOrNull { it.indexNumber == ref.episode }
            } ?: return@get call.respond(HttpStatusCode.NotFound)
            call.respondJellyfin(item)
        }
    }
    get("/Shows/{seriesId}/Seasons") {
        val series = itemRef(call.parameters["seriesId"].orEmpty()) as? ItemRef.Series
            ?: return@get call.respond(HttpStatusCode.NotFound)
        call.respondJellyfin(BaseItemDtoQueryResult(call.seasons(series.tmdbId) ?: return@get))
    }
    // Swiftfin puts the season's id where the show's goes; either names the show.
    get("/Shows/{seriesId}/Episodes") {
        val tmdbId = when (val ref = itemRef(call.parameters["seriesId"].orEmpty())) {
            is ItemRef.Series -> ref.tmdbId
            is ItemRef.Season -> ref.tmdbId
            else -> return@get call.respond(HttpStatusCode.NotFound)
        }
        // Swiftfin finds the episode to play next by asking for the ones either side of the one playing.
        val adjacentTo = call.query(JellyfinQuery.ADJACENT_TO)
        (adjacentTo?.let(::itemRef) as? ItemRef.Episode)?.let { current ->
            val nearby = call.episodes(
                tmdbId = tmdbId,
                seasons = (current.season - 1..current.season + 1).filter { it > 0 },
            ) ?: return@get
            return@get call.respondJellyfin(BaseItemDtoQueryResult(nearby.around { it.id == adjacentTo }))
        }
        val season = (call.query(JellyfinQuery.SEASON_ID)?.let(::itemRef) as? ItemRef.Season)?.season
            ?: call.query(JellyfinQuery.SEASON)?.toIntOrNull()
        val episodes = call.episodes(
            tmdbId = tmdbId,
            seasons = season?.let(::listOf),
        ) ?: return@get
        call.respondJellyfin(episodes.page(call))
    }
    // TMDB's recommendations, of the same kind as the title; the TV shows the same list as More like this.
    get("/Items/{itemId}/Similar") {
        val similar = when (val ref = itemRef(call.parameters["itemId"].orEmpty())) {
            is ItemRef.Series -> (call.show(ref.tmdbId) ?: return@get).similar
                .filter { it.type == MediaType.SHOW }
                .map { items.series(it) }
            is ItemRef.Movie -> (call.movie(ref.tmdbId) ?: return@get).similar
                .filter { it.type == MediaType.MOVIE }
                .map { items.movie(it) }
            else -> emptyList()
        }
        call.respondJellyfin(BaseItemDtoQueryResult(similar.take(call.limit() ?: similar.size).withFavorites()))
    }
    for (path in listOf("/Items/{itemId}/Images/{kind}", "/Items/{itemId}/Images/{kind}/{index}")) {
        get(path) {
            val itemId = call.parameters["itemId"].orEmpty()
            val kind = call.parameters["kind"].orEmpty()
            val url = core.imageUrl(
                itemId = itemId,
                kind = kind,
                signedIn = core.isSignedIn(jellyfinToken(call.request.headers, call.request.queryParameters)),
                items = items,
                images = images,
            ) ?: return@get call.respond(HttpStatusCode.NotFound)
            val width = (call.query(JellyfinQuery.MAX_WIDTH) ?: call.query(JellyfinQuery.FILL_WIDTH))?.toIntOrNull()
            call.respondRedirect(url.sizedFor(width))
        }
    }
}

/**
 * The address of an item's picture: remembered from a list, or for a signed-in client looked up on TMDB, as when it
 * opens a show or movie not listed since the server started. Pictures need no token, so made-up ids from anyone else
 * spend no TMDB calls.
 */
internal suspend fun NzbCore.imageUrl(
    itemId: String,
    kind: String,
    signedIn: Boolean,
    items: JellyfinItems,
    images: ItemImages,
): String? {
    val imageType = ImageType.parse(kind) ?: return null
    images.get(
        itemId = itemId,
        kind = imageType,
    )?.let { return it }
    if (!signedIn) return null
    // Building the item remembers its pictures.
    when (val ref = itemRef(itemId)) {
        is ItemRef.Series -> (detail(type = MediaType.SHOW, tmdbId = ref.tmdbId) as? Outcome.Ok)?.value
            ?.let { items.series(it) }
        is ItemRef.Movie -> (detail(type = MediaType.MOVIE, tmdbId = ref.tmdbId) as? Outcome.Ok)?.value
            ?.let { items.movie(it) }
        else -> return null
    }
    return images.get(
        itemId = itemId,
        kind = imageType,
    )
}

/** The item matching [isCurrent] with the ones either side of it; empty when none matches. */
internal fun <T> List<T>.around(isCurrent: (T) -> Boolean): List<T> {
    val index = indexOfFirst(isCurrent)
    if (index < 0) return emptyList()
    return subList(maxOf(0, index - 1), minOf(size, index + 2))
}

/** The part of [this] the client asked for with StartIndex and Limit. */
private fun List<BaseItemDto>.page(call: ApplicationCall): BaseItemDtoQueryResult = page(
    startIndex = call.startIndex(),
    limit = call.limit(),
)

internal fun List<BaseItemDto>.page(
    startIndex: Int,
    limit: Int?,
    totalRecordCount: Int = size,
): BaseItemDtoQueryResult = BaseItemDtoQueryResult(
    items = drop(startIndex).take(limit ?: size),
    totalRecordCount = totalRecordCount,
    startIndex = startIndex,
)

/**
 * Every regular season's episodes of [show], the page asked for. A season is a call, so seasons load only until the
 * page is filled, and the total then comes from the seasons' episode counts.
 */
internal suspend fun NzbCore.episodePage(
    show: TitleDetail,
    items: JellyfinItems,
    startIndex: Int,
    limit: Int?,
): BaseItemDtoQueryResult {
    val seasons = show.seasons.filter { it.number > 0 }
    val enough = startIndex.toLong() + (limit ?: Int.MAX_VALUE)
    val found = mutableListOf<BaseItemDto>()
    var loadedSeasons = 0
    for (season in seasons) {
        if (found.size >= enough) break
        found += episodes(
            tmdbId = show.summary.tmdbId,
            season = season.number,
        ).orEmpty().map { items.episode(show, it) }
        loadedSeasons++
    }
    val counted = seasons.sumOf { it.episodeCount }
    return found.page(
        startIndex = startIndex,
        limit = limit,
        totalRecordCount = if (loadedSeasons == seasons.size) found.size else maxOf(found.size, counted),
    )
}

private fun <T> Outcome<List<T>>.orEmpty(): List<T> = (this as? Outcome.Ok)?.value.orEmpty()
