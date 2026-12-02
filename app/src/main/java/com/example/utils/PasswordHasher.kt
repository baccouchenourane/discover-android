package com.example.utils

import java.security.MessageDigest
import java.security.NoSuchAlgorithmException
import java.security.SecureRandom
import java.util.Base64
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

/**
 * Utilitaire cryptographique pour le hachage salé des mots de passe locaux
 * via `PBKDF2WithHmacSHA256` et vérification en temps constant.
 */
object PasswordHasher {

    private const val ALGORITHM = "PBKDF2WithHmacSHA256"
    private const val FALLBACK_ALGORITHM = "PBKDF2WithHmacSHA1"
    private const val SALT_BYTES = 16
    private const val ITERATIONS = 120_000
    private const val KEY_LENGTH_BITS = 256

    /**
     * Résultat d'un hachage contenant l'empreinte dérivée et son sel aléatoire (encodés en Base64).
     */
    data class HashedPassword(
        val hash: String,
        val salt: String
    )

    /**
     * Génère un sel aléatoire cryptographique et dérive le condensat salé du mot de passe.
     */
    fun hashPassword(password: String): HashedPassword {
        val saltBytes = ByteArray(SALT_BYTES)
        SecureRandom().nextBytes(saltBytes)
        val hashBytes = deriveKey(password, saltBytes)
        return HashedPassword(
            hash = Base64.getEncoder().encodeToString(hashBytes),
            salt = Base64.getEncoder().encodeToString(saltBytes)
        )
    }

    /**
     * Vérifie un mot de passe en clair par rapport au sel et à l'empreinte stockés en base.
     */
    fun verifyPassword(password: String, storedHash: String, storedSalt: String): Boolean {
        return try {
            val saltBytes = Base64.getDecoder().decode(storedSalt)
            val expectedBytes = Base64.getDecoder().decode(storedHash)
            val actualBytes = deriveKey(password, saltBytes)
            MessageDigest.isEqual(expectedBytes, actualBytes)
        } catch (_: Exception) {
            false
        }
    }

    private fun deriveKey(password: String, saltBytes: ByteArray): ByteArray {
        val spec = PBEKeySpec(password.toCharArray(), saltBytes, ITERATIONS, KEY_LENGTH_BITS)
        return try {
            try {
                SecretKeyFactory.getInstance(ALGORITHM).generateSecret(spec).encoded
            } catch (_: NoSuchAlgorithmException) {
                SecretKeyFactory.getInstance(FALLBACK_ALGORITHM).generateSecret(spec).encoded
            }
        } finally {
            spec.clearPassword()
        }
    }
}
