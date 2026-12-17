package nzbcast.jellyfin

import kotlinx.serialization.Serializable

/** Client UI display preferences returned by `/DisplayPreferences/{id}`. */
@Serializable
internal data class DisplayPreferences(
    val id: String,
    val sortBy: String = ItemSortBy.SORT_NAME.apiName,
    val customPrefs: Map<String, String> = emptyMap(),
)
