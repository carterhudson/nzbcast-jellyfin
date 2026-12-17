package nzbcast.jellyfin

import kotlinx.serialization.Serializable

/**
 * One track of a media source. [index] is ffprobe's, which is how clients ask for a track. Swiftfin tells tracks of the
 * same language apart by [title] when it matches them to its player's.
 */
@Serializable
internal data class MediaStream(
    val type: MediaStreamType,
    val index: Int,
    val codec: String,
    val language: String? = null,
    val title: String? = null,
    val displayTitle: String? = null,
    val isDefault: Boolean = false,
    val isExternal: Boolean = false,
    val isForced: Boolean = false,
)
