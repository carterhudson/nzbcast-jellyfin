package nzbcast.jellyfin

import kotlinx.serialization.Serializable

@Serializable
internal data class AuthenticationResult(
    val user: UserDto = UserDto(),
    val sessionInfo: SessionInfoDto,
    val accessToken: String = JellyfinServer.ACCESS_TOKEN,
    val serverId: String = JellyfinServer.ID,
)
