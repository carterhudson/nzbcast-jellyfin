package nzbcast.jellyfin

import kotlinx.serialization.Serializable

/** One track of a media source. [index] is ffprobe's, which is how clients ask for a track. */
@Serializable
internal data class MediaStream(
    val type: String,
    val index: Int,
    val codec: String,
    val language: String? = null,
    val displayTitle: String? = null,
    val isDefault: Boolean = false,
    val isExternal: Boolean = false,
    val isForced: Boolean = false,
)
