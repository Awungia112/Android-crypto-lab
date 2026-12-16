package io.github.awungia112.cryptolab.core

/*
 * An ECDSA signature is two numbers, r and s. There are two common ways to write them down:
 *
 *   DER (what Java and Android return):  30 len | 02 len r | 02 len s
 *     - a small ASN.1 structure, 70 to 72 bytes for P-256
 *     - each number is as short as possible, but gets a leading 00 byte
 *       when its top bit is set (otherwise it would read as negative)
 *
 *   Raw, also called IEEE P1363 (what JWS and COSE expect):  r | s
 *     - each number padded to exactly 32 bytes for P-256, 64 bytes in all
 */

/** Turns a DER ECDSA signature into raw r‖s, each number [size] bytes (32 for P-256). */
fun derToRaw(der: ByteArray, size: Int = 32): ByteArray {
    require(der.size >= 8 && der[0] == 0x30.toByte()) { "not a DER sequence" }
    require(der[1].toInt() and 0xff == der.size - 2) { "DER length does not match" }
    var i = 2
    fun readInteger(): ByteArray {
        require(i + 2 <= der.size && der[i] == 0x02.toByte()) { "not a DER integer at byte $i" }
        val len = der[i + 1].toInt() and 0xff
        require(i + 2 + len <= der.size) { "DER integer runs past the end" }
        val value = der.copyOfRange(i + 2, i + 2 + len)
        i += 2 + len
        val trimmed = value.dropWhile { it == 0.toByte() }.toByteArray() // drop DER's sign byte
        require(trimmed.size <= size) { "number longer than $size bytes" }
        return ByteArray(size - trimmed.size) + trimmed // pad on the left
    }
    val r = readInteger()
    val s = readInteger()
    require(i == der.size) { "extra bytes after the signature" }
    return r + s
}

/** The reverse of [derToRaw]: raw r‖s back into DER, so Java's Signature.verify accepts it. */
fun rawToDer(raw: ByteArray): ByteArray {
    require(raw.isNotEmpty() && raw.size % 2 == 0) { "raw signature must be two equal halves" }
    val half = raw.size / 2
    fun integer(bytes: ByteArray): ByteArray {
        var v = bytes.dropWhile { it == 0.toByte() }.toByteArray()
        if (v.isEmpty()) v = byteArrayOf(0)
        if (v[0].toInt() and 0x80 != 0) v = byteArrayOf(0) + v // keep it positive
        return byteArrayOf(0x02, v.size.toByte()) + v
    }
    val body = integer(raw.copyOfRange(0, half)) + integer(raw.copyOfRange(half, raw.size))
    require(body.size < 128) { "too long for a one-byte DER length" }
    return byteArrayOf(0x30, body.size.toByte()) + body
}
