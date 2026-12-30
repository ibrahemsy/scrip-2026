package com.example.ai

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class AiVectorArtworkParserTest {
    @Test
    fun readsEditableVectorPathsAndKeepsColors() {
        val json = """{
            "title":"ذرة",
            "strokes":[
                {"colorHex":-15584170,"points":[{"x":10,"y":50},{"x":50,"y":10},{"x":90,"y":50}]},
                {"colorHex":-16711936,"points":[{"x":20,"y":20},{"x":80,"y":80}]}
            ]
        }"""
        val result = parseAiVectorArtwork(json, AiVisualKind.DRAWING)
        assertEquals("ذرة", result.title)
        assertEquals(2, result.strokes.size)
        assertEquals(3, result.strokes.first().points.size)
        assertEquals(-15584170L, result.strokes.first().colorHex)
    }

    @Test
    fun clampsGeneratedCoordinatesToVectorCanvas() {
        val json = """{"title":"سهم","strokes":[{"colorHex":255,"points":[{"x":-20,"y":140},{"x":50,"y":50}]}]}"""
        val result = parseAiVectorArtwork(json, AiVisualKind.SHAPE)
        assertEquals(0f, result.strokes.first().points.first().x)
        assertEquals(100f, result.strokes.first().points.first().y)
        assertEquals(-16776961L, result.strokes.first().colorHex)
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsEmptyOrInvalidVectorResult() {
        parseAiVectorArtwork("""{"title":"فارغ","strokes":[]}""", AiVisualKind.DRAWING)
    }
}
