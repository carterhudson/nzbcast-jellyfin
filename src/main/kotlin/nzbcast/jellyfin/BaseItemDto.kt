package nzbcast.jellyfin

import kotlinx.serialization.Serializable

/** A library item as Jellyfin describes one: a view, series, season or episode. Only the fields clients read. */
@Serializable
internal data class BaseItemDto(
    val name: String,
    val id: String,
    val type: BaseItemKind,
    val serverId: String = JellyfinServer.ID,
    val isFolder: Boolean = false,
    val collectionType: CollectionType? = null,
    val overview: String? = null,
    val productionYear: Int? = null,
    val premiereDate: String? = null,
    val communityRating: Double? = null,
    val criticRating: Int? = null,
    val genres: List<String>? = null,
    val runTimeTicks: Long? = null,
    val indexNumber: Int? = null,
    val parentIndexNumber: Int? = null,
    val parentId: String? = null,
    val seriesId: String? = null,
    val seriesName: String? = null,
    val seasonId: String? = null,
    val seasonName: String? = null,
    val childCount: Int? = null,
    val mediaType: JellyfinMediaType = JellyfinMediaType.UNKNOWN,
    val locationType: LocationType = LocationType.REMOTE,
    val imageTags: Map<ImageType, String> = emptyMap(),
    val backdropImageTags: List<String> = emptyList(),
    val seriesPrimaryImageTag: String? = null,
    val parentBackdropItemId: String? = null,
    val parentBackdropImageTags: List<String>? = null,
    val primaryImageAspectRatio: Double? = null,
    val userData: UserItemDataDto? = null,
    /** Set on episodes so clients offer playback; the real source comes from PlaybackInfo once a release is picked. */
    val mediaSources: List<MediaSourceInfo>? = null,
)
