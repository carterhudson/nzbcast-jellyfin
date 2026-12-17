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
    /** Left out until a release is probed: Swiftfin keeps the first default it sees, and -1 would mean off. */
    val defaultSubtitleStreamIndex: Int? = null,
    val directStreamUrl: String,
    val protocol: MediaProtocol = MediaProtocol.FILE,
    val type: MediaSourceType = MediaSourceType.DEFAULT,
    val isRemote: Boolean = false,
    val supportsDirectPlay: Boolean = true,
    val supportsDirectStream: Boolean = true,
    val supportsTranscoding: Boolean = false,
    val requiresOpening: Boolean = false,
    val requiresClosing: Boolean = false,
    val path: String? = null,
    val size: Long? = null,
    val bitrate: Long? = null,
    val supportsProbing: Boolean = true,
)
