package nzbcast.jellyfin

import kotlinx.serialization.Serializable

/** The viewer's state for an item. [key] is required by the API; the item's id serves. */
@Serializable
internal data class UserItemDataDto(
    val key: String,
    val played: Boolean = false,
    val playedPercentage: Double? = null,
    val playbackPositionTicks: Long = 0,
    val isFavorite: Boolean = false,
    val unplayedItemCount: Int? = null,
)
