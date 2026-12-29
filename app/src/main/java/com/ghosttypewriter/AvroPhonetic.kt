package com.ghosttypewriter

object AvroPhonetic {

    private data class Rule(
        val find: String,
        val replace: String,
        val kar: String? = null,
        val isVowel: Boolean = false,
        val isConsonant: Boolean = false
    )

    private val rules = listOf(
        Rule("...", "..."),
        Rule("..", "।"),
        Rule(",,", "্"),
        Rule("rri", "ঋ", "ৃ", isVowel = true),
        Rule("chh", "ছ", isConsonant = true),
        Rule("kSh", "ক্ষ", isConsonant = true),
        Rule("ksh", "ক্ষ", isConsonant = true),
        Rule("OI", "ঐ", "ৈ", isVowel = true),
        Rule("OU", "ঔ", "ৌ", isVowel = true),
        Rule("ee", "ঈ", "ী", isVowel = true),
        Rule("oo", "ঊ", "ূ", isVowel = true),
        Rule("ri", "ঋ", "ৃ", isVowel = true),
        Rule("oi", "ঐ", "ৈ", isVowel = true),
        Rule("ou", "ঔ", "ৌ", isVowel = true),
        Rule("au", "ঔ", "ৌ", isVowel = true),
        Rule("kh", "খ", isConsonant = true),
        Rule("gh", "ঘ", isConsonant = true),
        Rule("Ng", "ঙ", isConsonant = true),
        Rule("NG", "ঞ", isConsonant = true),
        Rule("ch", "চ", isConsonant = true),
        Rule("jh", "ঝ", isConsonant = true),
        Rule("Th", "ঠ", isConsonant = true),
        Rule("Dh", "ঢ", isConsonant = true),
        Rule("th", "থ", isConsonant = true),
        Rule("dh", "ধ", isConsonant = true),
        Rule("ph", "ফ", isConsonant = true),
        Rule("bh", "ভ", isConsonant = true),
        Rule("sh", "শ", isConsonant = true),
        Rule("Sh", "ষ", isConsonant = true),
        Rule("Rh", "ঢ়", isConsonant = true),
        Rule("ng", "ং"),
        Rule("t`", "ৎ"),
        Rule("kk", "ক্ক", isConsonant = true),
        Rule("tt", "ত্ত", isConsonant = true),
        Rule("nn", "ন্ন", isConsonant = true),
        Rule("mm", "ম্ম", isConsonant = true),
        Rule("ll", "ল্ল", isConsonant = true),
        Rule("nd", "ন্দ", isConsonant = true),
        Rule("nt", "ন্ত", isConsonant = true),
        Rule("st", "স্ত", isConsonant = true),
        Rule("tr", "ত্র", isConsonant = true),
        Rule("pr", "প্র", isConsonant = true),
        Rule("kr", "ক্র", isConsonant = true),
        Rule("gr", "গ্র", isConsonant = true),
        Rule("dr", "দ্র", isConsonant = true),
        Rule("br", "ব্র", isConsonant = true),
        Rule("sr", "স্র", isConsonant = true),
        Rule("hr", "হ্র", isConsonant = true),
        Rule("a", "আ", "া", isVowel = true),
        Rule("A", "আ", "া", isVowel = true),
        Rule("i", "ই", "ি", isVowel = true),
        Rule("I", "ঈ", "ী", isVowel = true),
        Rule("u", "উ", "ু", isVowel = true),
        Rule("U", "ঊ", "ূ", isVowel = true),
        Rule("e", "এ", "ে", isVowel = true),
        Rule("E", "এ", "ে", isVowel = true),
        Rule("O", "ও", "ো", isVowel = true),
        Rule("o", "অ", "", isVowel = true),
        Rule("k", "ক", isConsonant = true),
        Rule("K", "ক", isConsonant = true),
        Rule("q", "ক", isConsonant = true),
        Rule("Q", "ক", isConsonant = true),
        Rule("g", "গ", isConsonant = true),
        Rule("G", "গ", isConsonant = true),
        Rule("c", "চ", isConsonant = true),
        Rule("C", "চ", isConsonant = true),
        Rule("j", "জ", isConsonant = true),
        Rule("J", "জ", isConsonant = true),
        Rule("T", "ট", isConsonant = true),
        Rule("D", "ড", isConsonant = true),
        Rule("N", "ণ", isConsonant = true),
        Rule("t", "ত", isConsonant = true),
        Rule("d", "দ", isConsonant = true),
        Rule("n", "ন", isConsonant = true),
        Rule("p", "প", isConsonant = true),
        Rule("P", "প", isConsonant = true),
        Rule("f", "ফ", isConsonant = true),
        Rule("F", "ফ", isConsonant = true),
        Rule("b", "ব", isConsonant = true),
        Rule("B", "ব", isConsonant = true),
        Rule("v", "ভ", isConsonant = true),
        Rule("V", "ভ", isConsonant = true),
        Rule("m", "ম", isConsonant = true),
        Rule("M", "ম", isConsonant = true),
        Rule("z", "য", isConsonant = true),
        Rule("Z", "য", isConsonant = true),
        Rule("r", "র", isConsonant = true),
        Rule("R", "ড়", isConsonant = true),
        Rule("l", "ল", isConsonant = true),
        Rule("L", "ল", isConsonant = true),
        Rule("S", "শ", isConsonant = true),
        Rule("s", "স", isConsonant = true),
        Rule("h", "হ", isConsonant = true),
        Rule("H", "হ", isConsonant = true),
        Rule("y", "য়", isConsonant = true),
        Rule("Y", "য়", isConsonant = true),
        Rule("w", "ও", "্ব", isConsonant = true),
        Rule("W", "ও", "্ব", isConsonant = true),
        Rule("x", "ক্স", isConsonant = true),
        Rule("X", "ক্স", isConsonant = true),
        Rule(":", "ঃ"),
        Rule("^", "ঁ"),
        Rule("`", "্"),
        Rule("0", "০"), Rule("1", "১"), Rule("2", "২"), Rule("3", "৩"), Rule("4", "৪"),
        Rule("5", "৫"), Rule("6", "৬"), Rule("7", "৭"), Rule("8", "৮"), Rule("9", "৯")
    )

