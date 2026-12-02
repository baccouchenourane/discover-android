package com.example.utils

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.Build

/**
 * Centralise la validation des saisies utilisateur et la vérification réseau
 * afin d'éviter tout plantage et d'afficher des messages d'erreur explicites.
 */
object InputValidator {

    const val MIN_PROFILE_NAME_LENGTH = 2
    const val MAX_PROFILE_NAME_LENGTH = 40
    const val MIN_USERNAME_LENGTH = 3
    const val MAX_USERNAME_LENGTH = 30
    const val MIN_PASSWORD_LENGTH = 6
    const val MAX_PASSWORD_LENGTH = 64
    const val MAX_CHAT_QUESTION_LENGTH = 500

    private val PROFILE_NAME_REGEX = Regex("^[\\p{L}][\\p{L}\\p{N}\\s'\\-.]*$")
    private val USERNAME_REGEX = Regex("^[\\p{L}\\p{N}][\\p{L}\\p{N}._\\-\\s]*$")

    /**
     * Valide un nom d'utilisateur saisi dans l'écran Profil.
     *
     * @return Message d'erreur explicite en français, ou `null` si la saisie est valide.
     */
    fun validateProfileName(rawName: String): String? {
        val trimmed = rawName.trim()
        return when {
            trimmed.isEmpty() -> "Le nom du profil ne peut pas être vide."
            trimmed.length < MIN_PROFILE_NAME_LENGTH ->
                "Le nom doit contenir au moins $MIN_PROFILE_NAME_LENGTH caractères."
            trimmed.length > MAX_PROFILE_NAME_LENGTH ->
                "Le nom ne doit pas dépasser $MAX_PROFILE_NAME_LENGTH caractères."
            !PROFILE_NAME_REGEX.matches(trimmed) ->
                "Saisie invalide : commencez par une lettre et évitez les caractères spéciaux."
            else -> null
        }
    }

    /**
     * Valide un nom d'utilisateur pour l'inscription et la connexion.
     *
     * @return Message d'erreur explicite en français, ou `null` si le nom est valide.
     */
    fun validateUsername(rawUsername: String): String? {
        val trimmed = rawUsername.trim()
        return when {
            trimmed.isEmpty() -> "Le nom d'utilisateur ne peut pas être vide."
            trimmed.length < MIN_USERNAME_LENGTH ->
                "Le nom d'utilisateur doit contenir au moins $MIN_USERNAME_LENGTH caractères."
            trimmed.length > MAX_USERNAME_LENGTH ->
                "Le nom d'utilisateur ne doit pas dépasser $MAX_USERNAME_LENGTH caractères."
            !USERNAME_REGEX.matches(trimmed) ->
                "Nom d'utilisateur invalide : utilisez uniquement lettres, chiffres, espaces, points ou tirets."
            else -> null
        }
    }

    /**
     * Valide un mot de passe pour l'inscription et la connexion.
     *
     * @return Message d'erreur explicite en français, ou `null` si le mot de passe est valide.
     */
    fun validatePassword(rawPassword: String): String? {
        return when {
            rawPassword.isBlank() -> "Le mot de passe ne peut pas être vide."
            rawPassword.length < MIN_PASSWORD_LENGTH ->
                "Le mot de passe doit contenir au moins $MIN_PASSWORD_LENGTH caractères."
            rawPassword.length > MAX_PASSWORD_LENGTH ->
                "Le mot de passe ne doit pas dépasser $MAX_PASSWORD_LENGTH caractères."
            else -> null
        }
    }

    /**
     * Valide une question envoyée à l'assistant IA d'un épisode.
     *
     * @return Message d'erreur explicite en français, ou `null` si la question est valide.
     */
    fun validateChatQuestion(rawQuestion: String): String? {
        val trimmed = rawQuestion.trim()
        return when {
            trimmed.isEmpty() -> "Veuillez saisir une question avant d'envoyer."
            trimmed.length > MAX_CHAT_QUESTION_LENGTH ->
                "La question ne doit pas dépasser $MAX_CHAT_QUESTION_LENGTH caractères."
            else -> null
        }
    }

    /**
     * Normalise une requête de recherche pour ignorer les espaces superflus.
     */
    fun normalizeSearchQuery(rawQuery: String): String = rawQuery.trim()

    /**
     * Indique si une interface réseau disposant d'un accès Internet est active.
     */
    @Suppress("DEPRECATION")
    fun isNetworkAvailable(context: Context): Boolean {
        return try {
            val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
                ?: return true
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                val network = cm.activeNetwork ?: return false
                val capabilities = cm.getNetworkCapabilities(network) ?: return false
                capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
            } else {
                cm.activeNetworkInfo?.isConnected == true
            }
        } catch (_: Exception) {
            true
        }
    }
}
