package org.iosclone.keyboard.ui

import android.view.View
import android.view.ViewGroup
import android.view.inputmethod.EditorInfo
import org.iosclone.keyboard.layout.KeyType
import org.iosclone.keyboard.layout.LanguageLayout
import org.iosclone.keyboard.translate.KeyboardTranslator
import org.iosclone.keyboard.writingtools.WritingToolsPanelView
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w393dp-h852dp-xxhdpi")
class VietnameseTypingTest {
    @Test fun telexWorksInFilterFieldsWithoutSuggestions() {
        val inputType = EditorInfo.TYPE_CLASS_TEXT or EditorInfo.TYPE_TEXT_VARIATION_FILTER or
            EditorInfo.TYPE_TEXT_FLAG_NO_SUGGESTIONS
        val h = TypingHarness(inputType) {
            enabledLanguages = listOf(LanguageLayout.VIETNAMESE)
            activeLanguage = LanguageLayout.VIETNAMESE
        }
        h.reportSelectionChanges()
        h.type("Tieengs Vieetj ")
        assertEquals("Tiếng Việt ", h.text)
    }

    @Test fun passwordEmailAndAddressFieldsKeepLiteralInput() {
        val variations = listOf(
            EditorInfo.TYPE_TEXT_VARIATION_PASSWORD,
            EditorInfo.TYPE_TEXT_VARIATION_EMAIL_ADDRESS,
            EditorInfo.TYPE_TEXT_VARIATION_URI
        )
        for (variation in variations) {
            val h = TypingHarness(EditorInfo.TYPE_CLASS_TEXT or variation) {
                enabledLanguages = listOf(LanguageLayout.VIETNAMESE)
                activeLanguage = LanguageLayout.VIETNAMESE
            }
            h.type("tieengs")
            assertEquals("Editor variation $variation", "tieengs", h.text)
            assertFalse(h.service.isComposing())
        }
    }

    @Test fun driftingToneTapIsNotSwallowedByGlideTyping() {
        val h = TypingHarness {
            enabledLanguages = listOf(LanguageLayout.VIETNAMESE)
            activeLanguage = LanguageLayout.VIETNAMESE
            gestureTypingEnabled = true
        }
        h.reportSelectionChanges()
        h.type("Chao")
        val f = h.keyLabeled("f")
        val widthDp = f.bounds.width() / h.root.resources.displayMetrics.density
        h.gesture(f, listOf(widthDp * 1.8f to 0f, widthDp * 1.05f to 0f))
        assertEquals("Chào", h.text)
        h.type(" ")
        assertEquals("Chào ", h.text)
    }

    @Test fun translateTypesTelexEvenWithTheEnglishLayoutAndInsertsCurrentResult() {
        val h = TypingHarness {
            translationEnabled = true
            translationSourceLang = "vi"
            translationTargetLang = "en"
            activeLanguage = LanguageLayout.QWERTY
        }
        h.service.translator = object : KeyboardTranslator {
            override suspend fun prepare(from: String, to: String) {}
            override suspend fun translate(text: String, from: String, to: String) = "[$from → $to] $text"
        }
        h.service.startTranslate()
        h.idle()
        h.type("Nguoiwf \b")
        assertEquals("Người", h.service.translatePanelForTest()!!.sourceText)
        h.type(" test")
        assertEquals("", h.text)
        // Submit before the live translation debounce has elapsed.
        h.service.onKey(h.keyOf(KeyType.RETURN))
        h.idle(250)
        assertEquals("[vi → en] Người test ", h.text)
        assertEquals("", h.service.translatePanelForTest()!!.sourceText)
    }

    @Test fun writingToolsKeepsTelexInTheInstructionUntilTheApplyButtonSubmitsIt() {
        val h = TypingHarness {
            appLanguage = "vi"
            enabledLanguages = listOf(LanguageLayout.VIETNAMESE, LanguageLayout.QWERTY)
            activeLanguage = LanguageLayout.VIETNAMESE
            writingToolsSetupDeclined = true
        }
        h.strip.onWritingToolsRequested!!.invoke()
        val panel = h.find(WritingToolsPanelView::class.java)!!
        panel.onDescribeRequested!!.invoke()
        "Vieets".forEach { h.service.onText(it.toString(), -1f, -1f) }
        h.service.onKey(h.keyOf(KeyType.SPACE))
        "laij".forEach { h.service.onText(it.toString(), -1f, -1f) }
        h.service.onDelete()
        assertEquals("Viết lạ", panel.instruction)
        h.service.onText("i", -1f, -1f)
        h.service.onLanguageSelected(LanguageLayout.QWERTY)
        h.service.onKey(h.keyOf(KeyType.SPACE))
        "test".forEach { h.service.onText(it.toString(), -1f, -1f) }

        fun applyButton(view: View): View? {
            if (view.contentDescription == "Áp dụng") return view
            if (view is ViewGroup) for (i in 0 until view.childCount) applyButton(view.getChildAt(i))?.let { return it }
            return null
        }
        applyButton(panel)!!.performClick()
        assertFalse(panel.isDescribing)
        assertEquals("Viết lại test", panel.instruction)
        assertEquals("", h.text)
    }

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
