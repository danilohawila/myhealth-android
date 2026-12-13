package com.myhealth.app.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class GalleryPickerHelperTest {

    @Test
    fun `launchWithFallback succeeds on first candidate without evaluating later ones`() {
        var secondEvaluated = false
        val launched = mutableListOf<String>()

        val error = GalleryPickerHelper.launchWithFallback(
            candidates = listOf(
                { "ACTION_PICK" },
                {
                    secondEvaluated = true
                    "ACTION_GET_CONTENT"
                }
            ),
            launch = { launched.add(it) }
        )

        assertNull(error)
        assertEquals(listOf("ACTION_PICK"), launched)
        assertEquals(false, secondEvaluated)
    }

    @Test
    fun `launchWithFallback falls back to later candidate when earlier ones throw`() {
        val launched = mutableListOf<String>()

        val error = GalleryPickerHelper.launchWithFallback(
            candidates = listOf(
                { "ACTION_PICK" },
                { "ACTION_GET_CONTENT" },
                { "ACTION_OPEN_DOCUMENT" }
            ),
            launch = { intent ->
                launched.add(intent)
                if (intent != "ACTION_OPEN_DOCUMENT") {
                    throw SecurityException("Unavailable: $intent")
                }
            }
        )

        assertNull(error)
        assertEquals(
            listOf("ACTION_PICK", "ACTION_GET_CONTENT", "ACTION_OPEN_DOCUMENT"),
            launched
        )
    }

    @Test
    fun `launchWithFallback returns last exception when all candidates fail`() {
        val error = GalleryPickerHelper.launchWithFallback(
            candidates = listOf(
                { "ACTION_PICK" },
                { "ACTION_OPEN_DOCUMENT" }
            ),
            launch = { intent ->
                if (intent == "ACTION_PICK") {
                    throw IllegalStateException("first failure")
                } else {
                    throw UnsupportedOperationException("last failure")
                }
            }
        )

        assertTrue(error is UnsupportedOperationException)
        assertEquals("last failure", error?.message)
    }

    @Test
    fun `collectSelectedUris deduplicates non-null clip items and respects maxCount`() {
        val result = GalleryPickerHelper.collectSelectedUris(
            clipUris = listOf("uri://1", null, "uri://2", "uri://1", "uri://3"),
            singleUri = "uri://single",
            maxCount = 2
        )

        assertEquals(listOf("uri://1", "uri://2"), result)
    }

    @Test
    fun `collectSelectedUris falls back to singleUri or empty when clipUris is null`() {
        assertEquals(
            listOf("uri://single"),
            GalleryPickerHelper.collectSelectedUris(clipUris = null, singleUri = "uri://single")
        )
        assertEquals(
            emptyList<String>(),
            GalleryPickerHelper.collectSelectedUris<String>(clipUris = null, singleUri = null)
        )
    }
}
