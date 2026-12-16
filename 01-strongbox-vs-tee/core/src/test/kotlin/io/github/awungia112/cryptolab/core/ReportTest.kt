package io.github.awungia112.cryptolab.core

import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertNull

class ReportTest {
    private val log = """
        12-16 13:15:02.100  4321  4400 I CryptoLab: run=1 test=device maker=Google model=Pixel_8 sdk=36 strongbox=true teeVersion=300 strongboxVersion=300
        12-16 13:15:03.000  4321  4400 I CryptoLab: run=1 test=keygen asked=StrongBox level=StrongBox ms=90.000 ok=true
        12-16 13:15:03.100  4321  4400 I CryptoLab: run=1 test=sign level=StrongBox ms=30.000 ok=true
        12-16 13:15:03.200  4321  4400 I CryptoLab: run=1 test=sign level=StrongBox ms=40.000 ok=true
        12-16 13:15:03.300  4321  4400 I CryptoLab: run=1 test=sign level=TEE ms=5.000 ok=true
        12-16 13:15:04.000  4321  4400 I CryptoLab: run=1 test=support key=EC_P-384 asked=StrongBox ok=false error=StrongBoxUnavailableException
        12-16 13:15:04.100  4321  4400 I CryptoLab: run=1 test=support key=EC_P-384 asked=TEE level=TEE ms=20.000 ok=true
        12-16 13:15:04.200  4321  4400 I SomethingElse: test=not-ours
    """.trimIndent().lines()

    @Test
    fun parsesFieldsAfterTheLogcatPrefix() {
        val f = LogLine.parse(log[1])!!
        assertEquals("keygen", f["test"])
        assertEquals("90.000", f["ms"])
        assertNull(LogLine.parse("no fields here"))
    }

    @Test
    fun formatsAndReadsBack() {
        val line = LogLine.format(listOf("test" to "sign", "ms" to 1.23456, "error" to "two words", "x" to null))
        assertEquals("test=sign ms=1.235 error=two_words x=-", line)
        assertEquals("1.235", LogLine.parse(line)!!["ms"])
    }

    @Test
    fun reportHasEachSection() {
        val md = report(log)
        assertContains(md, "| Google | Pixel_8 | 36 | true | 300 | 300 |")
        assertContains(md, "| Sign (initSign + sign) | StrongBox | 2 | 30.0 | 35.0 | 40.0 |")
        assertContains(md, "| Sign (initSign + sign) | TEE | 1 | 5.0 | 5.0 | 5.0 |")
        assertContains(md, "| EC P-384 | no (StrongBoxUnavailableException) | yes |")
    }
}
