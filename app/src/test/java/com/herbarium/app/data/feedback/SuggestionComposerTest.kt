package com.herbarium.app.data.feedback

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SuggestionComposerTest {

    private val diagnostics = "App 1.4.2 (8)\nAndroid 15 (SDK 35)\nPhone Google sdk_gphone64_x86_64"

    @Test
    fun noteKeepsTheTextAndAddsTheFooter() {
        assertEquals("Bigger text.\n\n---\n$diagnostics", SuggestionComposer.message("  Bigger text.  ", diagnostics))
    }

    @Test
    fun noteWithoutDiagnosticsIsJustTheText() {
        assertEquals("Hello", SuggestionComposer.message("Hello ", ""))
    }

    @Test
    fun longNoteIsCut() {
        val long = "a".repeat(SuggestionComposer.MAX_CHARS + 50)
        assertEquals(SuggestionComposer.MAX_CHARS, SuggestionComposer.message(long, "").length)
    }

    @Test
    fun formBodyUsesTheEntryIdAndEncodesTheText() {
        val body = SuggestionComposer.formBody("12345", "Bigger text.\nThanks & bye")
        assertEquals("entry.12345=Bigger+text.%0AThanks+%26+bye", body)
        assertFalse(body.contains("\n"))
    }

    @Test
    fun formUrlPointsAtTheFormResponse() {
        assertEquals(
            "https://docs.google.com/forms/d/e/abc123/formResponse",
            SuggestionComposer.formUrl("abc123"),
        )
    }

    @Test
    fun issueUrlIsPrefilledAndEncoded() {
        val url = SuggestionComposer.issueUrl("Suggestion: Bigger text", "Bigger text", diagnostics)
        assertTrue(url.startsWith("${SuggestionComposer.REPO_URL}/issues/new?title="))
        assertTrue(url.contains("body="))
        assertTrue(url.contains("App+1.4.2"))
        assertFalse(url.contains(" "))
    }

    @Test
    fun emptyTextStillGetsATitle() {
        assertEquals("Suggestion", SuggestionComposer.issueTitle("   "))
        assertEquals("Suggestion: Bigger text", SuggestionComposer.issueTitle("Bigger text\nmore"))
    }

    @Test
    fun formNeedsBothIds() {
        assertTrue(SuggestionComposer.isFormReady("abc", "123"))
        assertFalse(SuggestionComposer.isFormReady("", "123"))
        assertFalse(SuggestionComposer.isFormReady("abc", " "))
    }
}
