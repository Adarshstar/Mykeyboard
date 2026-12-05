package com.tasp.keyboard.ai

/**
 * Ultra-fast on-device “AI” — pure local rules + pattern tables.
 * No network, no model weights, safe on the UI / IME thread.
 */
object FastLocalAi {

    private val seeds: Map<String, List<String>> = mapOf(
        "english" to listOf(
            "the", "I", "to", "you", "and", "for", "that", "with",
            "Thanks!", "On my way", "Sounds good", "I'll check", "Got it"
        ),
        "hindi" to listOf("मैं", "आप", "है", "और", "के", "धन्यवाद", "ठीक है", "अभी आ रहा हूँ"),
        "spanish" to listOf("el", "la", "de", "que", "y", "Gracias", "De acuerdo", "En camino"),
        "french" to listOf("je", "de", "le", "la", "et", "Merci", "D'accord", "À tout à l'heure"),
        "german" to listOf("ich", "und", "die", "der", "das", "Danke", "Alles klar", "Bin unterwegs"),
        "portuguese" to listOf("o", "a", "de", "que", "e", "Obrigado", "Combinado", "A caminho"),
        "arabic" to listOf("من", "في", "على", "إلى", "شكرا", "حسنا", "في الطريق"),
        "indonesian" to listOf("yang", "dan", "di", "ke", "Terima kasih", "Siap", "Dalam perjalanan"),
        "japanese" to listOf("の", "に", "は", "を", "ありがとう", "了解です", "向かっています"),
        "korean" to listOf("이", "가", "을", "를", "감사합니다", "알겠습니다", "가는 중"),
        "chinese_pinyin" to listOf("de", "shi", "wo", "ni", "xie xie", "hao de", "zai lu shang"),
        "turkish" to listOf("ve", "bir", "bu", "için", "Teşekkürler", "Tamam", "Yoldayım"),
        "vietnamese" to listOf("của", "và", "các", "là", "Cảm ơn", "Được rồi", "Đang tới"),
        "bengali" to listOf("আমি", "আপনি", "এবং", "ধন্যবাদ", "ঠিক আছে"),
        "tamil" to listOf("நான்", "நீங்கள்", "மற்றும்", "நன்றி", "சரி"),
        "telugu" to listOf("నేను", "మీరు", "మరియు", "ధన్యవాదాలు", "సరే"),
        "marathi" to listOf("मी", "तुम्ही", "आणि", "धन्यवाद", "ठीक आहे"),
        "gujarati" to listOf("હું", "તમે", "અને", "આભાર", "બરાબર"),
        "punjabi" to listOf("ਮੈਂ", "ਤੁਸੀਂ", "ਅਤੇ", "ਧੰਨਵਾਦ", "ਠੀਕ ਹੈ"),
        "ukrainian" to listOf("я", "і", "в", "не", "Дякую", "Гаразд", "Вже їду"),
        "italian" to listOf("di", "che", "la", "il", "Grazie", "Va bene", "Sto arrivando"),
        "dutch" to listOf("de", "het", "een", "van", "Dank je", "Oké", "Onderweg"),
        "polish" to listOf("i", "w", "nie", "na", "Dzięki", "OK", "W drodze"),
        "swedish" to listOf("och", "att", "det", "som", "Tack", "Okej", "På väg"),
        "norwegian" to listOf("og", "i", "det", "er", "Takk", "OK", "På vei"),
        "danish" to listOf("og", "i", "det", "er", "Tak", "OK", "På vej"),
        "finnish" to listOf("ja", "on", "ei", "se", "Kiitos", "Selvä", "Olen matkalla"),
        "greek" to listOf("και", "το", "να", "Ευχαριστώ", "Εντάξει", "Έρχομαι"),
        "hebrew" to listOf("של", "את", "על", "תודה", "בסדר", "בדרך"),
        "czech" to listOf("a", "se", "na", "Díky", "OK", "Jsem na cestě"),
        "romanian" to listOf("și", "de", "la", "Mulțumesc", "OK", "Sunt pe drum"),
        "hungarian" to listOf("a", "az", "és", "Köszönöm", "Rendben", "Úton vagyok"),
        "malay" to listOf("yang", "dan", "di", "Terima kasih", "Baik", "Dalam perjalanan"),
        "filipino" to listOf("ang", "ng", "sa", "Salamat", "Sige", "Papunta na"),
        "swahili" to listOf("na", "ya", "kwa", "Asante", "Sawa", "Niko njiani"),
        "bulgarian" to listOf("и", "на", "да", "Благодаря", "Добре", "Тръгвам"),
        "croatian" to listOf("i", "u", "na", "Hvala", "U redu", "Na putu sam"),
        "serbian" to listOf("и", "у", "на", "Хвала", "У реду", "На путу сам"),
        "slovak" to listOf("a", "sa", "na", "Ďakujem", "OK", "Som na ceste"),
        "slovenian" to listOf("in", "na", "je", "Hvala", "V redu", "Sem na poti"),
        "catalan" to listOf("de", "la", "i", "Gràcies", "D'acord", "Soc en camí")
    )

