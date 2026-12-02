package com.example.ui.auth

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.repository.AuthErrorField
import com.example.data.repository.AuthRepository
import com.example.data.repository.AuthResult
import com.example.data.repository.AuthSessionState
import com.example.utils.InputValidator
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * Mode actif sur l'écran d'authentification locale.
 */
enum class AuthMode {
    LOGIN,
    REGISTER
}

/**
 * État immuable du formulaire de connexion et d'inscription.
 */
data class AuthUiState(
    val mode: AuthMode = AuthMode.LOGIN,
    val username: String = "",
    val password: String = "",
    val isPasswordVisible: Boolean = false,
    val usernameError: String? = null,
    val passwordError: String? = null,
    val generalError: String? = null,
    val isLoading: Boolean = false
)

/**
 * ViewModel responsable de l'authentification locale (inscription, connexion, déconnexion)
 * et de l'observation de la session persistée dans DataStore.
 */
class AuthViewModel(application: Application) : AndroidViewModel(application) {

    private val authRepository = AuthRepository(application)

    val sessionState: StateFlow<AuthSessionState> = authRepository.sessionState.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = AuthSessionState.Loading
    )

    private val _uiState = MutableStateFlow(AuthUiState())
    val uiState: StateFlow<AuthUiState> = _uiState.asStateFlow()

    /**
     * Bascule entre « Se connecter » et « Créer un compte » en réinitialisant les erreurs.
     */
    fun switchMode(mode: AuthMode) {
        _uiState.update {
            it.copy(
                mode = mode,
                usernameError = null,
                passwordError = null,
                generalError = null,
                isLoading = false
            )
        }
    }

    /**
     * Met à jour le champ nom d'utilisateur et efface l'erreur associée.
     */
    fun onUsernameChange(newValue: String) {
        _uiState.update {
            it.copy(
                username = newValue,
                usernameError = null,
                generalError = null
            )
        }
    }

    /**
     * Met à jour le champ mot de passe et efface l'erreur associée.
     */
    fun onPasswordChange(newValue: String) {
        _uiState.update {
            it.copy(
                password = newValue,
                passwordError = null,
                generalError = null
            )
        }
    }

    /**
     * Affiche ou masque le mot de passe en clair.
     */
    fun togglePasswordVisibility() {
        _uiState.update { it.copy(isPasswordVisible = !it.isPasswordVisible) }
    }

    /**
     * Valide les champs localement puis exécute l'inscription ou la connexion dans Room.
     */
    fun submit() {
        val current = _uiState.value
        if (current.isLoading) return

        val usernameValidation = InputValidator.validateUsername(current.username)
        val passwordValidation = InputValidator.validatePassword(current.password)

        if (usernameValidation != null || passwordValidation != null) {
            _uiState.update {
                it.copy(
                    usernameError = usernameValidation,
                    passwordError = passwordValidation,
                    generalError = null
                )
            }
            return
        }

        _uiState.update {
            it.copy(
                isLoading = true,
                usernameError = null,
                passwordError = null,
                generalError = null
            )
        }

        viewModelScope.launch {
            val result = try {
                when (current.mode) {
                    AuthMode.LOGIN -> authRepository.login(current.username, current.password)
                    AuthMode.REGISTER -> authRepository.register(current.username, current.password)
                }
            } catch (_: Exception) {
                AuthResult.Error(
                    message = "Une erreur inattendue est survenue. Veuillez réessayer.",
                    field = AuthErrorField.GENERAL
                )
            }

            when (result) {
                is AuthResult.Success -> {
                    _uiState.update {
                        AuthUiState(mode = AuthMode.LOGIN)
                    }
                }
                is AuthResult.Error -> {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            usernameError = if (result.field == AuthErrorField.USERNAME) result.message else null,
                            passwordError = if (result.field == AuthErrorField.PASSWORD) result.message else null,
                            generalError = if (result.field == AuthErrorField.GENERAL) result.message else null
                        )
                    }
                }
            }
        }
    }

    /**
     * Ferme la session persistée de l'utilisateur connecté et réinitialise le formulaire.
     */
    fun logout() {
        viewModelScope.launch {
            authRepository.logout()
            _uiState.value = AuthUiState(mode = AuthMode.LOGIN)
        }
    }
}
