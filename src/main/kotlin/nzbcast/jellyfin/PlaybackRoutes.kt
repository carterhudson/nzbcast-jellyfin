package nzbcast.jellyfin

import nzbcast.api.NzbCore
import nzbcast.api.ProbedMedia
import nzbcast.api.TrackChoice
import io.ktor.http.ContentType
import io.ktor.http.HttpStatusCode
import io.ktor.server.application.ApplicationCall
import io.ktor.server.response.respond
import io.ktor.server.response.respondText
import io.ktor.server.response.respondBytes
import io.ktor.server.response.respondRedirect
import io.ktor.server.routing.Route
import io.ktor.server.routing.get
import io.ktor.server.routing.head
import io.ktor.server.routing.post
import nzbcast.api.Outcome
import nzbcast.shared.MediaType
import nzbcast.shared.PlayTarget
import nzbcast.shared.ProgressReport

private const val TICKS_PER_SECOND = 10_000_000L
private const val MAX_BITRATE_TEST_BYTES = 20_000_000
private const val MAX_REJECTED_RELEASES = 5

/**
 * Playing an episode or a movie. PlaybackInfo picks a release the way the TV does and describes its tracks; the client
 * then asks for /Videos/{id}/stream, which redirects to the release's stream with its HTTP ranges.
 */
internal fun Route.playbackRoutes(core: NzbCore) {
    val picked = PickedStreams(core)

    suspend fun ApplicationCall.playbackInfo() {
        val itemId = parameters["itemId"].orEmpty()
        val target = itemRef(itemId)?.playTarget() ?: return respond(HttpStatusCode.NotFound)
        suspend fun tracks(media: ProbedMedia?) = media?.let { core.chooseTracks(target = target, media = it) }

        var streamId = picked.streamId(target) ?: return respond(HttpStatusCode.NotFound)
        var media = core.probe(streamId)
        var tracks = tracks(media)
        // A release ffprobe cannot read, or without the audio and subtitles the settings ask for, is marked failed and
        // the next one tried, a few times at most.
        repeat(MAX_REJECTED_RELEASES) {
            if (tracks != null) return@repeat
            if (media != null) println("Stream $streamId lacks the audio or subtitle language wanted; trying another")
            streamId = picked.replace(target) ?: return respond(HttpStatusCode.NotFound)
            media = core.probe(streamId)
            tracks = tracks(media)
        }
        val probed = media ?: return respond(HttpStatusCode.NotFound)
        val choice = tracks ?: return respond(HttpStatusCode.NotFound)
        respondJellyfin(
            PlaybackInfoResponse(
                mediaSources = listOf(
                    probed.toSource(
                        itemId = itemId,
                        tracks = choice,
                    ),
                ),
                playSessionId = streamId,
            ),
        )
    }

    suspend fun ApplicationCall.stream() {
        // The path's last part is "stream" or "stream.mkv": clients add the container's extension or not.
        if (!parameters["file"].orEmpty().startsWith("stream")) return respond(HttpStatusCode.NotFound)
        val target = itemRef(parameters["itemId"].orEmpty())?.playTarget() ?: return respond(HttpStatusCode.NotFound)
        val streamId = picked.streamId(target) ?: return respond(HttpStatusCode.NotFound)
        respondRedirect(core.streamPath(streamId))
    }

    // ponytail: looks the show up on TMDB for every report, one call every few seconds while something plays;
    // remember the summary per playing title if that adds up.
    suspend fun recordProgress(report: PlaybackProgressInfo) {
        val target = itemRef(report.itemId)?.playTarget() ?: return
        val positionTicks = report.positionTicks ?: return
        val pick = picked.held(target) ?: return
        val durationSeconds = core.probe(pick.streamId)?.durationSeconds ?: return
        val [type, tmdbId] = when (target) {
            is PlayTarget.Movie -> MediaType.MOVIE to target.tmdbId
            is PlayTarget.Episode -> MediaType.SHOW to target.tmdbId
        }
        val title = (core.detail(type = type, tmdbId = tmdbId) as? Outcome.Ok)?.value ?: return
        core.recordProgress(
            ProgressReport(
                title = title.summary,
                target = target,
                positionSeconds = positionTicks.toDouble() / TICKS_PER_SECOND,
                durationSeconds = durationSeconds,
                sourceId = pick.sourceId,
            ),
        )
    }

    // Clients time this download to choose a bitrate; capped so one request cannot ask for gigabytes.
    get("/Playback/BitrateTest") {
        val size = (call.query(JellyfinQuery.SIZE)?.toIntOrNull() ?: 0).coerceIn(0, MAX_BITRATE_TEST_BYTES)
        call.respondBytes(
            bytes = ByteArray(size),
            contentType = ContentType.Application.OctetStream,
        )
    }
    for (path in listOf("/Sessions/Playing", "/Sessions/Playing/Progress")) {
        post(path) {
            recordProgress(call.receiveJellyfin())
            call.respond(HttpStatusCode.NoContent)
        }
    }
    post("/Sessions/Playing/Stopped") {
        val report = call.receiveJellyfin<PlaybackProgressInfo>()
        recordProgress(report)
        itemRef(report.itemId)?.playTarget()?.let { picked.forget(it) }
        call.respond(HttpStatusCode.NoContent)
    }
    get("/MediaSegments/{itemId}") {
        call.respondText(
            text = """{"Items":[],"TotalRecordCount":0,"StartIndex":0}""",
            contentType = ContentType.Application.Json,
        )
    }
    get("/Items/{itemId}/PlaybackInfo") { call.playbackInfo() }
    post("/Items/{itemId}/PlaybackInfo") { call.playbackInfo() }
    get("/Videos/{itemId}/{file}") { call.stream() }
    head("/Videos/{itemId}/{file}") { call.stream() }
}

