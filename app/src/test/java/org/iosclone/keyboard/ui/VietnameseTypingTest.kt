package org.iosclone.keyboard.ui

import org.iosclone.keyboard.layout.KeyType
import org.iosclone.keyboard.layout.LanguageLayout
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w393dp-h852dp-xxhdpi")
class VietnameseTypingTest {
    @Test fun commitsVietnameseAndLiteralWordsAtBoundaries() {
        val h = TypingHarness {
            enabledLanguages = listOf(LanguageLayout.VIETNAMESE)
            activeLanguage = LanguageLayout.VIETNAMESE
        }
        fun type(keys: String) {
            for (key in keys) {
                h.service.onText(key.toString(), -1f, -1f)
                h.idle(5)
            }
        }
        type("Nguoiwf")
        assertEquals("Người", h.text)
        h.service.onKey(h.keyboard.layout!!.rows.flatten().first { it.keyType == KeyType.SPACE })
        h.idle(20)
        type("test.")
        assertEquals("Người test.", h.text)
    }

    @Test fun typeAndSwitch() {
        val h = TypingHarness { enabledLanguages = listOf(LanguageLayout.VIETNAMESE, LanguageLayout.QWERTY); activeLanguage = LanguageLayout.VIETNAMESE }
        fun raw(s: String) { for (c in s) { h.service.onText(c.toString(), -1f, -1f); h.idle(5) } }
        raw("Tieengs")
        assertEquals("Tiếng", h.text)
        h.service.onKey(h.keyboard.layout!!.rows.flatten().first { it.keyType == KeyType.SPACE }); h.idle(20)
        raw("Vieetj")
        assertEquals("Tiếng Việt", h.text)
        h.service.onDelete(); h.idle(20)
        assertEquals("Tiếng Việ", h.text)
        h.service.onLanguageSelected(LanguageLayout.QWERTY); h.idle(20)
        raw("test")
        assertEquals("Tiếng Việtest", h.text)
    }
}
