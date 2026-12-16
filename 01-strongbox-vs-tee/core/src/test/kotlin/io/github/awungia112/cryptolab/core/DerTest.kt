package io.github.awungia112.cryptolab.core

import java.security.KeyPairGenerator
import java.security.Signature
import java.security.spec.ECGenParameterSpec
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class DerTest {
    private val keys = KeyPairGenerator.getInstance("EC")
        .apply { initialize(ECGenParameterSpec("secp256r1")) }
        .generateKeyPair()

    private fun derSign(data: ByteArray): ByteArray =
        Signature.getInstance("SHA256withECDSA").run { initSign(keys.private); update(data); sign() }

    @Test
    fun rawSignaturesVerifyAndConvertBack() {
        val lengths = mutableSetOf<Int>()
        repeat(200) { n ->
            val data = "message $n".toByteArray()
            val der = derSign(data)
            lengths += der.size
            val raw = derToRaw(der)
            assertEquals(64, raw.size)
            // Java checks the raw form itself under this algorithm name.
            val ok = Signature.getInstance("SHA256withECDSAinP1363Format")
                .run { initVerify(keys.public); update(data); verify(raw) }
            assertTrue(ok, "raw signature $n did not verify")
            assertContentEquals(der, rawToDer(raw))
        }
        // DER length changes with the numbers; 200 signatures should show more than one length.
        assertTrue(lengths.size > 1, "only saw DER lengths $lengths")
    }

    @Test
    fun rejectsWhatIsNotDer() {
        assertFailsWith<IllegalArgumentException> { derToRaw(ByteArray(8)) }
        val der = derSign("x".toByteArray())
        assertFailsWith<IllegalArgumentException> { derToRaw(der + 0) }
        assertFailsWith<IllegalArgumentException> { derToRaw(der.copyOf(der.size - 1)) }
    }
}
