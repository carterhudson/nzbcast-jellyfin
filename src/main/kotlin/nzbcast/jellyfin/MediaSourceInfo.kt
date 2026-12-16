package nzbcast.jellyfin

import kotlinx.serialization.Serializable

/** The release picked for an item, offered for direct play only: the server never transcodes for Jellyfin apps. */
@Serializable
internal data class MediaSourceInfo(
    val id: String,
    val name: String,
    val container: String,
    val runTimeTicks: Long?,
    val mediaStreams: List<MediaStream>,
    val defaultAudioStreamIndex: Int?,
    val defaultSubtitleStreamIndex: Int = -1,
    val directStreamUrl: String,
    val protocol: String = "File",
    val type: String = "Default",
    val isRemote: Boolean = false,
    val supportsDirectPlay: Boolean = true,
    val supportsDirectStream: Boolean = true,
    val supportsTranscoding: Boolean = false,
    val requiresOpening: Boolean = false,
    val requiresClosing: Boolean = false,
)
