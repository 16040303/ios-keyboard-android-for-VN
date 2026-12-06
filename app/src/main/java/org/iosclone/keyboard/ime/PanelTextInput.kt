package org.iosclone.keyboard.ime

/** Append-only editor for the keyboard's own panels, which have no Android InputConnection. */
internal class PanelTextInput {
    private val committed = StringBuilder()
    private val telex = VietnameseTelexComposer()

    val preview: String get() = committed.toString() + telex.composing
    val finalText: String get() = committed.toString() + telex.textToCommit()

    fun append(text: String, useTelex: Boolean) {
        if (useTelex && text.length == 1 && text[0].isLetter()) {
            telex.input(text[0])
        } else {
            finishWord()
            committed.append(text)
        }
    }

    fun delete(): Boolean {
        if (!telex.isEmpty) telex.backspace()
        else if (committed.isNotEmpty()) committed.setLength(Character.offsetByCodePoints(committed, committed.length, -1))
        else return false
        return true
    }

    fun finishWord() {
        if (telex.isEmpty) return
        committed.append(telex.textToCommit())
        telex.clear()
    }

    fun replace(text: String = "") {
        telex.clear()
        committed.clear()
        committed.append(text)
    }
}
