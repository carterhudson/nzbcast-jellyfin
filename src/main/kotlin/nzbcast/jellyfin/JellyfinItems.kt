package nzbcast.jellyfin

import nzbcast.shared.EpisodeSummary
import nzbcast.shared.PlayTarget
import nzbcast.shared.SeasonSummary
import nzbcast.shared.TitleDetail
import nzbcast.shared.TitleSummary

private const val TICKS_PER_MINUTE = 600_000_000L
private const val POSTER_ASPECT_RATIO = 2.0 / 3.0
private const val TICKS_PER_SECOND = 10_000_000L

/** Builds Jellyfin items from NzbCast's shows, remembering their pictures in [images]. */
internal class JellyfinItems(private val images: ItemImages) {
    fun views(): List<BaseItemDto> = listOf(showsView(), moviesView())

    fun showsView(): BaseItemDto = BaseItemDto(
        name = "Shows",
        id = ItemRef.ShowsView.id(),
        type = BaseItemKind.COLLECTION_FOLDER,
        isFolder = true,
        collectionType = CollectionType.TV_SHOWS,
    )

    fun moviesView(): BaseItemDto = BaseItemDto(
        name = "Movies",
        id = ItemRef.MoviesView.id(),
        type = BaseItemKind.COLLECTION_FOLDER,
        isFolder = true,
        collectionType = CollectionType.MOVIES,
    )

    /** A movie in a list: what TMDB's list gives. */
    fun movie(title: TitleSummary): BaseItemDto {
        val id = ItemRef.Movie(title.tmdbId).id()
        return BaseItemDto(
            name = title.name,
            id = id,
            type = BaseItemKind.MOVIE,
            mediaType = JellyfinMediaType.VIDEO,
            isFolder = false,
            parentId = ItemRef.MoviesView.id(),
            productionYear = title.year,
            imageTags = listOfNotNull(
                images.put(
                    itemId = id,
                    kind = ImageType.PRIMARY,
                    url = title.posterUrl,
                )?.let { ImageType.PRIMARY to it },
            ).toMap(),
            primaryImageAspectRatio = POSTER_ASPECT_RATIO,
            userData = UserItemDataDto(key = id),
            mediaSources = listOf(
                placeholderSource(
                    id = id,
                    name = title.name,
                    runTimeTicks = null,
                ),
            ),
        )
    }

    /** A movie opened on its own: its overview, length, logo and the viewer's place in it. */
    fun movie(detail: TitleDetail): BaseItemDto {
        val id = ItemRef.Movie(detail.summary.tmdbId).id()
        val runTimeTicks = detail.runtimeMinutes?.let { it * TICKS_PER_MINUTE }
        val resumeSeconds = detail.resume?.takeIf { it.target is PlayTarget.Movie }?.positionSeconds ?: 0.0
        return movie(detail.summary).copy(
            overview = detail.overview,
            genres = detail.genres,
            runTimeTicks = runTimeTicks,
            backdropImageTags = listOfNotNull(
                images.put(
                    itemId = id,
                    kind = ImageType.BACKDROP,
                    url = detail.backdropUrl,
                ),
            ),
            imageTags = listOfNotNull(
                images.put(
                    itemId = id,
                    kind = ImageType.PRIMARY,
                    url = detail.summary.posterUrl,
                )?.let { ImageType.PRIMARY to it },
                images.put(
                    itemId = id,
                    kind = ImageType.LOGO,
                    url = detail.logoUrl,
                )?.let { ImageType.LOGO to it },
            ).toMap(),
            userData = UserItemDataDto(
                key = id,
                played = detail.watched,
                isFavorite = detail.inMyList,
                playbackPositionTicks = (resumeSeconds * TICKS_PER_SECOND).toLong(),
                playedPercentage = runTimeTicks?.takeIf { it > 0 }?.let { resumeSeconds * TICKS_PER_SECOND * 100 / it },
            ),
            mediaSources = listOf(
                placeholderSource(
                    id = id,
                    name = detail.summary.name,
                    runTimeTicks = runTimeTicks,
                ),
            ),
        )
    }

    fun series(title: TitleSummary): BaseItemDto {
        val id = ItemRef.Series(title.tmdbId).id()
        return BaseItemDto(
            name = title.name,
            id = id,
            type = BaseItemKind.SERIES,
            isFolder = true,
            parentId = ItemRef.ShowsView.id(),
            productionYear = title.year,
            imageTags = listOfNotNull(
                images.put(
                    itemId = id,
                    kind = ImageType.PRIMARY,
                    url = title.posterUrl,
                )?.let { ImageType.PRIMARY to it },
            ).toMap(),
            primaryImageAspectRatio = POSTER_ASPECT_RATIO,
            userData = UserItemDataDto(key = id),
        )
    }

