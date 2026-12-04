package com.lin0721.linmusic.core.network.crypto

import java.math.BigInteger
import java.security.SecureRandom

// RFC 7748 X25519 纯 Kotlin 实现
internal object X25519 {

    const val KEY_SIZE = 32

    private val P: BigInteger = BigInteger.ONE.shiftLeft(255).subtract(BigInteger.valueOf(19))
    private val P_MINUS_2: BigInteger = P.subtract(BigInteger.valueOf(2))
    private val A24: BigInteger = BigInteger.valueOf(121665)
    private val BASE_POINT: ByteArray = ByteArray(KEY_SIZE).apply { this[0] = 9 }

    fun generatePrivateKey(random: SecureRandom): ByteArray =
        ByteArray(KEY_SIZE).also { random.nextBytes(it) }

    fun publicFromPrivate(privateKey: ByteArray): ByteArray {
        require(privateKey.size == KEY_SIZE) {
            "X25519 私钥长度必须为 $KEY_SIZE 字节，实际为 ${privateKey.size}"
        }
        return scalarMult(privateKey, BASE_POINT)
    }

    fun scalarMult(privateKey: ByteArray, peerPublicKey: ByteArray): ByteArray {
        require(privateKey.size == KEY_SIZE) {
            "X25519 私钥长度必须为 $KEY_SIZE 字节，实际为 ${privateKey.size}"
        }
        require(peerPublicKey.size == KEY_SIZE) {
            "X25519 公钥长度必须为 $KEY_SIZE 字节，实际为 ${peerPublicKey.size}"
        }

        val k = decodeScalar(privateKey)
        val u = decodeUCoordinate(peerPublicKey)

        val x1 = u
        var x2 = BigInteger.ONE
        var z2 = BigInteger.ZERO
        var x3 = u
        var z3 = BigInteger.ONE
        var swap = 0

        for (t in 254 downTo 0) {
            val kt = if (k.testBit(t)) 1 else 0
            swap = swap xor kt
            if (swap != 0) {
                val tmpX = x2
                x2 = x3
                x3 = tmpX
                val tmpZ = z2
                z2 = z3
                z3 = tmpZ
            }
            swap = kt

            val a = x2.add(z2).mod(P)
            val aa = a.multiply(a).mod(P)
            val b = x2.subtract(z2).mod(P)
            val bb = b.multiply(b).mod(P)
            val e = aa.subtract(bb).mod(P)
            val c = x3.add(z3).mod(P)
            val d = x3.subtract(z3).mod(P)
            val da = d.multiply(a).mod(P)
            val cb = c.multiply(b).mod(P)

            val daPlusCb = da.add(cb).mod(P)
            val daMinusCb = da.subtract(cb).mod(P)

            x3 = daPlusCb.multiply(daPlusCb).mod(P)
            z3 = x1.multiply(daMinusCb.multiply(daMinusCb).mod(P)).mod(P)
            x2 = aa.multiply(bb).mod(P)
            z2 = e.multiply(aa.add(A24.multiply(e).mod(P)).mod(P)).mod(P)
        }

        if (swap != 0) {
            val tmpX = x2
            x2 = x3
            x3 = tmpX
            val tmpZ = z2
            z2 = z3
            z3 = tmpZ
        }

        // 费马小定理求逆，z2 为 0 时结果为 0，符合 RFC 7748 规范
        val result = x2.multiply(z2.modPow(P_MINUS_2, P)).mod(P)
        return encodeLittleEndian(result)
    }

    // 清除第 255 位（最高位）后按 little-endian 解码
    private fun decodeUCoordinate(u: ByteArray): BigInteger {
        val be = ByteArray(KEY_SIZE)
        for (i in 0 until KEY_SIZE) {
            be[KEY_SIZE - 1 - i] = u[i]
        }
        be[0] = (be[0].toInt() and 0x7f).toByte()
        return BigInteger(1, be)
    }

    // 按 RFC 7748 第 5 节对私钥执行 clamping 并按 little-endian 解码
    private fun decodeScalar(k: ByteArray): BigInteger {
        val be = ByteArray(KEY_SIZE)
        for (i in 0 until KEY_SIZE) {
            be[KEY_SIZE - 1 - i] = k[i]
        }
        be[KEY_SIZE - 1] = (be[KEY_SIZE - 1].toInt() and 248).toByte()
        be[0] = ((be[0].toInt() and 127) or 64).toByte()
        return BigInteger(1, be)
    }

    private fun encodeLittleEndian(value: BigInteger): ByteArray {
        val normalized = value.mod(P)
        val be = normalized.toByteArray()
        val out = ByteArray(KEY_SIZE)
        for (i in 0 until KEY_SIZE) {
            val beIndex = be.size - 1 - i
            if (beIndex >= 0) {
                out[i] = be[beIndex]
            }
        }
        return out
    }
}
