package nzbcast.jellyfin

import kotlinx.serialization.Serializable

/** What the one user may do: play everything, change nothing on the server. */
@Serializable
internal data class UserPolicy(
    val isAdministrator: Boolean = false,
    val isHidden: Boolean = false,
    val isDisabled: Boolean = false,
    val enableAllFolders: Boolean = true,
    val enableMediaPlayback: Boolean = true,
    val enableAudioPlaybackTranscoding: Boolean = true,
    val enableVideoPlaybackTranscoding: Boolean = true,
    val enablePlaybackRemuxing: Boolean = true,
    val enableContentDeletion: Boolean = false,
    val enableContentDownloading: Boolean = false,
    val enableRemoteAccess: Boolean = true,
    val authenticationProviderId: String = "Jellyfin.Server.Implementations.Users.DefaultAuthenticationProvider",
    val passwordResetProviderId: String = "Jellyfin.Server.Implementations.Users.DefaultPasswordResetProvider",
)
