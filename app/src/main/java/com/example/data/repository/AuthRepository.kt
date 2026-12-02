package com.example.data.repository

import android.content.Context
import android.database.sqlite.SQLiteConstraintException
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.local.DiscoverDatabase
import com.example.data.model.User
import com.example.data.model.UserProfile
import com.example.utils.InputValidator
import com.example.utils.PasswordHasher
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map

private val Context.authSessionDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "discover_auth_session"
)

/**
 * État de la session d'authentification au démarrage et pendant l'utilisation de l'application.
 */
sealed interface AuthSessionState {
    data object Loading : AuthSessionState
    data object Unauthenticated : AuthSessionState
    data class Authenticated(val user: User) : AuthSessionState
}

/**
 * Champ ciblé par une erreur de formulaire d'authentification.
 */
enum class AuthErrorField {
    USERNAME,
    PASSWORD,
    GENERAL
}

/**
 * Résultat d'une opération d'inscription ou de connexion locale.
 */
sealed interface AuthResult {
    data class Success(val user: User) : AuthResult
    data class Error(
        val message: String,
        val field: AuthErrorField = AuthErrorField.GENERAL
    ) : AuthResult
}

/**
 * Gère l'inscription, la connexion sécurisée (PBKDF2WithHmacSHA256) dans Room
 * et la persistance de la session utilisateur dans DataStore.
 */
class AuthRepository(private val context: Context) {

    companion object {
        private val KEY_LOGGED_IN_USER_ID = longPreferencesKey("logged_in_user_id")
    }

    private val dao by lazy { DiscoverDatabase.getDatabase(context).discoverDao() }

    /**
     * Flux réactif indiquant si un utilisateur possède une session locale persistée.
     */
    @OptIn(ExperimentalCoroutinesApi::class)
    val sessionState: Flow<AuthSessionState> = context.authSessionDataStore.data
        .map { prefs -> prefs[KEY_LOGGED_IN_USER_ID] }
        .flatMapLatest { userId ->
            if (userId == null) {
                flowOf(AuthSessionState.Unauthenticated)
            } else {
                dao.getUserById(userId).map { user ->
                    if (user != null) {
                        AuthSessionState.Authenticated(user)
                    } else {
                        AuthSessionState.Unauthenticated
                    }
                }
            }
        }

    /**
     * Crée un nouveau compte utilisateur avec mot de passe haché et salé,
     * enregistre sa session et synchronise le profil affiché.
     */
    suspend fun register(rawUsername: String, rawPassword: String): AuthResult {
        val usernameError = InputValidator.validateUsername(rawUsername)
        if (usernameError != null) {
            return AuthResult.Error(usernameError, AuthErrorField.USERNAME)
        }
        val passwordError = InputValidator.validatePassword(rawPassword)
        if (passwordError != null) {
            return AuthResult.Error(passwordError, AuthErrorField.PASSWORD)
        }

        val cleanUsername = rawUsername.trim()
        if (dao.getUserByUsername(cleanUsername) != null) {
            return AuthResult.Error(
                message = "Ce nom d'utilisateur est déjà utilisé.",
                field = AuthErrorField.USERNAME
            )
        }

        val hashed = PasswordHasher.hashPassword(rawPassword)
        val newUser = User(
            username = cleanUsername,
            passwordHash = hashed.hash,
            salt = hashed.salt,
            createdAt = System.currentTimeMillis()
        )

        return try {
            val insertedId = dao.insertUser(newUser)
            val createdUser = newUser.copy(id = insertedId)
            persistSession(insertedId)
            syncDisplayNameWithUser(cleanUsername)
            AuthResult.Success(createdUser)
        } catch (_: SQLiteConstraintException) {
            AuthResult.Error(
                message = "Ce nom d'utilisateur est déjà utilisé.",
                field = AuthErrorField.USERNAME
            )
        }
    }

    /**
     * Authentifie un utilisateur existant par comparaison du hachage salé
     * et ouvre une session persistante.
     */
    suspend fun login(rawUsername: String, rawPassword: String): AuthResult {
        val usernameError = InputValidator.validateUsername(rawUsername)
        if (usernameError != null) {
            return AuthResult.Error(usernameError, AuthErrorField.USERNAME)
        }
        val passwordError = InputValidator.validatePassword(rawPassword)
        if (passwordError != null) {
            return AuthResult.Error(passwordError, AuthErrorField.PASSWORD)
        }

        val cleanUsername = rawUsername.trim()
        val existingUser = dao.getUserByUsername(cleanUsername)
            ?: return AuthResult.Error(
                message = "Utilisateur introuvable.",
                field = AuthErrorField.USERNAME
            )

        val matches = PasswordHasher.verifyPassword(
            password = rawPassword,
            storedHash = existingUser.passwordHash,
            storedSalt = existingUser.salt
        )
        if (!matches) {
            return AuthResult.Error(
                message = "Mot de passe incorrect.",
                field = AuthErrorField.PASSWORD
            )
        }

        persistSession(existingUser.id)
        syncDisplayNameWithUser(existingUser.username)
        return AuthResult.Success(existingUser)
    }

    /**
     * Supprime la session utilisateur enregistrée dans DataStore (déconnexion).
     */
    suspend fun logout() {
        context.authSessionDataStore.edit { prefs ->
            prefs.remove(KEY_LOGGED_IN_USER_ID)
        }
    }

    private suspend fun persistSession(userId: Long) {
        context.authSessionDataStore.edit { prefs ->
            prefs[KEY_LOGGED_IN_USER_ID] = userId
        }
    }

    private suspend fun syncDisplayNameWithUser(username: String) {
        val existingProfile = dao.getUserProfileSync()
        dao.upsertUserProfile(
            UserProfile(
                id = 1L,
                displayName = username,
                preferredTopics = existingProfile?.preferredTopics?.takeIf { it.isNotBlank() }
                    ?: DiscoverDatabase.DEFAULT_PROFILE_TOPICS_CSV
            )
        )
    }
}
