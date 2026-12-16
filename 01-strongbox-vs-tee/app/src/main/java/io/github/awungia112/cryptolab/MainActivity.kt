package io.github.awungia112.cryptolab

import android.app.Activity
import android.graphics.Typeface
import android.os.Bundle
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import io.github.awungia112.cryptolab.experiments.Lab
import java.util.concurrent.Executors

/** One screen: a button per experiment, and the results underneath. */
class MainActivity : Activity() {
    // Keystore calls can take seconds (StrongBox, RSA), so they run off the UI thread.
    private val worker = Executors.newSingleThreadExecutor()
    private lateinit var output: TextView
    private lateinit var lab: Lab

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        output = TextView(this).apply {
            typeface = Typeface.MONOSPACE
            textSize = 12f
            setTextIsSelectable(true)
        }
        lab = Lab(this) { line -> runOnUiThread { output.append(line + "\n") } }

        val experiments = listOf(
            "1. About this phone" to lab::device,
            "2. Make a key (StrongBox, else TEE)" to lab::makeKey,
            "3. Sign and verify" to lab::signOnce,
            "4. Benchmark: StrongBox vs TEE" to { lab.benchmark() },
            "5. What each level accepts" to lab::support,
            "Delete the lab's keys" to lab::clear,
        )
        val column = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(32, 32, 32, 32)
        }
        for ((label, action) in experiments) {
            column.addView(Button(this).apply {
                text = label
                isAllCaps = false
                setOnClickListener { start(label, action) }
            })
        }
        column.addView(Button(this).apply {
            text = "Clear the screen"
            isAllCaps = false
            setOnClickListener { output.text = "" }
        })
        column.addView(output)
        setContentView(ScrollView(this).apply {
            fitsSystemWindows = true
            addView(column)
        })
    }

    private fun start(label: String, action: () -> Unit) {
        output.append("\n▶ $label\n")
        worker.execute {
            try {
                action()
            } catch (e: Exception) {
                lab.fail(label, e)
            }
        }
    }

    override fun onDestroy() {
        worker.shutdown()
        super.onDestroy()
    }
}
