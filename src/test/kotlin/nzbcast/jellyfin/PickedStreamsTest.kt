package nzbcast.jellyfin

import kotlinx.coroutines.runBlocking
import nzbcast.shared.PlayTarget
import kotlin.test.Test
import kotlin.test.assertEquals

class PickedStreamsTest {
    private val core = FakeCore()
    private val picked = PickedStreams(core)
    private val movie = PlayTarget.Movie(3)

    @Test
    fun `a title keeps its release until playback stops`() = runBlocking {
        val first = picked.streamId(movie)
        assertEquals(first, picked.streamId(movie))
        assertEquals(1, core.plays.size)

        picked.forget(movie)
        picked.streamId(movie)
        assertEquals(2, core.plays.size)
    }
}
