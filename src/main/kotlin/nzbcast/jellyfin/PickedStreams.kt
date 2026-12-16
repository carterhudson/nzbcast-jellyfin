package nzbcast.jellyfin

import nzbcast.api.NzbCore
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import nzbcast.api.Outcome
import nzbcast.shared.MediaType
import nzbcast.shared.PlayRequest
import nzbcast.shared.PlayResult
import nzbcast.shared.PlayTarget

/**
 * One release per title for Jellyfin. Jellyfin probes a file before it plays it, and seeks reopen it: each of those
 * requests reuses the release picked first, until the client says it stopped playing. The server keeps a stream
 * registered for as long as it runs, so stopping is what lets go of a pick.
 */
class PickedStreams(private val core: NzbCore) {
    /** A release picked for a title: the stream it plays from, and its source id, which a resume asks for again. */
    data class Pick(
        val streamId: String,
        val sourceId: String,
    )

    // ponytail: one lock for every title, so a second title waits while the first picks; lock per title if that bites.
    private val lock = Mutex()
    private val picked = mutableMapOf<PlayTarget, Pick>()

    /** The stream id for [target], racing releases the way the TV does when none is held; null when none plays. */
    suspend fun streamId(target: PlayTarget): String? = lock.withLock {
        heldPick(target)?.streamId ?: pick(
            PlayRequest(
                target = target,
                preferredSourceId = resumeSourceId(target),
            ),
        )
    }

    /** The release [target]'s resume point was saved on, so resuming after a restart plays the same one. */
    private suspend fun resumeSourceId(target: PlayTarget): String? {
        val [type, tmdbId] = when (target) {
            is PlayTarget.Movie -> MediaType.MOVIE to target.tmdbId
            is PlayTarget.Episode -> MediaType.SHOW to target.tmdbId
        }
        val resume = (core.detail(type = type, tmdbId = tmdbId) as? Outcome.Ok)?.value?.resume
        return resume?.takeIf { it.target == target }?.sourceId
    }

    /**
     * Marks the release held for [target] failed and picks another, as the TV does when mpv cannot play one: a
     * release can stream every byte and still hold no playable video, such as an obfuscated file.
     */
    suspend fun replace(target: PlayTarget): String? = lock.withLock {
        pick(
            PlayRequest(
                target = target,
                failedSourceId = picked.remove(target)?.sourceId,
            ),
        )
    }

    private suspend fun pick(request: PlayRequest): String? {
        val started = core.play(request) as? PlayResult.Started ?: return null
        val pick = Pick(
            streamId = started.streamUrl.substringAfterLast("/"),
            sourceId = started.source.id,
        )
        picked[request.target] = pick
        return pick.streamId
    }

    /** Lets go of the release held for [target], once the client stops playing it, so the next play picks again. */
    suspend fun forget(target: PlayTarget) {
        lock.withLock { picked.remove(target) }
    }

    /** The release already picked for [target] while its stream stays registered, without picking one. */
    suspend fun held(target: PlayTarget): Pick? = lock.withLock { heldPick(target) }

    private fun heldPick(target: PlayTarget): Pick? = picked[target]?.takeIf { core.isStreaming(it.streamId) }
}
