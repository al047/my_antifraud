package com.example.my_antifraud

import android.content.res.AssetManager
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.nio.charset.StandardCharsets
import java.util.Locale

/**
 * Approximates scikit-learn CountVectorizer with fixed vocabulary:
 * stop word filtering, word n-grams in [ngramMin, ngramMax], fixed feature size.
 *
 * Uses Android's org.json instead of Gson to avoid R8 reflection issues.
 * All regex patterns are kept simple to stay compatible with Android's java.util.regex.
 */
class SklearnStyleVectorizer private constructor(
    private val maxFeatures: Int,
    private val ngramMin: Int,
    private val ngramMax: Int,
    private val vocabulary: Map<String, Int>,
    stopWords: Collection<String>
) {
    private val stopSet: Set<String> = stopWords.map { it.lowercase(Locale.ROOT) }.toHashSet()

    fun transform(text: String): FloatArray {
        val normalized = normalizeText(text)
        val tokens = tokenize(normalized)
            .mapNotNull { mapTokenForLookup(it) }
            .filter { it.isNotEmpty() && it.lowercase(Locale.ROOT) !in stopSet }
        val counts = FloatArray(maxFeatures)
        if (ngramMin <= 1) {
            for (t in tokens) addFeature(counts, t)
        }
        if (ngramMax >= 2 && tokens.size >= 2) {
            for (i in 0 until tokens.size - 1) {
                addFeature(counts, tokens[i] + " " + tokens[i + 1])
            }
        }
        return counts
    }

    private fun addFeature(counts: FloatArray, ngram: String) {
        val idx = vocabulary[ngram] ?: vocabulary[ngram.lowercase(Locale.ROOT)] ?: return
        if (idx in counts.indices) counts[idx] += 1f
    }

    private fun mapTokenForLookup(raw: String): String? {
        if (raw.isEmpty()) return null
        if (raw == "URL" || raw == "NUM" || raw == "PHONE") return raw
        return raw.lowercase(Locale.ROOT)
    }

    private fun normalizeText(text: String): String {
        var t = text
        // Replace URLs
        t = URL_REGEX.replace(t, " URL ")
        // Replace phone-like numbers: starts with +7/7/8 followed by 10 digits (spaces/dashes allowed)
        t = PHONE_REGEX.replace(t, " PHONE ")
        // Replace remaining standalone digit sequences (not part of a word like "5000р")
        // We replace only pure digit tokens: surrounded by spaces or at string boundaries
        t = DIGIT_BOUNDARY_REGEX.replace(t, " NUM ")
        // Collapse multiple spaces
        t = WHITESPACE_REGEX.replace(t, " ").trim()
        return t
    }

    private fun tokenize(text: String): List<String> {
        return TOKEN_REGEX.findAll(text).map { it.value }.toList()
    }

    companion object {
        // Simple patterns — no variable-length lookbehind/lookahead
        private val URL_REGEX = Regex("""https?://\S+|www\.\S+""", RegexOption.IGNORE_CASE)

        // Russian mobile: optional +7/8 then 10 digits, loose separators
        private val PHONE_REGEX = Regex("""[+]?[78][\s\-]?\(?\d{3}\)?[\s\-]?\d{3}[\s\-]?\d{2}[\s\-]?\d{2}""")

        // Digit-only token surrounded by non-digit word chars or space/boundary
        // Matches sequences of digits that are not directly attached to Cyrillic/Latin letters
        private val DIGIT_BOUNDARY_REGEX = Regex("""(?<=\s|^)\d+(?=\s|$)""")

        private val WHITESPACE_REGEX = Regex("""\s+""")

        // Token: 2+ letters/digits/underscore (Unicode letters included via \p{L})
        private val TOKEN_REGEX = Regex("""[\p{L}\p{N}_]{2,}""")

        fun fromAssets(assets: AssetManager): SklearnStyleVectorizer {
            val json = assets.open("vectorizer_params.json").use { stream ->
                BufferedReader(InputStreamReader(stream, StandardCharsets.UTF_8)).readText()
            }
            val root = JSONObject(json)

            val maxFeatures = root.getInt("max_features")

            val ngramArr = root.getJSONArray("ngram_range")
            val ngramMin = ngramArr.getInt(0)
            val ngramMax = ngramArr.getInt(1)

            val vocabObj = root.getJSONObject("vocabulary")
            val vocabulary = HashMap<String, Int>(vocabObj.length() * 2)
            val vocabKeys = vocabObj.keys()
            while (vocabKeys.hasNext()) {
                val key = vocabKeys.next()
                vocabulary[key] = vocabObj.getInt(key)
            }

            val stopWordsArr = root.getJSONArray("stop_words")
            val stopWords = ArrayList<String>(stopWordsArr.length())
            for (i in 0 until stopWordsArr.length()) {
                stopWords.add(stopWordsArr.getString(i))
            }

            return SklearnStyleVectorizer(
                maxFeatures = maxFeatures,
                ngramMin = ngramMin,
                ngramMax = ngramMax,
                vocabulary = vocabulary,
                stopWords = stopWords
            )
        }
    }
}
