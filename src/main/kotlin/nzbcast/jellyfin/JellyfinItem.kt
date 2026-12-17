package nzbcast.jellyfin

import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonClassDiscriminator
import nzbcast.shared.EpisodeSummary
import nzbcast.shared.MediaType
import nzbcast.shared.PlayTarget
import nzbcast.shared.SeasonSummary
import nzbcast.shared.TitleDetail
import nzbcast.shared.TitleSummary

private const val TICKS_PER_MINUTE = 600_000_000L
private const val POSTER_ASPECT_RATIO = 2.0 / 3.0
private const val TICKS_PER_SECOND = 10_000_000L

/** A library item as Jellyfin describes one: a view, movie, series, season or episode. */
@OptIn(ExperimentalSerializationApi::class)
@Serializable
@JsonClassDiscriminator("Type")
internal sealed interface JellyfinItem {
    val id: String
    val name: String
    val serverId: String
    val isFolder: Boolean
    val locationType: LocationType
    val userData: UserItemDataDto?
    val kind: BaseItemKind

    @Serializable
    @SerialName("CollectionFolder")
    data class LibraryView(
        override val id: String,
        override val name: String,
        val collectionType: CollectionType,
        override val serverId: String = JellyfinServer.ID,
        override val isFolder: Boolean = true,
        override val locationType: LocationType = LocationType.REMOTE,
    ) : JellyfinItem {
        override val userData: UserItemDataDto? get() = null
        override val kind: BaseItemKind get() = BaseItemKind.COLLECTION_FOLDER
    }

    @Serializable
    @SerialName("Movie")
    data class Movie(
        override val id: String,
        override val name: String,
        val parentId: String = ItemRef.MoviesView.id(),
        val productionYear: Int? = null,
        val overview: String? = null,
        val genres: List<String>? = null,
        val runTimeTicks: Long? = null,
        val mediaType: JellyfinMediaType = JellyfinMediaType.VIDEO,
        override val isFolder: Boolean = false,
        override val serverId: String = JellyfinServer.ID,
        override val locationType: LocationType = LocationType.REMOTE,
        val imageTags: Map<ImageType, String> = emptyMap(),
        val backdropImageTags: List<String> = emptyList(),
        val primaryImageAspectRatio: Double? = null,
        override val userData: UserItemDataDto? = null,
        /** Placeholder until PlaybackInfo picks and probes a release. */
        val mediaSources: List<MediaSourceInfo>? = null,
    ) : JellyfinItem {
        override val kind: BaseItemKind get() = BaseItemKind.MOVIE
    }

    @Serializable
    @SerialName("Series")
    data class Series(
        override val id: String,
        override val name: String,
        val parentId: String = ItemRef.ShowsView.id(),
        val productionYear: Int? = null,
        val overview: String? = null,
        val genres: List<String>? = null,
        val communityRating: Double? = null,
        val criticRating: Int? = null,
        val childCount: Int? = null,
        override val isFolder: Boolean = true,
        override val serverId: String = JellyfinServer.ID,
        override val locationType: LocationType = LocationType.REMOTE,
        val imageTags: Map<ImageType, String> = emptyMap(),
        val backdropImageTags: List<String> = emptyList(),
        val primaryImageAspectRatio: Double? = null,
        override val userData: UserItemDataDto? = null,
    ) : JellyfinItem {
        override val kind: BaseItemKind get() = BaseItemKind.SERIES
    }

    @Serializable
    @SerialName("Season")
    data class Season(
        override val id: String,
        override val name: String,
        val indexNumber: Int,
        val parentId: String,
        val seriesId: String,
        val seriesName: String,
        val childCount: Int,
        override val isFolder: Boolean = true,
        override val serverId: String = JellyfinServer.ID,
        override val locationType: LocationType = LocationType.REMOTE,
        val imageTags: Map<ImageType, String> = emptyMap(),
        val seriesPrimaryImageTag: String? = null,
        val primaryImageAspectRatio: Double? = null,
        override val userData: UserItemDataDto? = null,
    ) : JellyfinItem {
        override val kind: BaseItemKind get() = BaseItemKind.SEASON
    }

    @Serializable
    @SerialName("Episode")
    data class Episode(
        override val id: String,
        override val name: String,
        val indexNumber: Int,
        val parentIndexNumber: Int,
        val parentId: String,
        val seriesId: String,
        val seriesName: String,
        val seasonId: String,
        val seasonName: String? = null,
        val overview: String? = null,
        val premiereDate: String? = null,
        val runTimeTicks: Long? = null,
        val mediaType: JellyfinMediaType = JellyfinMediaType.VIDEO,
        override val isFolder: Boolean = false,
        override val serverId: String = JellyfinServer.ID,
        override val locationType: LocationType = LocationType.REMOTE,
        val imageTags: Map<ImageType, String> = emptyMap(),
        val seriesPrimaryImageTag: String? = null,
        val parentBackdropItemId: String? = null,
        val parentBackdropImageTags: List<String>? = null,
        val primaryImageAspectRatio: Double? = null,
        override val userData: UserItemDataDto? = null,
        /** Placeholder until PlaybackInfo picks and probes a release. */
        val mediaSources: List<MediaSourceInfo>? = null,
    ) : JellyfinItem {
        override val kind: BaseItemKind get() = BaseItemKind.EPISODE
    }
}