    private val quickWords = mapOf(
        "ami" to "আমি", "amar" to "আমার", "tumi" to "তুমি", "tomar" to "তোমার",
        "apni" to "আপনি", "apnar" to "আপনার", "amra" to "আমরা", "tara" to "তারা",
        "bangla" to "বাংলা", "bangladesh" to "বাংলাদেশ", "bhalo" to "ভালো", "valo" to "ভালো",
        "kemon" to "কেমন", "acho" to "আছো", "achen" to "আছেন", "achi" to "আছি",
        "ki" to "কি", "kothay" to "কোথায়", "kobe" to "কবে", "keno" to "কেন",
        "dhonnobad" to "ধন্যবাদ", "assalamu" to "আসসালামু", "alaikum" to "আলাইকুম",
        "allah" to "আল্লাহ", "bhai" to "ভাই", "vai" to "ভাই", "bon" to "বোন",
        "bondhu" to "বন্ধু", "na" to "না", "haa" to "হ্যাঁ", "hyan" to "হ্যাঁ",
        "ekhon" to "এখন", "pore" to "পরে", "ajke" to "আজকে", "kalke" to "কালকে",
        "shundor" to "সুন্দর", "sundor" to "সুন্দর", "shobai" to "সবাই", "sobai" to "সবাই",
        "taka" to "টাকা", "khabar" to "খাবার", "pani" to "পানি", "bari" to "বাড়ি",
        "korte" to "করতে", "korbo" to "করবো", "hobe" to "হবে", "hocche" to "হচ্ছে",
        "dekho" to "দেখো", "jabo" to "যাবো", "ashe" to "আসে", "ashbo" to "আসবো"
    )

    fun transliterate(input: String): String {
        if (input.isEmpty()) return ""
        quickWords[input.lowercase()]?.let { return it }
        val sb = StringBuilder()
        var i = 0
        var prevWasConsonant = false
        while (i < input.length) {
            var matched = false
            for (rule in rules) {
                if (input.startsWith(rule.find, i)) {
                    when {
                        rule.isVowel -> {
                            if (prevWasConsonant) sb.append(rule.kar ?: rule.replace)
                            else sb.append(rule.replace)
                            prevWasConsonant = false
                        }
                        rule.find == "w" || rule.find == "W" -> {
                            sb.append(if (prevWasConsonant) "্ব" else "ও")
                            prevWasConsonant = false
                        }
                        rule.isConsonant -> {
                            sb.append(rule.replace)
                            prevWasConsonant = true
                        }
                        else -> {
                            sb.append(rule.replace)
                            prevWasConsonant = false
                        }
                    }
                    i += rule.find.length
                    matched = true
                    break
                }
            }
            if (!matched) {
                sb.append(input[i])
                prevWasConsonant = false
                i++
            }
        }
        return sb.toString()
    }

    fun suggestions(input: String): List<String> {
        if (input.isEmpty()) return emptyList()
        val primary = transliterate(input)
        val alt = quickWords[input.lowercase()]
        return if (alt != null && alt != primary) listOf(primary, alt) else listOf(primary)
    }
}
