package com.nejma.sudoku.ui.components

import java.util.Locale
import java.util.concurrent.ConcurrentHashMap

/**
 * Translates English text built in the code at the moment it is shown, so the engine and
 * saved data stay in English and follow a language change immediately.
 */
object Translator {
    private val columns = mapOf("fr" to 1, "es" to 2, "ar" to 3)
    private val cache = ConcurrentHashMap<String, String>()
    private val exact by lazy { TRANSLATIONS.associateBy { it[0] } }
    private val placeholder = Regex("\\{(\\d)\\}")

    private class Template(val pattern: Regex, val order: List<Int>, val row: Array<String>)

    // Most specific first, so "Row {0} complete" wins over "Row {0}"
    private val templates by lazy {
        TRANSLATIONS.filter { placeholder.containsMatchIn(it[0]) }
            .sortedByDescending { it[0].replace(placeholder, "").length }
            .map { row ->
                val literals = row[0].split(placeholder)
                val order = placeholder.findAll(row[0]).map { it.groupValues[1].toInt() }.toList()
                Template(Regex(literals.joinToString("(.+?)") { Regex.escape(it) }), order, row)
            }
    }

    fun translate(text: String, language: String = Locale.getDefault().language): String {
        val column = columns[language] ?: return text
        if (text.none { it in 'a'..'z' || it in 'A'..'Z' }) return text
        return cache.getOrPut("$language|$text") { resolve(text, column, language) }
    }

    private fun resolve(text: String, column: Int, language: String): String {
        exact[text]?.let { return it[column] }
        for (template in templates) {
            val match = template.pattern.matchEntire(text) ?: continue
            var result = template.row[column]
            template.order.forEachIndexed { group, index ->
                result = result.replace("{$index}", translate(match.groupValues[group + 1], language))
            }
            return result
        }
        for (separator in listOf(" · ", " • ", ", ")) {
            if (separator in text) {
                return text.split(separator).joinToString(separator) { translate(it, language) }
            }
        }
        // Level, mode, technique and date names inside an already translated sentence
        var result = text
        for (name in FRAGMENTS) {
            if (name in result) {
                val translated = exact[name]?.get(column) ?: continue
                result = result.replace(Regex("(?<![A-Za-z])" + Regex.escape(name) + "(?![A-Za-z])")) { translated }
            }
        }
        return result
    }
}
