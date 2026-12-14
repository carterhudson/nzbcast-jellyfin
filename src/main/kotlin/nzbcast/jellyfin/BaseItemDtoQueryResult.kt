package nzbcast.jellyfin

import kotlinx.serialization.Serializable

@Serializable
internal data class BaseItemDtoQueryResult(
    val items: List<BaseItemDto>,
    val totalRecordCount: Int = items.size,
    val startIndex: Int = 0,
)
