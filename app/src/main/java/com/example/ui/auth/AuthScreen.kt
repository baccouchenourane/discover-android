package com.example.ui.auth

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.theme.DiscoverBackground
import com.example.ui.theme.DiscoverBorder
import com.example.ui.theme.DiscoverLavender
import com.example.ui.theme.DiscoverLavenderContainer
import com.example.ui.theme.DiscoverLavenderLight
import com.example.ui.theme.DiscoverSurface
import com.example.ui.theme.DiscoverSurfaceContainer
import com.example.ui.theme.DiscoverTextMuted
import com.example.ui.theme.DiscoverTextPrimary
import com.example.ui.theme.DiscoverTextSecondary

/**
 * Écran d'authentification locale inspiré de Spotify, proposant les modes
 * « Se connecter » et « Créer un compte » dans la charte sombre DISCOVER.
 */
@Composable
fun AuthScreen(
    viewModel: AuthViewModel,
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val keyboardController = LocalSoftwareKeyboardController.current
    val isRegisterMode = uiState.mode == AuthMode.REGISTER

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(DiscoverBackground)
            .testTag("auth_screen")
    ) {
        // Halo lavande atmosphérique en haut de l'écran
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(260.dp)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            DiscoverLavenderContainer.copy(alpha = 0.75f),
                            DiscoverBackground
                        )
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 460.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Identité DISCOVER
                Box(
                    modifier = Modifier
                        .size(72.dp)
                        .clip(CircleShape)
                        .background(DiscoverLavenderContainer)
                        .border(1.5.dp, DiscoverLavender, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Headphones,
                        contentDescription = "Logo DISCOVER",
                        tint = DiscoverLavenderLight,
                        modifier = Modifier.size(36.dp)
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                Text(
                    text = "DISCOVER",
                    style = MaterialTheme.typography.displayMedium.copy(
                        letterSpacing = 2.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    color = DiscoverTextPrimary
                )

                Spacer(modifier = Modifier.height(4.dp))

                Text(
                    text = "Écoute • Vois • Apprends",
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontSize = 14.sp,
                        letterSpacing = 0.5.sp
                    ),
                    color = DiscoverLavenderLight
                )

                Spacer(modifier = Modifier.height(28.dp))

                // Carte principale d'authentification
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, DiscoverBorder, RoundedCornerShape(24.dp)),
                    color = DiscoverSurface,
                    shape = RoundedCornerShape(24.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp)
                    ) {
                        // Sélecteur de mode en pilule (Se connecter / Créer un compte)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(50))
                                .background(DiscoverSurfaceContainer)
                                .border(1.dp, DiscoverBorder, RoundedCornerShape(50))
                                .padding(4.dp)
                        ) {
                            AuthModeTab(
                                label = "Se connecter",
                                selected = !isRegisterMode,
                                onClick = { viewModel.switchMode(AuthMode.LOGIN) },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("auth_mode_login")
                            )
                            AuthModeTab(
                                label = "Créer un compte",
                                selected = isRegisterMode,
                                onClick = { viewModel.switchMode(AuthMode.REGISTER) },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("auth_mode_register")
                            )
                        }

                        Spacer(modifier = Modifier.height(20.dp))

                        Text(
                            text = if (isRegisterMode) {
                                "Bienvenue sur DISCOVER"
                            } else {
                                "Ravi de vous retrouver"
                            },
                            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                            color = DiscoverTextPrimary
                        )

                        Spacer(modifier = Modifier.height(4.dp))

                        Text(
                            text = if (isRegisterMode) {
                                "Créez votre profil local pour retrouver vos écoutes, favoris et thèmes."
                            } else {
                                "Connectez-vous pour accéder à vos podcasts documentés."
                            },
                            style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp),
                            color = DiscoverTextSecondary
                        )

                        Spacer(modifier = Modifier.height(20.dp))

                        OutlinedTextField(
                            value = uiState.username,
                            onValueChange = viewModel::onUsernameChange,
                            label = { Text("Nom d'utilisateur") },
                            placeholder = {
                                Text(
                                    text = "Ex. nourane",
                                    color = DiscoverTextMuted
                                )
                            },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Default.Person,
                                    contentDescription = null,
                                    tint = if (uiState.usernameError != null) {
                                        MaterialTheme.colorScheme.error
                                    } else {
                                        DiscoverLavenderLight
                                    }
                                )
                            },
                            singleLine = true,
                            isError = uiState.usernameError != null,
                            supportingText = uiState.usernameError?.let { errorMsg ->
                                {
                                    Text(
                                        text = errorMsg,
                                        color = MaterialTheme.colorScheme.error,
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                }
                            },
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Text,
                                imeAction = ImeAction.Next
                            ),
                            shape = RoundedCornerShape(16.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedContainerColor = DiscoverSurfaceContainer,
                                unfocusedContainerColor = DiscoverSurfaceContainer,
                                errorContainerColor = DiscoverSurfaceContainer,
                                focusedBorderColor = DiscoverLavender,
                                unfocusedBorderColor = DiscoverBorder,
                                errorBorderColor = MaterialTheme.colorScheme.error,
                                focusedTextColor = DiscoverTextPrimary,
                                unfocusedTextColor = DiscoverTextPrimary,
                                focusedLabelColor = DiscoverLavenderLight,
                                unfocusedLabelColor = DiscoverTextSecondary
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("auth_username_input")
                        )

                        Spacer(modifier = Modifier.height(12.dp))

                        OutlinedTextField(
                            value = uiState.password,
                            onValueChange = viewModel::onPasswordChange,
                            label = { Text("Mot de passe") },
                            placeholder = {
                                Text(
                                    text = "Au moins 6 caractères",
                                    color = DiscoverTextMuted
                                )
                            },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Default.Lock,
                                    contentDescription = null,
                                    tint = if (uiState.passwordError != null) {
                                        MaterialTheme.colorScheme.error
                                    } else {
                                        DiscoverLavenderLight
                                    }
                                )
                            },
                            trailingIcon = {
                                IconButton(
                                    onClick = viewModel::togglePasswordVisibility,
                                    modifier = Modifier.testTag("auth_password_toggle")
                                ) {
                                    Icon(
                                        imageVector = if (uiState.isPasswordVisible) {
                                            Icons.Default.VisibilityOff
                                        } else {
                                            Icons.Default.Visibility
                                        },
                                        contentDescription = if (uiState.isPasswordVisible) {
                                            "Masquer le mot de passe"
                                        } else {
                                            "Afficher le mot de passe"
                                        },
                                        tint = DiscoverTextSecondary
                                    )
                                }
                            },
                            singleLine = true,
                            isError = uiState.passwordError != null,
                            supportingText = uiState.passwordError?.let { errorMsg ->
                                {
                                    Text(
                                        text = errorMsg,
                                        color = MaterialTheme.colorScheme.error,
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                }
                            },
                            visualTransformation = if (uiState.isPasswordVisible) {
                                VisualTransformation.None
                            } else {
                                PasswordVisualTransformation()
                            },
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Password,
                                imeAction = ImeAction.Done
                            ),
                            keyboardActions = KeyboardActions(
                                onDone = {
                                    keyboardController?.hide()
                                    viewModel.submit()
                                }
                            ),
                            shape = RoundedCornerShape(16.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedContainerColor = DiscoverSurfaceContainer,
                                unfocusedContainerColor = DiscoverSurfaceContainer,
                                errorContainerColor = DiscoverSurfaceContainer,
                                focusedBorderColor = DiscoverLavender,
                                unfocusedBorderColor = DiscoverBorder,
                                errorBorderColor = MaterialTheme.colorScheme.error,
                                focusedTextColor = DiscoverTextPrimary,
                                unfocusedTextColor = DiscoverTextPrimary,
                                focusedLabelColor = DiscoverLavenderLight,
                                unfocusedLabelColor = DiscoverTextSecondary
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("auth_password_input")
                        )

                        if (uiState.generalError != null) {
                            Spacer(modifier = Modifier.height(12.dp))
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.25f))
                                    .border(
                                        1.dp,
                                        MaterialTheme.colorScheme.error.copy(alpha = 0.6f),
                                        RoundedCornerShape(12.dp)
                                    )
                                    .padding(horizontal = 12.dp, vertical = 10.dp)
                                    .testTag("auth_error_banner")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.ErrorOutline,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = uiState.generalError.orEmpty(),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = DiscoverTextPrimary
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(22.dp))

                        Button(
                            onClick = {
                                keyboardController?.hide()
                                viewModel.submit()
                            },
                            enabled = !uiState.isLoading,
                            shape = RoundedCornerShape(50),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = DiscoverLavender,
                                contentColor = DiscoverBackground,
                                disabledContainerColor = DiscoverLavender.copy(alpha = 0.5f),
                                disabledContentColor = DiscoverBackground
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .testTag("auth_submit_button")
                        ) {
                            if (uiState.isLoading) {
                                CircularProgressIndicator(
                                    color = DiscoverBackground,
                                    strokeWidth = 2.5.dp,
                                    modifier = Modifier.size(22.dp)
                                )
                            } else {
                                Text(
                                    text = if (isRegisterMode) "Créer mon compte" else "Se connecter",
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontWeight = FontWeight.Bold
                                    )
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                TextButton(
                    onClick = {
                        viewModel.switchMode(
                            if (isRegisterMode) AuthMode.LOGIN else AuthMode.REGISTER
                        )
                    },
                    modifier = Modifier.testTag("auth_switch_mode_link")
                ) {
                    Text(
                        text = if (isRegisterMode) {
                            "Déjà un compte ? Se connecter"
                        } else {
                            "Nouveau sur DISCOVER ? Créer un compte"
                        },
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = DiscoverLavenderLight,
                        textAlign = TextAlign.Center
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = "Session locale sécurisée • Aucun envoi de mot de passe",
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                    color = DiscoverTextMuted,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

@Composable
private fun AuthModeTab(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .height(44.dp)
            .clip(RoundedCornerShape(50))
            .background(if (selected) DiscoverLavender else Color.Transparent)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge.copy(
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                fontSize = 13.sp
            ),
            color = if (selected) DiscoverBackground else DiscoverTextSecondary,
            maxLines = 1
        )
    }
}
