package nzbcast.jellyfin

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class JellyfinEnumsTest {
    @Test
    fun `every JellyfinItem subtype serializes with its Jellyfin Type discriminator`() {
        val viewJson = JellyfinJson.encodeToString<JellyfinItem>(
            LibraryViewItem(
                id = "view-1",
                name = "Shows",
                collectionType = CollectionType.TV_SHOWS,
            ),
        )
        assertTrue(""""Type":"CollectionFolder"""" in viewJson, viewJson)
        assertTrue(""""CollectionType":"tvshows"""" in viewJson, viewJson)
        assertTrue(""""LocationType":"FileSystem"""" in viewJson, viewJson)
        assertFalse(""""UserData"""" in viewJson, viewJson)
        assertFalse(""""MediaSources"""" in viewJson, viewJson)

        val pageJson = JellyfinJson.encodeToString(
            JellyfinItemPage(
                items = listOf(
                    MovieItem(
                        id = "movie-1",
                        name = "Movie",
                        providerIds = mapOf(ProviderId.TMDB to "42"),
                        imageTags = mapOf(ImageType.PRIMARY to "tag1"),
                    ),
                    SeriesItem(
                        id = "series-1",
                        name = "Series",
                        providerIds = mapOf(ProviderId.TMDB to "99"),
                    ),
                    SeasonItem(
                        id = "season-1",
                        name = "Season 1",
                        indexNumber = 1,
                        parentId = "series-1",
                        seriesId = "series-1",
                        seriesName = "Series",
                        childCount = 10,
                    ),
                    EpisodeItem(
                        id = "episode-1",
                        name = "Pilot",
                        indexNumber = 1,
                        parentIndexNumber = 1,
                        parentId = "season-1",
                        seriesId = "series-1",
                        seriesName = "Series",
                        seasonId = "season-1",
                    ),
                ),
            ),
        )
        assertTrue(""""Type":"Movie"""" in pageJson, pageJson)
        assertTrue(""""ProviderIds":{"Tmdb":"42"}""" in pageJson, pageJson)
        assertTrue(""""Container":"mkv"""" in pageJson, pageJson)
        assertTrue(""""ImageTags":{"Primary":"tag1"}""" in pageJson, pageJson)
        assertTrue(""""Type":"Series"""" in pageJson, pageJson)
        assertTrue(""""ProviderIds":{"Tmdb":"99"}""" in pageJson, pageJson)
        assertTrue(""""Type":"Season"""" in pageJson, pageJson)
        assertTrue(""""Type":"Episode"""" in pageJson, pageJson)
    }

    @Test
    fun `media source and media stream enums serialize to expected Jellyfin JSON names`() {
        val sourceJson = JellyfinJson.encodeToString(
            MediaSourceInfo(
                id = "1",
                name = "Show",
                container = "mkv",
                runTimeTicks = null,
                mediaStreams = emptyList(),
                defaultAudioStreamIndex = null,
                directStreamUrl = "/stream/1",
            ),
        )
        assertTrue(""""Protocol":"File"""" in sourceJson, sourceJson)
        assertTrue(""""Type":"Default"""" in sourceJson, sourceJson)

        val streamJson = JellyfinJson.encodeToString(
            MediaStream(
                type = MediaStreamType.VIDEO,
                index = 0,
                codec = "hevc",
            ),
        )
        assertTrue(""""Type":"Video"""" in streamJson, streamJson)
    }

    @Test
    fun `parses Jellyfin query enums ignoring case`() {
        assertEquals(BaseItemKind.SERIES, BaseItemKind.parse("series"))
        assertNull(BaseItemKind.parse("BoxSet"))

        assertEquals(ImageType.BACKDROP, ImageType.parse("backdrop"))
        assertNull(ImageType.parse("Banner"))

        assertEquals(ItemFilter.IS_RESUMABLE, ItemFilter.parse("isresumable"))
        assertNull(ItemFilter.parse("Unknown"))

        assertEquals(ItemSortBy.COMMUNITY_RATING, ItemSortBy.parse("communityrating"))
        assertNull(ItemSortBy.parse("Unknown"))

        assertEquals(SortOrder.DESCENDING, SortOrder.parse("descending"))
        assertNull(SortOrder.parse("Sideways"))
    }
}