/** Returns a copy marked favorite for items that can live in My List (movies and series). */
internal fun JellyfinItem.markFavorite(): JellyfinItem = when (this) {
    is JellyfinItem.Movie -> copy(
        userData = (userData ?: UserItemDataDto(key = id)).copy(isFavorite = true),
    )
    is JellyfinItem.Series -> copy(
        userData = (userData ?: UserItemDataDto(key = id)).copy(isFavorite = true),
    )
    is JellyfinItem.LibraryView,
    is JellyfinItem.Season,
    is JellyfinItem.Episode,
    -> this
}

internal fun libraryViews(): List<JellyfinItem> = listOf(showsView(), moviesView())

internal fun showsView(): JellyfinItem.LibraryView = JellyfinItem.LibraryView(
    id = ItemRef.ShowsView.id(),
    name = "Shows",
    collectionType = CollectionType.TV_SHOWS,
)

internal fun moviesView(): JellyfinItem.LibraryView = JellyfinItem.LibraryView(
    id = ItemRef.MoviesView.id(),
    name = "Movies",
    collectionType = CollectionType.MOVIES,
)

/** Builds a Jellyfin item from a summary, remembering its pictures in [images]. */
internal fun TitleSummary.toJellyfinItem(images: ItemImages): JellyfinItem = when (type) {
    MediaType.MOVIE -> movieItem(images)
    MediaType.SHOW -> seriesItem(images)
}

/** Builds a Jellyfin item from title details, remembering its pictures in [images]. */
internal fun TitleDetail.toJellyfinItem(images: ItemImages): JellyfinItem = when (summary.type) {
    MediaType.MOVIE -> movieItem(images)
    MediaType.SHOW -> seriesItem(images)
}

/** Builds a Jellyfin season item for [show], remembering its poster in [images]. */
internal fun SeasonSummary.toJellyfinItem(
    show: TitleDetail,
    images: ItemImages,
): JellyfinItem.Season {
    val seriesId = ItemRef.Series(show.summary.tmdbId).id()
    val id = ItemRef.Season(
        tmdbId = show.summary.tmdbId,
        season = number,
    ).id()
    // A season shows the show's poster; TMDB's season posters are not fetched.
    val posterTag = images.put(
        itemId = id,
        kind = ImageType.PRIMARY,
        url = show.summary.posterUrl,
    )
    return JellyfinItem.Season(
        id = id,
        name = name,
        indexNumber = number,
        parentId = seriesId,
        seriesId = seriesId,
        seriesName = show.summary.name,
        childCount = episodeCount,
        imageTags = listOfNotNull(posterTag?.let { ImageType.PRIMARY to it }).toMap(),
        seriesPrimaryImageTag = posterTag,
        primaryImageAspectRatio = POSTER_ASPECT_RATIO,
        userData = UserItemDataDto(
            key = id,
            played = episodeCount > 0 && watchedEpisodeCount >= episodeCount,
            unplayedItemCount = (episodeCount - watchedEpisodeCount).coerceAtLeast(0),
        ),
    )
}

/** Builds a Jellyfin episode item for [show], remembering its still and show images in [images]. */
internal fun EpisodeSummary.toJellyfinItem(
    show: TitleDetail,
    images: ItemImages,
): JellyfinItem.Episode {
    val tmdbId = show.summary.tmdbId
    val seriesId = ItemRef.Series(tmdbId).id()
    val seasonId = ItemRef.Season(
        tmdbId = tmdbId,
        season = season,
    ).id()
    val id = ItemRef.Episode(
        tmdbId = tmdbId,
        season = season,
        episode = number,
    ).id()
    val runTimeTicks = runtimeMinutes?.let { it * TICKS_PER_MINUTE }
    return JellyfinItem.Episode(
        id = id,
        name = name,
        indexNumber = number,
        parentIndexNumber = season,
        parentId = seasonId,
        seriesId = seriesId,
        seriesName = show.summary.name,
        seasonId = seasonId,
        overview = overview,
        premiereDate = airDate?.let { "${it}T00:00:00.0000000Z" },
        runTimeTicks = runTimeTicks,
        imageTags = listOfNotNull(
            images.put(
                itemId = id,
                kind = ImageType.PRIMARY,
                url = stillUrl,
            )?.let { ImageType.PRIMARY to it },
        ).toMap(),
        seriesPrimaryImageTag = images.put(
            itemId = seriesId,
            kind = ImageType.PRIMARY,
            url = show.summary.posterUrl,
        ),
        parentBackdropItemId = seriesId,
        parentBackdropImageTags = listOfNotNull(
            images.put(
                itemId = seriesId,
                kind = ImageType.BACKDROP,
                url = show.backdropUrl,
            ),
        ),
        primaryImageAspectRatio = 16.0 / 9.0,
        userData = UserItemDataDto(
            key = id,
            played = watchedFraction >= 1.0,
            playedPercentage = watchedFraction * 100,
            // The saved position, not a fraction of TMDB's runtime: the release played can be longer or shorter.
            playbackPositionTicks = if (watchedFraction < 1.0) {
                (positionSeconds * TICKS_PER_SECOND).toLong()
            } else {
                0
            },
        ),
        mediaSources = listOf(
            placeholderSource(
                id = id,
                name = name,
                runTimeTicks = runTimeTicks,
            ),
        ),
    )
}

