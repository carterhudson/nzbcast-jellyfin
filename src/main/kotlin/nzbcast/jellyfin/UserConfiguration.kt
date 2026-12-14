package nzbcast.jellyfin

import kotlinx.serialization.Serializable

/** The viewer's playback preferences, with Jellyfin's defaults. Swiftfin reads these to pick tracks. */
@Serializable
internal data class UserConfiguration(
    val playDefaultAudioTrack: Boolean = true,
    val subtitleLanguagePreference: String = "",
    val subtitleMode: String = "Default",
    val displayMissingEpisodes: Boolean = false,
    val hidePlayedInLatest: Boolean = true,
    val rememberAudioSelections: Boolean = true,
    val rememberSubtitleSelections: Boolean = true,
    val enableNextEpisodeAutoPlay: Boolean = true,
    val enableLocalPassword: Boolean = false,
    val displayCollectionsView: Boolean = false,
    val groupedFolders: List<String> = emptyList(),
    val orderedViews: List<String> = emptyList(),
    val latestItemsExcludes: List<String> = emptyList(),
    val myMediaExcludes: List<String> = emptyList(),
)
