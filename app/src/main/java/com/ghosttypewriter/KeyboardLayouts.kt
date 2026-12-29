package com.ghosttypewriter

enum class KeyboardMode {
    ENGLISH,
    AVRO,
    PROBHAT,
    SYMBOLS,
    EMOJI
}

data class KeySpec(
    val label: String,
    val output: String = label,
    val weight: Float = 1f,
    val isRound: Boolean = true,
    val isRed: Boolean = false,
    val isPill: Boolean = false,
    val code: String = ""
)

object KeyboardLayouts {

    private fun round(vararg labels: String): List<KeySpec> = labels.map { KeySpec(it, isRound = true) }

    fun getRows(mode: KeyboardMode, shifted: Boolean): List<List<KeySpec>> {
        return when (mode) {
            KeyboardMode.ENGLISH -> englishRows(shifted)
            KeyboardMode.AVRO -> avroRows(shifted)
            KeyboardMode.PROBHAT -> probhatRows(shifted)
            KeyboardMode.SYMBOLS -> symbolRows(shifted)
            KeyboardMode.EMOJI -> englishRows(false)
        }
    }

    private fun englishRows(shifted: Boolean): List<List<KeySpec>> {
        val display: (String) -> String = { it.uppercase() }
        val out: (String) -> String = { if (shifted) it.uppercase() else it.lowercase() }
        val r1 = listOf("q","w","e","r","t","y","u","i","o","p").map { KeySpec(display(it), out(it), isRound = true) }
        val r2 = listOf("a","s","d","f","g","h","j","k","l").map { KeySpec(display(it), out(it), isRound = true) }
        val r3 = mutableListOf(
            KeySpec(if (shifted) "⬆" else "⇧", weight = 1.45f, isRound = false, isPill = true, code = "SHIFT")
        )
        r3.addAll(listOf("z","x","c","v","b","n","m").map { KeySpec(display(it), out(it), isRound = true) })
        r3.add(KeySpec("⌫", weight = 1.45f, isRound = false, isRed = true, isPill = true, code = "BACK"))

        val r4 = listOf(
            KeySpec("123", weight = 1.3f, isRound = false, isPill = true, code = "SYM"),
            KeySpec("☺", weight = 1.0f, isRound = true, code = "EMOJI"),
            KeySpec("‹  English  ›", output = " ", weight = 4.1f, isRound = false, isPill = true, code = "SPACE"),
            KeySpec(".", weight = 0.95f, isRound = true),
            KeySpec("↵", weight = 2.0f, isRound = false, isPill = true, code = "ENTER")
        )
        return listOf(r1, r2, r3, r4)
    }

    private fun avroRows(shifted: Boolean): List<List<KeySpec>> {
        val out: (String) -> String = { if (shifted) it.uppercase() else it.lowercase() }
        val r1 = listOf("q","w","e","r","t","y","u","i","o","p").map { KeySpec(it.uppercase(), out(it), isRound = true) }
        val r2 = listOf("a","s","d","f","g","h","j","k","l").map { KeySpec(it.uppercase(), out(it), isRound = true) }
        val r3 = mutableListOf(
            KeySpec(if (shifted) "⬆" else "⇧", weight = 1.45f, isRound = false, isPill = true, code = "SHIFT")
        )
        r3.addAll(listOf("z","x","c","v","b","n","m").map { KeySpec(it.uppercase(), out(it), isRound = true) })
        r3.add(KeySpec("⌫", weight = 1.45f, isRound = false, isRed = true, isPill = true, code = "BACK"))

        val r4 = listOf(
            KeySpec("১২৩", weight = 1.3f, isRound = false, isPill = true, code = "SYM"),
            KeySpec("☺", weight = 1.0f, isRound = true, code = "EMOJI"),
            KeySpec("‹  অভ্র  ›", output = " ", weight = 4.1f, isRound = false, isPill = true, code = "SPACE"),
            KeySpec("।", weight = 0.95f, isRound = true),
            KeySpec("↵", weight = 2.0f, isRound = false, isPill = true, code = "ENTER")
        )
        return listOf(r1, r2, r3, r4)
    }

    private fun probhatRows(shifted: Boolean): List<List<KeySpec>> {
        val r1 = if (!shifted) round("দ","ূ","ী","র","ট","এ","ু","ি","ও","প")
                 else round("ধ","ঊ","ঈ","ড়","ঠ","ঐ","উ","ই","ঔ","ফ")
        val r2 = if (!shifted) round("া","স","ড","ত","গ","হ","জ","ক","ল")
                 else round("অ","ষ","ঢ","থ","ঘ","ঃ","ঝ","খ","ং")
        val r3 = mutableListOf(
            KeySpec(if (shifted) "⬆" else "⇧", weight = 1.45f, isRound = false, isPill = true, code = "SHIFT")
        )
        r3.addAll(if (!shifted) round("য","শ","চ","আ","ব","ন","ম") else round("য়","ৎ","ছ","ঋ","ভ","ণ","ঙ"))
        r3.add(KeySpec("⌫", weight = 1.45f, isRound = false, isRed = true, isPill = true, code = "BACK"))

        val r4 = listOf(
            KeySpec("১২৩", weight = 1.3f, isRound = false, isPill = true, code = "SYM"),
            KeySpec(if (shifted) "ৃ" else "্", weight = 1.0f, isRound = true),
            KeySpec("‹  প্রভাত  ›", output = " ", weight = 4.1f, isRound = false, isPill = true, code = "SPACE"),
            KeySpec(if (shifted) "ঁ" else "ে", weight = 0.95f, isRound = true),
            KeySpec("↵", weight = 2.0f, isRound = false, isPill = true, code = "ENTER")
        )
        return listOf(r1, r2, r3, r4)
    }

    private fun symbolRows(shifted: Boolean): List<List<KeySpec>> {
        val r1 = if (!shifted) round("1","2","3","4","5","6","7","8","9","0")
                 else round("১","২","৩","৪","৫","৬","৭","৮","৯","০")
        val r2 = if (!shifted) round("-","/",":",";","(",")","$","@",34.toChar().toString())
                 else round("৳","%","#","^","*","+","=","{","}")
        val r3 = mutableListOf(
            KeySpec(if (shifted) "123" else "#+=", weight = 1.35f, isRound = false, isPill = true, code = "SHIFT")
        )
        r3.addAll(if (!shifted) round(".",",","&","?","!","'","") else round("[","]","।","ঁ","ঃ","ৎ","্"))
        r3.add(KeySpec("⌫", weight = 1.45f, isRound = false, isRed = true, isPill = true, code = "BACK"))

        val r4 = listOf(
            KeySpec("ABC", weight = 1.3f, isRound = false, isPill = true, code = "BACK_MODE"),
            KeySpec("☺", weight = 1.0f, isRound = true, code = "EMOJI"),
            KeySpec("‹  English  ›", output = " ", weight = 4.1f, isRound = false, isPill = true, code = "SPACE"),
            KeySpec("।", weight = 0.95f, isRound = true),
            KeySpec("↵", weight = 2.0f, isRound = false, isPill = true, code = "ENTER")
        )
        return listOf(r1, r2, r3, r4)
    }

    val emojis = listOf(
        "😘","😀","😄","😆","🤣","🙂","🫠","🥰","🤩",
        "😂","😅","😁","😓","😂","🙃","😉","😇","😍",
        "❤️","💔","🔥","🎉","✨","💯","👍","🙏","🤝",
        "🇧🇩","🌸","⭐","☕","💪","🤔","😭","😡","😎"
    )
}
