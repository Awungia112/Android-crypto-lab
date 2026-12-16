package io.github.awungia112.cryptolab.experiments

import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Log
import io.github.awungia112.cryptolab.core.LOG_TAG
import io.github.awungia112.cryptolab.core.LogLine
import io.github.awungia112.cryptolab.core.Stats
import io.github.awungia112.cryptolab.core.derToRaw
import io.github.awungia112.cryptolab.keys.HardwareKeys
import io.github.awungia112.cryptolab.keys.Level
import java.security.Key
import java.security.KeyPairGenerator
import java.security.spec.ECGenParameterSpec
import java.security.spec.RSAKeyGenParameterSpec
import java.util.Locale
import javax.crypto.KeyGenerator

/**
 * The experiments behind the app's buttons. Each one writes:
 *  - a plain sentence to the screen ([say]), and
 *  - key=value lines to the screen and to logcat under the tag "CryptoLab" ([record]),
 *    which the core module's report turns into tables.
 */
class Lab(private val context: Context, private val show: (String) -> Unit) {
    private val run = (System.currentTimeMillis() / 1000 % 1_000_000).toString()
    private val data = "Hello from the crypto lab".toByteArray()

    private fun say(text: String) = show(text)

    private fun record(vararg fields: Pair<String, Any?>) {
        val line = LogLine.format(listOf("run" to run) + fields)
        Log.i(LOG_TAG, line)
        show("  $line")
    }

    private inline fun <T> timed(block: () -> T): Pair<T, Double> {
        val start = System.nanoTime()
        val result = block()
        return result to (System.nanoTime() - start) / 1_000_000.0
    }

    /** 1. What this phone has. */
    fun device() {
        val features = context.packageManager.systemAvailableFeatures
        val tee = features.firstOrNull { it.name == PackageManager.FEATURE_HARDWARE_KEYSTORE }?.version
        val strongBox = features.firstOrNull { it.name == PackageManager.FEATURE_STRONGBOX_KEYSTORE }?.version
        say("${Build.MANUFACTURER} ${Build.MODEL}, Android API ${Build.VERSION.SDK_INT}.")
        say(if (strongBox != null) "This phone has StrongBox." else "This phone has no StrongBox: keys go to the TEE.")
        say("Versions: 100, 200, 300 are KeyMint 1, 2, 3; 41 is the older Keymaster 4.1. '-' means not reported.")
        record(
            "test" to "device", "maker" to Build.MANUFACTURER, "model" to Build.MODEL,
            "sdk" to Build.VERSION.SDK_INT, "strongbox" to (strongBox != null),
            "teeVersion" to tee, "strongboxVersion" to strongBox,
        )
    }

    /** 2. Make the demo key: StrongBox if possible, else the TEE. */
    fun makeKey() {
        HardwareKeys.delete(DEMO_KEY)
        val (result, ms) = timed { HardwareKeys.makeSigningKeyWithFallback(context, DEMO_KEY) }
        val (pair, fellBack) = result
        val level = HardwareKeys.levelOf(pair.private)
        say("Made a P-256 key in ${level.label} in ${fmt(ms)} ms." + if (fellBack) " (No StrongBox, so it fell back.)" else "")
        say("Its private key's encoded form is ${pair.private.encoded}: there are no bytes to give out.")
        record(
            "test" to "keygen", "asked" to if (fellBack) "TEE" else "StrongBox",
            "level" to level.label, "ms" to ms, "fellBack" to fellBack, "ok" to true,
        )
    }

    /** 3. Sign once with the demo key and check the signature. */
    fun signOnce() {
        if (DEMO_KEY !in HardwareKeys.aliases()) return say("Make a key first (button 2).")
        val key = HardwareKeys.privateKey(DEMO_KEY)
        val level = HardwareKeys.levelOf(key)
        val (der, ms) = timed { HardwareKeys.sign(key, data) }
        val ok = HardwareKeys.verify(HardwareKeys.publicKey(DEMO_KEY), data, der)
        say("Signed in ${level.label} in ${fmt(ms)} ms. Verified with the public key: $ok.")
        say("DER, ${der.size} bytes: ${hex(der)}")
        say("Raw r|s, 64 bytes: ${hex(derToRaw(der))}")
        record("test" to "sign", "level" to level.label, "ms" to ms, "derBytes" to der.size, "ok" to ok)
    }

    /** 4. Time making keys and signing, in StrongBox and in the TEE. */
    fun benchmark(keyRuns: Int = 5, signRuns: Int = 20) {
        val levels = buildList {
            if (HardwareKeys.hasStrongBox(context)) add(true)
            add(false)
        }
        for (strongBox in levels) {
            val asked = if (strongBox) "StrongBox" else "TEE"
            say("$asked: making $keyRuns keys, then signing $signRuns times…")
            val aliases = (1..keyRuns).map { "bench-$asked-$it" }
            var level = Level.SOFTWARE
            val keyTimes = aliases.map { alias ->
                HardwareKeys.delete(alias)
                val (pair, ms) = timed { HardwareKeys.makeSigningKey(alias, strongBox) }
                level = HardwareKeys.levelOf(pair.private)
                record("test" to "keygen", "asked" to asked, "level" to level.label, "ms" to ms, "ok" to true)
                ms
            }
            val key = HardwareKeys.privateKey(aliases.last())
            val publicKey = HardwareKeys.publicKey(aliases.last())

            // The first signature with a new key is often slower: time it on its own.
            val (firstSig, firstMs) = timed { HardwareKeys.sign(key, data) }
            record(
                "test" to "sign-first", "level" to level.label, "ms" to firstMs,
                "ok" to HardwareKeys.verify(publicKey, data, firstSig),
            )

            val signTimes = (1..signRuns).map {
                val (sig, ms) = timed { HardwareKeys.sign(key, data) }
                record(
                    "test" to "sign", "level" to level.label, "ms" to ms, "derBytes" to sig.size,
                    "ok" to HardwareKeys.verify(publicKey, data, sig),
                )
                ms
            }
            aliases.forEach(HardwareKeys::delete)

            val k = Stats.of(keyTimes)
            val s = Stats.of(signTimes)
            say("$asked → ${level.label}: make a key ${fmt(k.median)} ms median (${fmt(k.min)}–${fmt(k.max)}), " +
                "first signature ${fmt(firstMs)} ms, sign ${fmt(s.median)} ms median (${fmt(s.min)}–${fmt(s.max)}).")
        }
        say("Done. Collect the log with: adb logcat -d -s $LOG_TAG > lab.log")
    }

