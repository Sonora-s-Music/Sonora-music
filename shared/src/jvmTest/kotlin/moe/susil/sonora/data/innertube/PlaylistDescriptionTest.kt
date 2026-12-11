package moe.susil.sonora.data.innertube

import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class PlaylistDescriptionTest {

    @Test
    fun `empty editable playlist ignores the description placeholder`() {
        val response = Json.parseToJsonElement(
            """
            { "header": { "musicEditablePlaylistDetailHeaderRenderer": {
              "editHeader": { "musicPlaylistEditHeaderRenderer": {
                "editDescription": { "runs": [{ "text": " Description " }] }
              } },
              "header": { "musicResponsiveHeaderRenderer": {
                "description": { "musicDescriptionShelfRenderer": {
                  "description": { "runs": [{ "text": "Description" }] }
                } }
              } }
            } } }
            """,
        )
        assertNull(InnertubeParser.parseDescription(response))
    }

    @Test
    fun `editable playlist keeps real text when another header shows the placeholder`() {
        val response = Json.parseToJsonElement(
            """
            { "header": { "musicEditablePlaylistDetailHeaderRenderer": {
              "editHeader": { "musicPlaylistEditHeaderRenderer": {
                "editDescription": { "runs": [{ "text": "Description of my favourite songs" }] }
              } },
              "header": { "musicResponsiveHeaderRenderer": {
                "description": { "runs": [{ "text": "Description" }] }
              } }
            } } }
            """,
        )
        assertEquals("Description of my favourite songs", InnertubeParser.parseDescription(response))
    }

    @Test
    fun `playlist header keeps the curator separate from the catalogue total`() {
        val response = Json.parseToJsonElement(
            """
            { "header": { "musicResponsiveHeaderRenderer": {
              "title": { "runs": [{ "text": "Late Night Drives" }] },
              "straplineTextOne": { "runs": [{ "text": "21 Savage" }] },
              "subtitle": { "runs": [{ "text": "Playlist" }] },
              "secondSubtitle": { "runs": [{ "text": "1,234 songs • 42 hours" }] }
            } } }
            """,
        )
        val header = InnertubeParser.parseBrowseHeader(response)
        assertEquals("21 Savage", header?.playlistAuthor)
        assertEquals(1234, header?.trackCount)
    }

    @Test
    fun `playlist header does not guess a total from views or duration`() {
        val response = Json.parseToJsonElement(
            """
            { "header": { "musicDetailHeaderRenderer": {
              "title": { "runs": [{ "text": "Favourites" }] },
              "subtitle": { "runs": [{ "text": "Playlist • Sonora • 12K views" }] },
              "secondSubtitle": { "runs": [{ "text": "42 minutes" }] }
            } } }
            """,
        )
        val header = InnertubeParser.parseBrowseHeader(response)
        assertEquals("Sonora", header?.playlistAuthor)
        assertNull(header?.trackCount)
    }

    @Test
    fun `parses playlist description from shelf, header, and editable playlist header`() {
        val fromShelf = Json.parseToJsonElement(
            """
            { "header": { "musicResponsiveHeaderRenderer": {
              "title": { "runs": [ { "text": "Late Night Drives" } ] },
              "description": { "musicDescriptionShelfRenderer": {
                "description": { "runs": [ { "text": "Quiet songs for midnight roads." } ] }
              } }
            } } }
            """,
        )
        assertEquals("Quiet songs for midnight roads.", InnertubeParser.parseDescription(fromShelf))

        val fromHeaderRuns = Json.parseToJsonElement(
            """
            { "header": { "musicDetailHeaderRenderer": {
              "title": { "runs": [ { "text": "Favourites" } ] },
              "description": { "runs": [ { "text": "Handpicked tracks" } ] }
            } } }
            """,
        )
        assertEquals("Handpicked tracks", InnertubeParser.parseDescription(fromHeaderRuns))

        val fromEditableHeader = Json.parseToJsonElement(
            """
            { "header": { "musicEditablePlaylistDetailHeaderRenderer": {
              "editHeader": { "musicPlaylistEditHeaderRenderer": {
                "editDescription": { "runs": [ { "text": "Editable playlist note" } ] }
              } }
            } } }
            """,
        )
        assertEquals("Editable playlist note", InnertubeParser.parseDescription(fromEditableHeader))
    }

    @Test
    fun `playlist header ignores visibility labels when picking playlist author`() {
        val unlistedOnly = Json.parseToJsonElement(
            """
            { "header": { "musicResponsiveHeaderRenderer": {
              "title": { "runs": [{ "text": "Late Night Drives" }] },
              "subtitle": { "runs": [{ "text": "Playlist • Unlisted" }] },
              "secondSubtitle": { "runs": [{ "text": "12 songs" }] }
            } } }
            """,
        )
        assertNull(InnertubeParser.parseBrowseHeader(unlistedOnly)?.playlistAuthor)

        val privateWithStrapline = Json.parseToJsonElement(
            """
            { "header": { "musicResponsiveHeaderRenderer": {
              "title": { "runs": [{ "text": "Saved Mix" }] },
              "straplineTextOne": { "runs": [{ "text": "Susil Kumar" }] },
              "subtitle": { "runs": [{ "text": "Playlist • Private • 2026" }] }
            } } }
            """,
        )
        assertEquals("Susil Kumar", InnertubeParser.parseBrowseHeader(privateWithStrapline)?.playlistAuthor)
    }

    @Test
    fun `identifies editable playlist ids`() {
        assertTrue(InnertubeParser.isEditablePlaylistId("VLPLabc123"))
        assertTrue(InnertubeParser.isEditablePlaylistId("PLabc123"))
        assertFalse(InnertubeParser.isEditablePlaylistId("VLLM"))
        assertFalse(InnertubeParser.isEditablePlaylistId("VLRDCLAK5uy"))
        assertFalse(InnertubeParser.isEditablePlaylistId("VLMPREb_123"))
    }
}
