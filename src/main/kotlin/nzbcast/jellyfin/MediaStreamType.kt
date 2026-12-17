package nzbcast.jellyfin

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** Track types inside a Jellyfin `MediaSourceInfo`. */
@Serializable
internal enum class MediaStreamType {
    @SerialName("Video")
    VIDEO,

    @SerialName("Audio")
    AUDIO,

    @SerialName("Subtitle")
    SUBTITLE,
}