    /** 5. Which key types each level accepts. */
    fun support() {
        val hasStrongBox = HardwareKeys.hasStrongBox(context)
        say("Trying ${CASES.size} key types in StrongBox and in the TEE. RSA can take a few seconds…")
        for (case in CASES) {
            for (strongBox in listOf(true, false)) {
                val asked = if (strongBox) "StrongBox" else "TEE"
                if (strongBox && !hasStrongBox) {
                    record("test" to "support", "key" to case.name, "asked" to asked, "ok" to "skipped")
                    continue
                }
                val alias = "support-${case.name}-$asked"
                try {
                    val (key, ms) = timed { case.make(alias, strongBox) }
                    record(
                        "test" to "support", "key" to case.name, "asked" to asked,
                        "level" to HardwareKeys.levelOf(key).label, "ms" to ms, "ok" to true,
                    )
                } catch (e: Exception) {
                    record(
                        "test" to "support", "key" to case.name, "asked" to asked, "ok" to false,
                        "error" to e.javaClass.simpleName, "message" to e.message?.take(80),
                    )
                } finally {
                    runCatching { HardwareKeys.delete(alias) }
                }
            }
        }
        say("Done. Every 'ok=false' line above is a key type that level refused.")
    }

    /** Deletes every key this app made. */
    fun clear() {
        val aliases = HardwareKeys.aliases()
        aliases.forEach(HardwareKeys::delete)
        say("Deleted ${aliases.size} key(s).")
    }

    fun fail(what: String, e: Throwable) {
        say("$what failed: ${e.javaClass.simpleName}: ${e.message}")
        record("test" to "error", "step" to what, "ok" to false, "error" to e.javaClass.simpleName)
    }

    private class Case(val name: String, val make: (alias: String, strongBox: Boolean) -> Key)

    companion object {
        const val DEMO_KEY = "demo-key"

        private fun fmt(ms: Double) = String.format(Locale.ROOT, "%.1f", ms)
        private fun hex(b: ByteArray) = b.joinToString("") { String.format(Locale.ROOT, "%02x", it) }

        private fun ec(curve: String, digest: String) = Case("EC_${curve}_$digest") { alias, sb ->
            val spec = KeyGenParameterSpec.Builder(alias, KeyProperties.PURPOSE_SIGN)
                .setAlgorithmParameterSpec(ECGenParameterSpec(CURVES.getValue(curve)))
                .setDigests(digest)
                .setIsStrongBoxBacked(sb)
                .build()
            KeyPairGenerator.getInstance(KeyProperties.KEY_ALGORITHM_EC, "AndroidKeyStore")
                .run { initialize(spec); generateKeyPair().private }
        }

        private fun rsa(bits: Int) = Case("RSA_$bits") { alias, sb ->
            val spec = KeyGenParameterSpec.Builder(alias, KeyProperties.PURPOSE_SIGN)
                .setAlgorithmParameterSpec(RSAKeyGenParameterSpec(bits, RSAKeyGenParameterSpec.F4))
                .setDigests(KeyProperties.DIGEST_SHA256)
                .setSignaturePaddings(KeyProperties.SIGNATURE_PADDING_RSA_PKCS1)
                .setIsStrongBoxBacked(sb)
                .build()
            KeyPairGenerator.getInstance(KeyProperties.KEY_ALGORITHM_RSA, "AndroidKeyStore")
                .run { initialize(spec); generateKeyPair().private }
        }

        private fun aes(bits: Int) = Case("AES_$bits") { alias, sb ->
            val spec = KeyGenParameterSpec.Builder(alias, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
                .setKeySize(bits)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setIsStrongBoxBacked(sb)
                .build()
            KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore")
                .run { init(spec); generateKey() }
        }

        private fun hmac(algorithm: String, name: String) = Case(name) { alias, sb ->
            val spec = KeyGenParameterSpec.Builder(alias, KeyProperties.PURPOSE_SIGN)
                .setIsStrongBoxBacked(sb)
                .build()
            KeyGenerator.getInstance(algorithm, "AndroidKeyStore").run { init(spec); generateKey() }
        }

        private val CURVES = mapOf("P-256" to "secp256r1", "P-384" to "secp384r1", "P-521" to "secp521r1")

        private val CASES = listOf(
            ec("P-256", KeyProperties.DIGEST_SHA256),
            ec("P-256", KeyProperties.DIGEST_SHA512),
            ec("P-384", KeyProperties.DIGEST_SHA384),
            ec("P-521", KeyProperties.DIGEST_SHA512),
            rsa(2048),
            rsa(4096),
            aes(128),
            aes(256),
            hmac(KeyProperties.KEY_ALGORITHM_HMAC_SHA256, "HMAC_SHA-256"),
            hmac(KeyProperties.KEY_ALGORITHM_HMAC_SHA512, "HMAC_SHA-512"),
        )
    }
}
