package nzbcast.jellyfin

import kotlinx.coroutines.runBlocking
import nzbcast.shared.MediaType
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class ImageUrlTest {
    private val core = FakeCore().apply {
        addTitle(
            type = MediaType.SHOW,
            tmdbId = 1,
        )
    }
    private val images = ItemImages()
    private val items = JellyfinItems(images)
    private val showId = ItemRef.Series(1).id()

    private fun imageUrl(signedIn: Boolean) = runBlocking {
        core.imageUrl(
            itemId = showId,
            kind = "Primary",
            signedIn = signedIn,
            items = items,
            images = images,
        )
    }

    @Test
    fun `a picture not yet listed is not looked up for a client that has not signed in`() {
        assertNull(imageUrl(signedIn = false))
        assertEquals(emptyList(), core.detailCalls)
    }

    @Test
    fun `a picture looked up once is remembered`() {
        assertEquals("https://image.example/1.jpg", imageUrl(signedIn = true))
        assertEquals("https://image.example/1.jpg", imageUrl(signedIn = false))
        assertEquals(1, core.detailCalls.size)
    }
}
