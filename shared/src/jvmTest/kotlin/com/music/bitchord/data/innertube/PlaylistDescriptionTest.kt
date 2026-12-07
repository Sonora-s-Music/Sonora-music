package com.music.bitchord.data.innertube

import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class PlaylistDescriptionTest {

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
    fun `identifies editable playlist ids`() {
        assertTrue(InnertubeParser.isEditablePlaylistId("VLPLabc123"))
        assertTrue(InnertubeParser.isEditablePlaylistId("PLabc123"))
        assertFalse(InnertubeParser.isEditablePlaylistId("VLLM"))
        assertFalse(InnertubeParser.isEditablePlaylistId("VLRDCLAK5uy"))
        assertFalse(InnertubeParser.isEditablePlaylistId("VLMPREb_123"))
    }
}
