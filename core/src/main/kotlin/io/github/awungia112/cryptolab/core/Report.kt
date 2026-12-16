package io.github.awungia112.cryptolab.core

import java.io.File
import java.util.Locale

const val LOG_TAG = "CryptoLab"

/**
 * Turns a phone's log into a Markdown report: the phone, the timings per step and
 * security level, and which key types each level accepted.
 *
 * Collect the log with:  adb logcat -d -s CryptoLab > lab.log
 */
fun report(lines: List<String>): String {
    val events = lines.filter { LOG_TAG in it || " test=" in " $it" }.mapNotNull(LogLine::parse)
    val out = StringBuilder()

    events.lastOrNull { it["test"] == "device" }?.let { d ->
        out.appendLine("## Phone").appendLine()
        out.appendLine("| Maker | Model | Android API | StrongBox | TEE KeyMint version | StrongBox KeyMint version |")
        out.appendLine("| --- | --- | --- | --- | --- | --- |")
        out.appendLine("| ${d["maker"]} | ${d["model"]} | ${d["sdk"]} | ${d["strongbox"]} | ${d["teeVersion"]} | ${d["strongboxVersion"]} |")
        out.appendLine()
    }

    val timed = events.filter { it["test"] in TIMED_STEPS && it["ok"] == "true" && it["ms"] != null }
    if (timed.isNotEmpty()) {
        out.appendLine("## Timings").appendLine()
        out.appendLine("| Step | Level | Runs | Min (ms) | Median (ms) | Max (ms) |")
        out.appendLine("| --- | --- | --- | --- | --- | --- |")
        timed.groupBy { it["test"]!! to (it["level"] ?: "?") }
            .toSortedMap(compareBy<Pair<String, String>> { TIMED_STEPS.indexOf(it.first) }.thenBy { it.second })
            .forEach { (key, rows) ->
                val s = Stats.of(rows.map { it["ms"]!!.toDouble() })
                out.appendLine("| ${STEP_NAMES[key.first]} | ${key.second} | ${s.count} | ${ms(s.min)} | ${ms(s.median)} | ${ms(s.max)} |")
            }
        out.appendLine()
    }

    val support = events.filter { it["test"] == "support" }
    if (support.isNotEmpty()) {
        val asked = support.map { it["asked"] ?: "?" }.distinct()
        out.appendLine("## What each level accepts").appendLine()
        out.appendLine("| Key type | " + asked.joinToString(" | ") { "Asked for $it" } + " |")
        out.appendLine("| --- | " + asked.joinToString(" | ") { "---" } + " |")
        support.map { it["key"]!! }.distinct().forEach { key ->
            val cells = asked.map { a ->
                val e = support.lastOrNull { it["key"] == key && it["asked"] == a } ?: return@map ""
                when (e["ok"]) {
                    "true" -> if (e["level"] == a) "yes" else "yes, but landed in ${e["level"]}"
                    "skipped" -> "not on this phone"
                    else -> "no (${e["error"]})"
                }
            }
            out.appendLine("| ${key.replace('_', ' ')} | " + cells.joinToString(" | ") + " |")
        }
        out.appendLine()
    }

    val failures = events.filter { it["ok"] == "false" && it["test"] != "support" }
    if (failures.isNotEmpty()) {
        out.appendLine("## Failures").appendLine()
        failures.forEach { out.appendLine("- ${it["test"]}: ${it["error"]}") }
        out.appendLine()
    }
    return out.toString().ifEmpty { "No $LOG_TAG results in this log.\n" }
}

private val TIMED_STEPS = listOf("keygen", "sign-first", "sign")
private val STEP_NAMES = mapOf(
    "keygen" to "Make a P-256 key",
    "sign-first" to "First signature with a new key",
    "sign" to "Sign (initSign + sign)",
)

private fun ms(v: Double) = String.format(Locale.ROOT, "%.1f", v)

fun main(args: Array<String>) {
    val path = args.firstOrNull() ?: error("usage: ./gradlew :core:run --args=\"/full/path/to/lab.log\"")
    print(report(File(path).readLines()))
}
