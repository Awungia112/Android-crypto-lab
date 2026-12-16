package io.github.awungia112.cryptolab.core

import java.util.Locale

/**
 * Every result the app logs is one line of key=value pairs, for example:
 *
 *   run=131502 test=sign level=StrongBox ms=31.204 ok=true
 *
 * A fixed format like this can be read back by a program (see Report.kt),
 * so a phone's log turns into tables instead of being read by eye.
 */
object LogLine {
    fun format(fields: List<Pair<String, Any?>>): String =
        fields.joinToString(" ") { (key, value) -> "$key=${text(value)}" }

    private fun text(value: Any?): String = when (value) {
        null -> "-"
        is Double -> String.format(Locale.ROOT, "%.3f", value)
        else -> value.toString().replace(Regex("\\s+"), "_") // spaces would split the field
    }

    /** Reads the key=value fields from a line (a logcat prefix is ignored). Null without test=. */
    fun parse(line: String): Map<String, String>? {
        val fields = line.trim().split(Regex("\\s+")).mapNotNull { token ->
            val eq = token.indexOf('=')
            if (eq <= 0) return@mapNotNull null
            val key = token.substring(0, eq)
            if (!key.all { it.isLetterOrDigit() }) return@mapNotNull null
            key to token.substring(eq + 1)
        }.toMap()
        return fields.takeIf { "test" in it }
    }
}