    fun series(detail: TitleDetail): BaseItemDto {
        val id = ItemRef.Series(detail.summary.tmdbId).id()
        return series(detail.summary).copy(
            overview = detail.overview,
            genres = detail.genres,
            communityRating = detail.ratings.imdbRating,
            criticRating = detail.ratings.rottenTomatoesPercent,
            childCount = detail.seasons.count { it.number > 0 },
            backdropImageTags = listOfNotNull(
                images.put(
                    itemId = id,
                    kind = ImageType.BACKDROP,
                    url = detail.backdropUrl,
                ),
            ),
            imageTags = series(detail.summary).imageTags +
                listOfNotNull(
                    images.put(
                        itemId = id,
                        kind = ImageType.LOGO,
                        url = detail.logoUrl,
                    )?.let { ImageType.LOGO to it },
                ),
            userData = UserItemDataDto(
                key = id,
                played = detail.watched,
                isFavorite = detail.inMyList,
            ),
        )
    }

    fun season(
        show: TitleDetail,
        season: SeasonSummary,
    ): BaseItemDto {
        val seriesId = ItemRef.Series(show.summary.tmdbId).id()
        val id = ItemRef.Season(
            tmdbId = show.summary.tmdbId,
            season = season.number,
        ).id()
        // A season shows the show's poster; TMDB's season posters are not fetched.
        val posterTag = images.put(
            itemId = id,
            kind = ImageType.PRIMARY,
            url = show.summary.posterUrl,
        )
        return BaseItemDto(
            name = season.name,
            id = id,
            type = BaseItemKind.SEASON,
            isFolder = true,
            indexNumber = season.number,
            parentId = seriesId,
            seriesId = seriesId,
            seriesName = show.summary.name,
            childCount = season.episodeCount,
            imageTags = listOfNotNull(posterTag?.let { ImageType.PRIMARY to it }).toMap(),
            seriesPrimaryImageTag = posterTag,
            primaryImageAspectRatio = POSTER_ASPECT_RATIO,
            userData = UserItemDataDto(
                key = id,
                played = season.episodeCount > 0 && season.watchedEpisodeCount >= season.episodeCount,
                unplayedItemCount = (season.episodeCount - season.watchedEpisodeCount).coerceAtLeast(0),
            ),
        )
    }

    fun episode(
        show: TitleDetail,
        episode: EpisodeSummary,
    ): BaseItemDto {
        val tmdbId = show.summary.tmdbId
        val seriesId = ItemRef.Series(tmdbId).id()
        val seasonId = ItemRef.Season(
            tmdbId = tmdbId,
            season = episode.season,
        ).id()
        val id = ItemRef.Episode(
            tmdbId = tmdbId,
            season = episode.season,
            episode = episode.number,
        ).id()
        val runTimeTicks = episode.runtimeMinutes?.let { it * TICKS_PER_MINUTE }
        return BaseItemDto(
            name = episode.name,
            id = id,
            type = BaseItemKind.EPISODE,
            mediaType = JellyfinMediaType.VIDEO,
            overview = episode.overview,
            premiereDate = episode.airDate?.let { "${it}T00:00:00.0000000Z" },
            runTimeTicks = runTimeTicks,
            indexNumber = episode.number,
            parentIndexNumber = episode.season,
            parentId = seasonId,
            seriesId = seriesId,
            seriesName = show.summary.name,
            seasonId = seasonId,
            imageTags = listOfNotNull(
                images.put(
                    itemId = id,
                    kind = ImageType.PRIMARY,
                    url = episode.stillUrl,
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
                played = episode.watchedFraction >= 1.0,
                playedPercentage = episode.watchedFraction * 100,
                // The saved position, not a fraction of TMDB's runtime: the release played can be longer or shorter.
                playbackPositionTicks = if (episode.watchedFraction < 1.0) {
                    (episode.positionSeconds * TICKS_PER_SECOND).toLong()
                } else {
                    0
                },
            ),
            mediaSources = listOf(
                placeholderSource(
                    id = id,
                    name = episode.name,
                    runTimeTicks = runTimeTicks,
                ),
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
        directStreamUrl = "/jellyfin/Videos/$id/stream.mkv?static=true",
    )
}
