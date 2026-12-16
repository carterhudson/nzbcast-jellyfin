package nzbcast.jellyfin

import io.ktor.http.headersOf
import io.ktor.http.parametersOf
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class SignInRequiredTest {
    @Test
    fun `finding the server, signing in and images need no token, browsing and playing do`() {
        listOf(
            "/jellyfin/System/Info/Public",
            "/jellyfin/users/authenticatebyname",
            "/jellyfin/Items/2100000001000000000000000000000/Images/Primary",
            "/jellyfin/UserImage",
        ).forEach { assertTrue(isPublicPath(it), it) }
        listOf(
            "/jellyfin/Users/Me",
            "/jellyfin/Items/2100000001000000000000000000000/PlaybackInfo",
            "/jellyfin/Videos/2100000001000000000000000000000/stream.mkv",
        ).forEach { assertFalse(isPublicPath(it), it) }
    }

    @Test
    fun `the token comes from the MediaBrowser header, a token header or the api_key query`() {
        assertEquals(
            expected = "abc",
            actual = jellyfinToken(
                headers = headersOf("Authorization", """MediaBrowser Client="Swiftfin", DeviceId="d", Token="abc""""),
                query = parametersOf(),
            ),
        )
        assertEquals(
            expected = "abc",
            actual = jellyfinToken(
                headers = headersOf("Authorization", "MediaBrowser DeviceId=iPadOS_1, Token=abc, Version=1.7.2"),
                query = parametersOf(),
            ),
        )
        assertEquals(
            expected = "def",
            actual = jellyfinToken(
                headers = headersOf("X-Emby-Token", "def"),
                query = parametersOf(),
            ),
        )
        assertEquals(
            expected = "ghi",
            actual = jellyfinToken(
                headers = headersOf(),
                query = parametersOf("api_key", "ghi"),
            ),
        )
    }
}
