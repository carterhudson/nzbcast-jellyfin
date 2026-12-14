package nzbcast.jellyfin

import kotlinx.serialization.Serializable

@Serializable
internal data class SessionInfoDto(
    val id: String,
    val userId: String = JellyfinServer.USER_ID,
    val userName: String = JellyfinServer.USER_NAME,
    val serverId: String = JellyfinServer.ID,
    val isActive: Boolean = true,
)