    private val replyRules: List<Pair<Regex, List<String>>> = listOf(
        Regex("(?i)\\b(hi|hello|hey|namaste|hola|bonjour|hallo|ciao)\\b") to
            listOf("Hi!", "Hello!", "Hey — how are you?"),
        Regex("(?i)\\b(thanks|thank you|thx|ty|merci|gracias|danke|شكرا|धन्यवाद|obrigad)\\b") to
            listOf("You're welcome!", "Anytime!", "Glad to help."),
        Regex("(?i)\\b(when|what time|schedule|meeting|call)\\b") to
            listOf("Does 3 PM work?", "I'm free after lunch.", "Can we do tomorrow?"),
        Regex("(?i)\\b(where|location|address)\\b") to
            listOf("I'll send the location.", "Meet you there.", "Share your pin?"),
        Regex("(?i)\\b(sorry|apolog|late|delay)\\b") to
            listOf("No worries!", "All good.", "Thanks for understanding."),
        Regex("(?i)\\b(yes|yeah|yep|sure|ok|okay)\\??\\s*$") to
            listOf("Perfect.", "Great!", "See you then."),
        Regex("(?i)\\b(no|nope|can't|cannot)\\b") to
            listOf("Understood.", "Maybe another time.", "Thanks for letting me know."),
        Regex("(?i)\\b(love|miss you)\\b") to
            listOf("Love you too!", "Miss you more.", "❤️"),
        Regex("(?i)\\b(omw|on my way|leaving|headed)\\b") to
            listOf("On my way!", "Be there soon.", "Leaving now."),
        Regex("(?i)\\b(hungry|food|lunch|dinner|eat)\\b") to
            listOf("Want to grab food?", "I'm starving 😅", "What are you craving?"),
        Regex("(?i)\\b(busy|meeting|in a call)\\b") to
            listOf("I'll ping you after.", "In a meeting — back soon.", "Can this wait 20 min?"),
        Regex("(?i)\\b(congrats|congratulations|well done)\\b") to
            listOf("Thank you!", "Means a lot!", "🙏")
    )

    private val continuations: List<Pair<Regex, List<String>>> = listOf(
        Regex("(?i)^i('|\u2019)?ll\\b.*") to listOf(" be there soon.", " check and update you.", " call you back."),
        Regex("(?i)^can we\\b.*") to listOf(" reschedule?", " meet tomorrow?", " talk later?"),
        Regex("(?i)^let me\\b.*") to listOf(" know if you need anything.", " check and get back to you.", " send that over."),
        Regex("(?i)^please\\b.*") to listOf(" let me know.", " confirm when you can.", " find the details below."),
        Regex("(?i)^i('|\u2019)?m\\b.*") to listOf(" on my way.", " a bit busy — can I reply later?", " free after 5."),
        Regex("(?i)^we should\\b.*") to listOf(" catch up soon.", " lock a time.", " keep this moving.")
    )

    /** Keyword → emoji (first match wins up to 2). */
    private val emojiRules: List<Pair<Regex, List<String>>> = listOf(
        Regex("(?i)\\b(love|heart|miss)\\b") to listOf("❤️", "😍"),
        Regex("(?i)\\b(lol|haha|rofl|funny)\\b") to listOf("😂", "🤣"),
        Regex("(?i)\\b(sad|cry|upset)\\b") to listOf("😢", "😔"),
        Regex("(?i)\\b(fire|lit|awesome|amazing)\\b") to listOf("🔥", "✨"),
        Regex("(?i)\\b(thanks|thank)\\b") to listOf("🙏", "😊"),
        Regex("(?i)\\b(ok|okay|done|ship)\\b") to listOf("✅", "👍"),
        Regex("(?i)\\b(party|bday|birthday|celebrate)\\b") to listOf("🎉", "🎂"),
        Regex("(?i)\\b(coffee|tea)\\b") to listOf("☕"),
        Regex("(?i)\\b(food|hungry|lunch|dinner)\\b") to listOf("🍕", "😋"),
        Regex("(?i)\\b(work|meeting|office)\\b") to listOf("💼"),
        Regex("(?i)\\b(travel|flight|trip)\\b") to listOf("✈️"),
        Regex("(?i)\\b(money|pay|paid)\\b") to listOf("💰"),
        Regex("(?i)\\b(think|maybe|hmm)\\b") to listOf("🤔")
    )