private fun TitleSummary.movieItem(images: ItemImages): JellyfinItem.Movie {
    val id = ItemRef.Movie(tmdbId).id()
    return JellyfinItem.Movie(
        id = id,
        name = name,
        productionYear = year,
        imageTags = listOfNotNull(
            images.put(
                itemId = id,
                kind = ImageType.PRIMARY,
                url = posterUrl,
            )?.let { ImageType.PRIMARY to it },
        ).toMap(),
        primaryImageAspectRatio = POSTER_ASPECT_RATIO,
        userData = UserItemDataDto(key = id),
        mediaSources = listOf(
            placeholderSource(
                id = id,
                name = name,
                runTimeTicks = null,
            ),
        ),
    )
}

private fun TitleDetail.movieItem(images: ItemImages): JellyfinItem.Movie {
    val id = ItemRef.Movie(summary.tmdbId).id()
    val runTimeTicks = runtimeMinutes?.let { it * TICKS_PER_MINUTE }
    val resumeSeconds = resume?.takeIf { it.target is PlayTarget.Movie }?.positionSeconds ?: 0.0
    return summary.movieItem(images).copy(
        overview = overview,
        genres = genres,
        runTimeTicks = runTimeTicks,
        backdropImageTags = listOfNotNull(
            images.put(
                itemId = id,
                kind = ImageType.BACKDROP,
                url = backdropUrl,
            ),
        ),
        imageTags = listOfNotNull(
            images.put(
                itemId = id,
                kind = ImageType.PRIMARY,
                url = summary.posterUrl,
            )?.let { ImageType.PRIMARY to it },
            images.put(
                itemId = id,
                kind = ImageType.LOGO,
                url = logoUrl,
            )?.let { ImageType.LOGO to it },
        ).toMap(),
        userData = UserItemDataDto(
            key = id,
            played = watched,
            isFavorite = inMyList,
            playbackPositionTicks = (resumeSeconds * TICKS_PER_SECOND).toLong(),
            playedPercentage = runTimeTicks?.takeIf { it > 0 }?.let { resumeSeconds * TICKS_PER_SECOND * 100 / it },
        ),
        mediaSources = listOf(
            placeholderSource(
                id = id,
                name = summary.name,
                runTimeTicks = runTimeTicks,
            ),
        ),
    )
}

private fun TitleSummary.seriesItem(images: ItemImages): JellyfinItem.Series {
    val id = ItemRef.Series(tmdbId).id()
    return JellyfinItem.Series(
        id = id,
        name = name,
        productionYear = year,
        imageTags = listOfNotNull(
            images.put(
                itemId = id,
                kind = ImageType.PRIMARY,
                url = posterUrl,
            )?.let { ImageType.PRIMARY to it },
        ).toMap(),
        primaryImageAspectRatio = POSTER_ASPECT_RATIO,
        userData = UserItemDataDto(key = id),
    )
}

private fun TitleDetail.seriesItem(images: ItemImages): JellyfinItem.Series {
    val id = ItemRef.Series(summary.tmdbId).id()
    val base = summary.seriesItem(images)
    return base.copy(
        overview = overview,
        genres = genres,
        communityRating = ratings.imdbRating,
        criticRating = ratings.rottenTomatoesPercent,
        childCount = seasons.count { it.number > 0 },
        backdropImageTags = listOfNotNull(
            images.put(
                itemId = id,
                kind = ImageType.BACKDROP,
                url = backdropUrl,
            ),
        ),
        imageTags = base.imageTags +
            listOfNotNull(
                images.put(
                    itemId = id,
                    kind = ImageType.LOGO,
                    url = logoUrl,
                )?.let { ImageType.LOGO to it },
            ),
        userData = UserItemDataDto(
            key = id,
            played = watched,
            isFavorite = inMyList,
        ),
    )
}

/** Set on playable items so clients offer playback; PlaybackInfo describes the real file once one is picked. */
private fun placeholderSource(
    id: String,
    name: String,
    runTimeTicks: Long?,
) = MediaSourceInfo(
    id = id,
    name = name,
    container = "mkv",
    runTimeTicks = runTimeTicks,
    mediaStreams = emptyList(),
    defaultAudioStreamIndex = null,
    directStreamUrl = "/Videos/$id/stream.mkv?static=true",
)
