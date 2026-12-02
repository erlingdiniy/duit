package com.diniy.duit.sharedspace

import java.security.KeyFactory
import java.security.KeyPair
import java.security.KeyPairGenerator
import java.security.MessageDigest
import java.security.PrivateKey
import java.security.PublicKey
import java.security.SecureRandom
import java.security.Signature
import java.security.spec.ECGenParameterSpec
import java.security.spec.PKCS8EncodedKeySpec
import java.security.spec.X509EncodedKeySpec
import java.util.Base64
import javax.crypto.Cipher
import javax.crypto.KeyAgreement
import javax.crypto.Mac
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.SecretKeySpec

/**
 * Primitives for Shared Finance, all from the platform (no extra crypto library):
 * AES-256-GCM for space data, EC P-256 ECDSA for member signatures, and ECDH + HKDF-SHA256 to hand a new space key
 * to each remaining member when someone's access is revoked.
 */
object SpaceCrypto {
    private val random = SecureRandom()
    private val b64 = Base64.getUrlEncoder().withoutPadding()
    private val unb64 = Base64.getUrlDecoder()

    fun enc(bytes: ByteArray): String = b64.encodeToString(bytes)
    fun dec(text: String): ByteArray = unb64.decode(text)

    fun newSpaceKey(): ByteArray = ByteArray(32).also(random::nextBytes)
    fun newId(): String = ByteArray(12).also(random::nextBytes).let(::enc)

    fun newIdentity(): KeyPair = KeyPairGenerator.getInstance("EC").apply { initialize(ECGenParameterSpec("secp256r1"), random) }.generateKeyPair()
    fun publicKey(encoded: ByteArray): PublicKey = KeyFactory.getInstance("EC").generatePublic(X509EncodedKeySpec(encoded))
    fun privateKey(encoded: ByteArray): PrivateKey = KeyFactory.getInstance("EC").generatePrivate(PKCS8EncodedKeySpec(encoded))

    fun sign(key: PrivateKey, data: String): String =
        enc(Signature.getInstance("SHA256withECDSA").apply { initSign(key) ; update(data.toByteArray(Charsets.UTF_8)) }.sign())

    fun verify(key: PublicKey, data: String, signature: String): Boolean = runCatching {
        Signature.getInstance("SHA256withECDSA").apply { initVerify(key); update(data.toByteArray(Charsets.UTF_8)) }.verify(dec(signature))
    }.getOrDefault(false)

    /** AES-256-GCM; returns iv || ciphertext+tag. [aad] binds the ciphertext to its space, member and epoch. */
    fun seal(key: ByteArray, plaintext: ByteArray, aad: String): ByteArray {
        val iv = ByteArray(12).also(random::nextBytes)
        val c = Cipher.getInstance("AES/GCM/NoPadding").apply { init(Cipher.ENCRYPT_MODE, SecretKeySpec(key, "AES"), GCMParameterSpec(128, iv)); updateAAD(aad.toByteArray()) }
        return iv + c.doFinal(plaintext)
    }

    /** Throws on a wrong key, wrong aad or any tampering. */
    fun open(key: ByteArray, sealed: ByteArray, aad: String): ByteArray {
        require(sealed.size > 12 + 16) { "Too short" }
        val c = Cipher.getInstance("AES/GCM/NoPadding").apply {
            init(Cipher.DECRYPT_MODE, SecretKeySpec(key, "AES"), GCMParameterSpec(128, sealed, 0, 12)); updateAAD(aad.toByteArray())
        }
        return c.doFinal(sealed, 12, sealed.size - 12)
    }

    /** Wraps [secret] for one member's public key with a fresh ephemeral EC key (ECIES-style). */
    fun wrapFor(recipient: PublicKey, secret: ByteArray, context: String): Pair<String, String> {
        val eph = newIdentity()
        val k = hkdf(agree(eph.private, recipient), context)
        return enc(eph.public.encoded) to enc(seal(k, secret, context))
    }

    fun unwrap(mine: PrivateKey, ephemeralPublic: String, wrapped: String, context: String): ByteArray =
        open(hkdf(agree(mine, publicKey(dec(ephemeralPublic))), context), dec(wrapped), context)

    private fun agree(priv: PrivateKey, pub: PublicKey): ByteArray =
        KeyAgreement.getInstance("ECDH").apply { init(priv); doPhase(pub, true) }.generateSecret()

    /** HKDF-SHA256 (RFC 5869), 32-byte output. */
    fun hkdf(ikm: ByteArray, info: String, salt: ByteArray = ByteArray(32)): ByteArray {
        val prk = Mac.getInstance("HmacSHA256").apply { init(SecretKeySpec(salt, "HmacSHA256")) }.doFinal(ikm)
        return Mac.getInstance("HmacSHA256").apply { init(SecretKeySpec(prk, "HmacSHA256")) }.doFinal(info.toByteArray() + byteArrayOf(1))
    }

    fun sha256(vararg parts: ByteArray): ByteArray = MessageDigest.getInstance("SHA-256").apply { parts.forEach { update(it) } }.digest()

    /**
     * Six digits both phones show for a pending member. Equal digits mean the device in front of the admin is the one
     * whose key the admin is approving (the invite alone can be copied; this comparison can't).
     */
    fun safetyCode(spaceId: String, memberPublicKey: ByteArray): String {
        val h = sha256(spaceId.toByteArray(), memberPublicKey)
        val n = ((h[0].toLong() and 0xff) shl 24 or ((h[1].toLong() and 0xff) shl 16) or ((h[2].toLong() and 0xff) shl 8) or (h[3].toLong() and 0xff)) % 1_000_000
        return n.toString().padStart(6, '0').let { it.substring(0, 3) + " " + it.substring(3) }
    }
}
