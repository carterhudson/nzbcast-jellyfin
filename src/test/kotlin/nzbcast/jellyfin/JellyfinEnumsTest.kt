package nzbcast.jellyfin

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class JellyfinEnumsTest {
    @Test
    fun `enums serialize to expected Jellyfin JSON names`() {
        val itemJson = JellyfinJson.encodeToString(
            BaseItemDto(
                name = "Shows",
                id = "1",
                type = BaseItemKind.COLLECTION_FOLDER,
                collectionType = CollectionType.TV_SHOWS,
                imageTags = mapOf(ImageType.PRIMARY to "tag1"),
            ),
        )
        assertTrue(""""Type":"CollectionFolder"""" in itemJson, itemJson)
        assertTrue(""""CollectionType":"tvshows"""" in itemJson, itemJson)
        assertTrue(""""MediaType":"Unknown"""" in itemJson, itemJson)
        assertTrue(""""LocationType":"Remote"""" in itemJson, itemJson)
        assertTrue(""""ImageTags":{"Primary":"tag1"}""" in itemJson, itemJson)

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
