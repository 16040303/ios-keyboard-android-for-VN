package org.iosclone.keyboard

import org.iosclone.keyboard.ime.VietnameseTelexComposer
import org.iosclone.keyboard.layout.LanguageLayout
import org.iosclone.keyboard.layout.KeyboardLayoutFactory
import org.junit.Assert.assertEquals
import org.junit.Test

class VietnameseTelexTest {
    @Test fun commonVietnameseSpellingsStayStableWhileTyping() {
        val cases = mapOf(
            "nguwoif" to "người",
            "nguwowif" to "người",
            "huow" to "huơ",
            "huwo" to "huơ",
            "huowu" to "hươu",
            "thuowr" to "thuở",
            "thuowrng" to "thưởng",
            "duowngdf" to "đường",
            "vieet" to "viêt",
            "w" to "ư",
            "ww" to "w",
            "test" to "test",
            "USB" to "USB",
            "swift" to "swift",
            "staff" to "staff"
        )
        for ((keys, expected) in cases) {
            val composer = VietnameseTelexComposer().apply { keys.forEach(::input) }
            assertEquals(keys, expected, composer.composing)
            assertEquals(keys, expected, composer.textToCommit())
        }
    }

    @Test fun backspaceRemovesTheVisibleLetterFromLiteralInput() {
        val composer = VietnameseTelexComposer().apply { "USB".forEach(::input) }
        composer.backspace()
        assertEquals("US", composer.composing)
        composer.input('B')
        assertEquals("USB", composer.textToCommit())
    }

    @Test fun commitsLateModifiersAndPreservesLiteralInput() {
        val cases = mapOf(
            "nguoiwf" to "người",
            "muoios" to "muối",
            "NGUOIWF" to "NGƯỜI",
            "huyeets" to "huyết",
            "test" to "test",
            "USB" to "USB",
            "swift" to "swift",
            "ass" to "as",
            "aasz" to "a"
        )
        for ((keys, expected) in cases) {
            val composer = VietnameseTelexComposer().apply { keys.forEach(::input) }
            assertEquals(keys, expected, composer.textToCommit())
        }
    }

    @Test fun offlineCases() {
        val base = mapOf("a" to "aàáảãạ", "aw" to "ăằắẳẵặ", "aa" to "âầấẩẫậ", "e" to "eèéẻẽẹ", "ee" to "êềếểễệ", "i" to "iìíỉĩị", "o" to "oòóỏõọ", "oo" to "ôồốổỗộ", "ow" to "ơờớởỡợ", "u" to "uùúủũụ", "uw" to "ưừứửữự", "y" to "yỳýỷỹỵ")
        fun checkWord(keys: String, expected: String) = assertEquals(keys, expected, VietnameseTelexComposer().apply { keys.forEach(::input) }.composing)
        for ((keys,chars) in base) for ((i,mod) in listOf("","f","s","r","x","j").withIndex()) { checkWord(keys+mod,chars[i].toString()); checkWord((keys+mod).uppercase(),chars[i].uppercaseChar().toString()) }
        for ((keys,word) in mapOf("tieengs" to "tiếng", "Vieetj" to "Việt", "dduowngf" to "đường", "thuwowngr" to "thưởng", "nguyeenx" to "nguyễn", "quys" to "quý", "gias" to "giá", "hoaf" to "hòa", "hoasn" to "hoán", "khoer" to "khỏe", "huynhf" to "huỳnh", "cuwra" to "cửa", "thuyeenf" to "thuyền", "DDUOWNGF" to "ĐƯỜNG", "ass" to "as", "aaa" to "aa", "ddd" to "dd", "aww" to "aw", "aasz" to "a", "asf" to "à", "ddaz" to "da")) checkWord(keys,word)
        val c = VietnameseTelexComposer().apply { "hoasn".forEach(::input) }; c.backspace(); assertEquals("hóa", c.composing); c.clear(); assertEquals("",c.composing)
        assertEquals(LanguageLayout.VIETNAMESE, LanguageLayout.fromLocale("vi-VN"))
        assertEquals(KeyboardLayoutFactory.baseLetterRows(LanguageLayout.QWERTY), KeyboardLayoutFactory.baseLetterRows(LanguageLayout.VIETNAMESE))
    }
}
