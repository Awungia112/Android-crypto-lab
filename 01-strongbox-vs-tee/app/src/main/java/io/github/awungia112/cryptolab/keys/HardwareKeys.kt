package io.github.awungia112.cryptolab.keys

import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyInfo
import android.security.keystore.KeyProperties
import android.security.keystore.StrongBoxUnavailableException
import java.security.Key
import java.security.KeyFactory
import java.security.KeyPair
import java.security.KeyPairGenerator
import java.security.KeyStore
import java.security.PrivateKey
import java.security.PublicKey
import java.security.Signature
import java.security.spec.ECGenParameterSpec
import javax.crypto.SecretKey
import javax.crypto.SecretKeyFactory

/** Where a key lives. See the README for what each level means. */
enum class Level(val label: String) {
    STRONGBOX("StrongBox"),
    TEE("TEE"),
    SOFTWARE("software"),

    /** Before Android 12 the phone only says "secure hardware", not which kind. */
    SECURE_HARDWARE("secure-hardware"),
}

/**
 * Everything that talks to the Android Keystore.
 *
 * The private keys made here never leave the secure hardware: this code only ever
 * holds a handle to them, and asks the hardware to sign with it.
 */
object HardwareKeys {
    private const val PROVIDER = "AndroidKeyStore"

    private fun keyStore(): KeyStore = KeyStore.getInstance(PROVIDER).apply { load(null) }

    /** True when the phone says it has a StrongBox chip. */
    fun hasStrongBox(context: Context): Boolean =
        context.packageManager.hasSystemFeature(PackageManager.FEATURE_STRONGBOX_KEYSTORE)

    /**
     * Makes an ECDSA P-256 signing key. With [strongBox] true, the key is made in the
     * StrongBox chip, or this throws StrongBoxUnavailableException: Android never falls
     * back by itself.
     */
    fun makeSigningKey(alias: String, strongBox: Boolean): KeyPair {
        val spec = KeyGenParameterSpec.Builder(alias, KeyProperties.PURPOSE_SIGN)
            .setAlgorithmParameterSpec(ECGenParameterSpec("secp256r1")) // P-256
            .setDigests(KeyProperties.DIGEST_SHA256)
            .setIsStrongBoxBacked(strongBox)
            .build()
        return KeyPairGenerator.getInstance(KeyProperties.KEY_ALGORITHM_EC, PROVIDER)
            .run { initialize(spec); generateKeyPair() }
    }

    /** Asks for StrongBox and falls back to the TEE. Returns the key and whether it fell back. */
    fun makeSigningKeyWithFallback(context: Context, alias: String): Pair<KeyPair, Boolean> =
        try {
            makeSigningKey(alias, strongBox = hasStrongBox(context)) to !hasStrongBox(context)
        } catch (e: StrongBoxUnavailableException) {
            makeSigningKey(alias, strongBox = false) to true
        }

    /** Where a key really landed, as the phone reports it. */
    @Suppress("DEPRECATION") // isInsideSecureHardware is the only answer before Android 12
    fun levelOf(key: Key): Level {
        val info: KeyInfo = when (key) {
            is PrivateKey -> KeyFactory.getInstance(key.algorithm, PROVIDER)
                .getKeySpec(key, KeyInfo::class.java)
            is SecretKey -> SecretKeyFactory.getInstance(key.algorithm, PROVIDER)
                .getKeySpec(key, KeyInfo::class.java) as KeyInfo
            else -> error("not a keystore key: ${key.javaClass.name}")
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            return when (info.securityLevel) {
                KeyProperties.SECURITY_LEVEL_STRONGBOX -> Level.STRONGBOX
                KeyProperties.SECURITY_LEVEL_TRUSTED_ENVIRONMENT -> Level.TEE
                KeyProperties.SECURITY_LEVEL_SOFTWARE -> Level.SOFTWARE
                else -> Level.SECURE_HARDWARE
            }
        }
        return if (info.isInsideSecureHardware) Level.SECURE_HARDWARE else Level.SOFTWARE
    }

    fun privateKey(alias: String): PrivateKey = keyStore().getKey(alias, null) as PrivateKey

    fun publicKey(alias: String): PublicKey = keyStore().getCertificate(alias).publicKey

    /** Signs [data]: the bytes go to the hardware, the DER signature comes back. */
    fun sign(key: PrivateKey, data: ByteArray): ByteArray =
        Signature.getInstance("SHA256withECDSA").run { initSign(key); update(data); sign() }

    /** Checks a signature with the public key. This runs in ordinary software: no secret is needed. */
    fun verify(key: PublicKey, data: ByteArray, signature: ByteArray): Boolean =
        Signature.getInstance("SHA256withECDSA").run { initVerify(key); update(data); verify(signature) }

    fun aliases(): List<String> = keyStore().aliases().toList()

    fun delete(alias: String) = keyStore().deleteEntry(alias)
}