    fun suggest(
        languageId: String,
        prefix: String,
        beforeCursor: String,
        limit: Int = 3
    ): List<String> {
        val out = LinkedHashSet<String>()
        val lang = languageId.lowercase()
        val p = prefix.trim()
        val window = beforeCursor.takeLast(160)

        if (p.isEmpty()) {
            for ((re, replies) in replyRules) {
                if (re.containsMatchIn(window)) {
                    out.addAll(replies)
                    if (out.size >= limit) break
                }
            }
            val line = beforeCursor.lineSequence().lastOrNull()?.trim().orEmpty()
            if (line.length in 2..80) {
                for ((re, cont) in continuations) {
                    if (re.containsMatchIn(line)) {
                        cont.forEach { c ->
                            val phrase = (line + c).trim()
                            if (phrase.length <= 52) out.add(phrase)
                        }
                    }
                }
                // Tone rewrites of the current line (full replace chips)
                rewriteLine(line).forEach { out.add(it) }
                suggestPunctuation(line).forEach { out.add(it) }
            }
            // Emoji chips from context
            suggestEmojis(window).forEach { out.add(it) }

            (seeds[lang] ?: seeds["english"]!!).forEach { out.add(it) }
        } else {
            val pool = (seeds[lang] ?: emptyList()) + (seeds["english"] ?: emptyList())
            val pl = p.lowercase()
            pool.filter { it.lowercase().startsWith(pl) && !it.equals(p, true) }
                .forEach { out.add(matchCase(p, it)) }
            // If composing looks emotional, offer emoji
            if (p.length >= 3) {
                suggestEmojis(p).forEach { out.add(it) }
            }
        }

        return out.take(limit)
    }

    fun suggestEmojis(text: String, limit: Int = 2): List<String> {
        if (text.isBlank()) return emptyList()
        val out = LinkedHashSet<String>()
        for ((re, emojis) in emojiRules) {
            if (re.containsMatchIn(text)) {
                out.addAll(emojis)
                if (out.size >= limit) break
            }
        }
        return out.take(limit)
    }

    /**
     * One-tap tone rewrites of the unfinished line (local heuristics only).
     */
    fun rewriteLine(line: String): List<String> {
        val t = line.trim()
        if (t.length < 8 || t.length > 60) return emptyList()
        val out = mutableListOf<String>()
        // Shorter
        val short = t
            .replace(Regex("(?i)\\b(just|really|actually|basically|literally)\\b"), "")
            .replace(Regex("\\s+"), " ")
            .trim()
        if (short.length + 4 < t.length) out.add(short)
        // Politer
        if (!t.lowercase().startsWith("please") && t.endsWith("?")) {
            out.add("Please ${t.replaceFirstChar { it.lowercase() }}")
        } else if (!Regex("(?i)\\b(thanks|thank you)\\b").containsMatchIn(t) && t.length < 40) {
            out.add("$t — thank you!")
        }
        // Casual
        val casual = t
            .replace(Regex("(?i)\\bI am\\b"), "I'm")
            .replace(Regex("(?i)\\bcannot\\b"), "can't")
            .replace(Regex("(?i)\\bdo not\\b"), "don't")
        if (casual != t) out.add(casual)
        return out.distinct().filter { it != t }.take(2)
    }

    /** Suggest trailing punctuation if the line looks like a question/exclaim. */
    fun suggestPunctuation(line: String): List<String> {
        val t = line.trim()
        if (t.length < 4) return emptyList()
        if (t.last() in ".?!") return emptyList()
        val out = mutableListOf<String>()
        if (Regex("(?i)^(why|what|when|where|who|how|can|could|would|is|are|do|does)\\b").containsMatchIn(t)) {
            out.add("$t?")
        }
        if (Regex("(?i)\\b(wow|amazing|great|awesome| Congrats)\\b").containsMatchIn(t)) {
            out.add("$t!")
        }
        return out.take(1)
    }

    private fun matchCase(prefix: String, word: String): String {
        if (prefix.isEmpty()) return word
        if (prefix.all { it.isUpperCase() }) return word.uppercase()
        if (prefix.first().isUpperCase()) return word.replaceFirstChar { it.uppercaseChar() }
        return word
    }
}