private fun ItemRef.playTarget(): PlayTarget? = when (this) {
    is ItemRef.Movie -> PlayTarget.Movie(tmdbId)
    is ItemRef.Episode -> PlayTarget.Episode(
        tmdbId = tmdbId,
        season = season,
        episode = episode,
    )
    else -> null
}

private fun ProbedMedia.toSource(
    itemId: String,
    tracks: TrackChoice,
): MediaSourceInfo {
    val container = when {
        "matroska" in container -> "mkv"
        "mp4" in container -> "mp4"
        else -> container.substringBefore(',')
    }
    return MediaSourceInfo(
        id = itemId,
        name = itemId,
        container = container,
        runTimeTicks = (durationSeconds * TICKS_PER_SECOND).toLong().takeIf { it > 0 },
        mediaStreams = listOf(
            MediaStream(
                type = MediaStreamType.VIDEO,
                index = video.index,
                codec = video.codec,
                isDefault = true,
            ),
        ) + audio.map { track ->
            MediaStream(
                type = MediaStreamType.AUDIO,
                index = track.index,
                codec = track.codec,
                language = track.language,
                title = track.title,
                displayTitle = listOfNotNull(track.language, track.title, track.codec.uppercase()).joinToString(" "),
                isDefault = track.index == tracks.audioIndex,
            )
        } + subtitles.map { track ->
            MediaStream(
                type = MediaStreamType.SUBTITLE,
                index = track.index,
                codec = track.codec,
                language = track.language,
                title = track.title,
                displayTitle = listOfNotNull(
                    track.language,
                    track.title ?: "Forced".takeIf { track.forced },
                    track.codec.uppercase(),
                ).joinToString(" "),
                isDefault = track.index == tracks.subtitleIndex,
                isForced = track.forced,
            )
        },
        defaultAudioStreamIndex = tracks.audioIndex,
        // Jellyfin's -1 starts with subtitles off.
        defaultSubtitleStreamIndex = tracks.subtitleIndex ?: -1,
        directStreamUrl = "/jellyfin/Videos/$itemId/stream.$container?static=true",
    )
}
