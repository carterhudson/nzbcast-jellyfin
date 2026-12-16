package nzbcast.jellyfin

import kotlinx.coroutines.runBlocking
import nzbcast.shared.EpisodeSummary
import nzbcast.shared.MediaType
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class UserDataTest {
    private val core = FakeCore()
    private val items = JellyfinItems(ItemImages())

    @Test
    fun `a movie's marks are both as they are, not only the one changed`() = runBlocking {
        core.addTitle(
            type = MediaType.MOVIE,
            tmdbId = 3,
            watched = true,
            inMyList = true,
        )
        val marks = core.userData(
            ref = ItemRef.Movie(3),
            items = items,
        )
        assertEquals(true, marks?.played)
        assertEquals(true, marks?.isFavorite)
    }

    @Test
    fun `an episode's marks come from its progress`() = runBlocking {
        core.addTitle(
            type = MediaType.SHOW,
            tmdbId = 1,
        )
        core.seasons[1 to 1] = listOf(
            EpisodeSummary(
                season = 1,
                number = 2,
                name = "Episode 2",
                overview = "",
                stillUrl = null,
                airDate = null,
                runtimeMinutes = null,
                watchedFraction = 1.0,
            ),
        )
        val marks = core.userData(
            ref = ItemRef.Episode(
                tmdbId = 1,
                season = 1,
                episode = 2,
            ),
            items = items,
        )
        assertEquals(true, marks?.played)
    }

    @Test
    fun `no marks when TMDB cannot be reached`() = runBlocking {
        assertNull(
            core.userData(
                ref = ItemRef.Series(9),
                items = items,
            ),
        )
    }
}
