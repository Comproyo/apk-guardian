package com.apkguardian.core.security

import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import java.security.KeyStore
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.KeyGenerator
import javax.crypto.Mac
import javax.crypto.SecretKey
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

/**
 * Verificador de PIN y código de emergencia:
 *   1) PBKDF2-HMAC-SHA256 con sal aleatoria (frena la fuerza bruta),
 *   2) HMAC-SHA256 con una clave guardada en Android Keystore (no exportable).
 * Sin la clave del Keystore, los datos copiados fuera del teléfono no sirven para adivinar el PIN.
 * Nunca se guarda el PIN en texto plano.
 */
object PinCrypto {
    private const val KEYSTORE = "AndroidKeyStore"
    private const val ALIAS = "apkguardian_secret_hmac"
    private const val ITERATIONS = 150_000

    fun newSalt(): ByteArray = ByteArray(16).also { SecureRandom().nextBytes(it) }

    private fun derive(secret: String, salt: ByteArray): ByteArray {
        val spec = PBEKeySpec(secret.toCharArray(), salt, ITERATIONS, 256)
        try {
            return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded
        } finally {
            spec.clearPassword()
        }
    }

    private fun hmacKey(): SecretKey {
        val keyStore = KeyStore.getInstance(KEYSTORE).apply { load(null) }
        (keyStore.getKey(ALIAS, null) as? SecretKey)?.let { return it }
        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_HMAC_SHA256, KEYSTORE)
        generator.init(
            KeyGenParameterSpec.Builder(ALIAS, KeyProperties.PURPOSE_SIGN).build()
        )
        return generator.generateKey()
    }

    /** Operación pesada: llamar siempre fuera del hilo principal. */
    fun seal(secret: String, salt: ByteArray): ByteArray {
        val mac = Mac.getInstance("HmacSHA256")
        mac.init(hmacKey())
        return mac.doFinal(derive(secret, salt))
    }

    fun matches(secret: String, salt: ByteArray, expected: ByteArray): Boolean =
        MessageDigest.isEqual(seal(secret, salt), expected)
}
