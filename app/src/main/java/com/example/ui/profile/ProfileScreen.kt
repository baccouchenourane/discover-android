package com.example.ui.profile

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForwardIos
import androidx.compose.material.icons.automirrored.filled.Help
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.adapter.CategoryChip
import com.example.adapter.SectionHeader
import com.example.data.repository.UserPreferencesRepository
import com.example.ui.DiscoverViewModel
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
import com.example.utils.InputValidator

private data class DiscoverBadge(
    val title: String,
    val description: String,
    val unlocked: Boolean
)

/**
 * Écran Profil affichant les statistiques utilisateur, les badges obtenus,
 * les préférences thématiques enregistrées dans Room et les paramètres de lecture.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProfileScreen(
    viewModel: DiscoverViewModel,
    loggedInUsername: String? = null,
    onLogout: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val userName by viewModel.userName.collectAsStateWithLifecycle()
    val favoriteEpisodes by viewModel.favoriteEpisodes.collectAsStateWithLifecycle()
    val progressMap by viewModel.progressMap.collectAsStateWithLifecycle()
    val listeningHistory by viewModel.allListeningHistory.collectAsStateWithLifecycle()
    val preferredTopics by viewModel.preferredTopics.collectAsStateWithLifecycle()
    val playbackSpeed by viewModel.playbackManager.playbackSpeed.collectAsStateWithLifecycle()
    val ttsEnabled by viewModel.playbackManager.ttsEnabled.collectAsStateWithLifecycle()

    var showAboutDialog by remember { mutableStateOf(false) }
    var showEditProfileDialog by remember { mutableStateOf(false) }
    var showSettingsDialog by remember { mutableStateOf(false) }
    var showHelpDialog by remember { mutableStateOf(false) }
    var showBadgesDialog by remember { mutableStateOf(false) }
    var editedName by remember(userName) { mutableStateOf(userName) }

    val availableTopics = UserPreferencesRepository.AVAILABLE_TOPICS
    val listenedCount = remember(progressMap, listeningHistory) {
        (progressMap.filterValues { it > 0 }.keys + listeningHistory.map { it.episodeId }).distinct().size
    }

    val badges = remember(listenedCount, favoriteEpisodes.size, preferredTopics.size) {
        listOf(
            DiscoverBadge(
                title = "Premier pas",
                description = "Lancer l'écoute d'au moins 1 épisode",
                unlocked = listenedCount >= 1
            ),
            DiscoverBadge(
                title = "Curieux visuel",
                description = "Explorer au moins 2 épisodes différents",
                unlocked = listenedCount >= 2
            ),
            DiscoverBadge(
                title = "Collectionneur",
                description = "Ajouter au moins 1 épisode en favori",
                unlocked = favoriteEpisodes.isNotEmpty()
            ),
            DiscoverBadge(
                title = "Esprit curieux",
                description = "Sélectionner au moins 3 thèmes favoris",
                unlocked = preferredTopics.size >= 3
            )
        )
    }
    val unlockedBadgeCount = badges.count { it.unlocked }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(DiscoverBackground)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 24.dp)
            .padding(bottom = 100.dp)
            .testTag("profile_screen"),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Avatar et identité utilisateur
        Box(
            modifier = Modifier
                .size(96.dp)
                .clip(CircleShape)
                .background(DiscoverLavenderContainer)
                .border(2.dp, DiscoverLavender, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Default.Person,
                contentDescription = "Avatar",
                tint = DiscoverLavenderLight,
                modifier = Modifier.size(52.dp)
            )
        }

        Spacer(modifier = Modifier.height(14.dp))

        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = userName,
                style = MaterialTheme.typography.headlineMedium,
                color = DiscoverTextPrimary
            )
            Spacer(modifier = Modifier.width(4.dp))
            IconButton(
                onClick = {
                    editedName = userName
                    showEditProfileDialog = true
                },
                modifier = Modifier
                    .size(48.dp)
                    .testTag("edit_profile_button")
            ) {
                Icon(
                    imageVector = Icons.Default.Edit,
                    contentDescription = "Modifier le profil",
                    tint = DiscoverLavenderLight,
                    modifier = Modifier.size(18.dp)
                )
            }
        }

        if (!loggedInUsername.isNullOrBlank()) {
            Surface(
                color = DiscoverSurfaceContainer,
                shape = RoundedCornerShape(50),
                modifier = Modifier
                    .padding(bottom = 6.dp)
                    .border(1.dp, DiscoverBorder, RoundedCornerShape(50))
            ) {
                Text(
                    text = "@$loggedInUsername",
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 12.sp
                    ),
                    color = DiscoverLavenderLight,
                    modifier = Modifier
                        .padding(horizontal = 12.dp, vertical = 4.dp)
                        .testTag("profile_connected_username")
                )
            }
        }

        Text(
            text = "Explorer • Apprendre • Grandir",
            style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
            color = DiscoverLavenderLight
        )

        Spacer(modifier = Modifier.height(24.dp))

        // Grille de statistiques réelles
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            StatCard(
                value = "$listenedCount",
                label = "Épisodes écoutés",
                modifier = Modifier.weight(1f)
            )
            StatCard(
                value = "$unlockedBadgeCount/${badges.size}",
                label = "Badges obtenus",
                modifier = Modifier
                    .weight(1f)
                    .clickable { showBadgesDialog = true }
            )
            StatCard(
                value = "${favoriteEpisodes.size}",
                label = "Favoris",
                modifier = Modifier.weight(1f)
            )
        }

        Spacer(modifier = Modifier.height(28.dp))

        // Section "Mes préférences" interactive pour guider les recommandations IA
        SectionHeader(title = "Mes préférences")

        Text(
            text = "Touchez vos thèmes favoris pour personnaliser les recommandations IA",
            style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
            color = DiscoverTextSecondary,
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(10.dp))

        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            availableTopics.forEach { topic ->
                CategoryChip(
                    category = topic,
                    isSelected = preferredTopics.contains(topic),
                    onClick = { viewModel.togglePreferredTopic(topic) }
                )
            }
        }

        Spacer(modifier = Modifier.height(28.dp))

        // Menu de paramètres & aide
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            ProfileMenuItem(
                icon = Icons.Default.Settings,
                title = "Paramètres",
                onClick = { showSettingsDialog = true },
                modifier = Modifier.testTag("profile_settings_button")
            )
            ProfileMenuItem(
                icon = Icons.AutoMirrored.Filled.Help,
                title = "Aide & FAQ",
                onClick = { showHelpDialog = true },
                modifier = Modifier.testTag("profile_help_button")
            )
            ProfileMenuItem(
                icon = Icons.Default.Info,
                title = "À propos de DISCOVER",
                onClick = { showAboutDialog = true },
                modifier = Modifier.testTag("profile_about_button")
            )
        }

        Spacer(modifier = Modifier.height(20.dp))

        OutlinedButton(
            onClick = onLogout,
            shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.outlinedButtonColors(
                contentColor = MaterialTheme.colorScheme.error
            ),
            border = androidx.compose.foundation.BorderStroke(
                1.dp,
                MaterialTheme.colorScheme.error.copy(alpha = 0.55f)
            ),
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
                .testTag("profile_logout_button")
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.Logout,
                contentDescription = null,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "Se déconnecter",
                style = MaterialTheme.typography.titleSmall.copy(
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp
                )
            )
        }
    }

    if (showEditProfileDialog) {
        val nameError = remember(editedName) { InputValidator.validateProfileName(editedName) }
        AlertDialog(
            onDismissRequest = { showEditProfileDialog = false },
            title = {
                Text(
                    text = "Modifier le profil",
                    style = MaterialTheme.typography.titleLarge,
                    color = DiscoverTextPrimary
                )
            },
            text = {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "Nom affiché dans l'application :",
                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
                        color = DiscoverTextSecondary
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedTextField(
                        value = editedName,
                        onValueChange = { editedName = it },
                        singleLine = true,
                        isError = nameError != null,
                        label = { Text("Nom complet") },
                        supportingText = if (nameError != null) {
                            {
                                Text(
                                    text = nameError,
                                    color = MaterialTheme.colorScheme.error,
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                        } else null,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = DiscoverLavender,
                            unfocusedBorderColor = DiscoverBorder,
                            errorBorderColor = MaterialTheme.colorScheme.error,
                            focusedTextColor = DiscoverTextPrimary,
                            unfocusedTextColor = DiscoverTextPrimary
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("edit_profile_name_input")
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (nameError == null) {
                            viewModel.updateUserName(editedName.trim())
                            showEditProfileDialog = false
                        }
                    },
                    enabled = nameError == null,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = DiscoverLavender,
                        contentColor = DiscoverBackground
                    ),
                    modifier = Modifier.testTag("edit_profile_save_button")
                ) {
                    Text("Enregistrer", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showEditProfileDialog = false }) {
                    Text("Annuler", color = DiscoverTextSecondary)
                }
            },
            containerColor = DiscoverSurface,
            shape = RoundedCornerShape(20.dp)
        )
    }

    if (showSettingsDialog) {
        AlertDialog(
            onDismissRequest = { showSettingsDialog = false },
            title = {
                Text(
                    text = "Paramètres",
                    style = MaterialTheme.typography.titleLarge,
                    color = DiscoverTextPrimary
                )
            },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Synthèse vocale (TTS)",
                                style = MaterialTheme.typography.titleSmall.copy(fontSize = 14.sp),
                                color = DiscoverTextPrimary
                            )
                            Text(
                                text = "Décrire les visuels à voix haute",
                                style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
                                color = DiscoverTextSecondary
                            )
                        }
                        Switch(
                            checked = ttsEnabled,
                            onCheckedChange = { viewModel.playbackManager.toggleTts() },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = DiscoverBackground,
                                checkedTrackColor = DiscoverLavender
                            )
                        )
                    }

                    Column {
                        Text(
                            text = "Vitesse de lecture par défaut",
                            style = MaterialTheme.typography.titleSmall.copy(fontSize = 14.sp),
                            color = DiscoverTextPrimary
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(1.0f, 1.25f, 1.5f).forEach { speed ->
                                val selected = playbackSpeed == speed
                                Surface(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(10.dp))
                                        .border(
                                            1.dp,
                                            if (selected) DiscoverLavender else DiscoverBorder,
                                            RoundedCornerShape(10.dp)
                                        )
                                        .clickable { viewModel.playbackManager.setSpeed(speed) },
                                    color = if (selected) DiscoverLavender else DiscoverSurfaceContainer,
                                    shape = RoundedCornerShape(10.dp)
                                ) {
                                    Text(
                                        text = "${speed}x",
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 12.sp
                                        ),
                                        color = if (selected) DiscoverBackground else DiscoverTextPrimary,
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                                    )
                                }
                            }
                        }
                    }

                    OutlinedButton(
                        onClick = {
                            viewModel.clearListeningHistory()
                        },
                        enabled = listeningHistory.isNotEmpty(),
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.DeleteOutline,
                            contentDescription = null,
                            tint = if (listeningHistory.isNotEmpty()) DiscoverLavenderLight else DiscoverTextMuted,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Effacer l'historique d'écoute (${listeningHistory.size})",
                            color = if (listeningHistory.isNotEmpty()) DiscoverTextPrimary else DiscoverTextMuted,
                            fontSize = 13.sp
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showSettingsDialog = false }) {
                    Text("Fermer", color = DiscoverLavender)
                }
            },
            containerColor = DiscoverSurface,
            shape = RoundedCornerShape(20.dp)
        )
    }

    if (showHelpDialog) {
        AlertDialog(
            onDismissRequest = { showHelpDialog = false },
            title = {
                Text(
                    text = "Aide & FAQ",
                    style = MaterialTheme.typography.titleLarge,
                    color = DiscoverLavender
                )
            },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    HelpFaqItem(
                        question = "Comment fonctionnent les visuels synchronisés ?",
                        answer = "Chaque épisode déclenche ses schémas et documents à des horodatages précis. Vous pouvez aussi explorer la galerie librement ou toucher un visuel pour l'agrandir et consulter sa source."
                    )
                    HelpFaqItem(
                        question = "À quoi sert le Mode immersion ?",
                        answer = "Il affiche le visuel en plein écran avec un mouvement Ken Burns, des sous-titres karaoké synchronisés et une palette de couleurs adaptée à l'image."
                    )
                    HelpFaqItem(
                        question = "Comment poser une question sur un épisode ?",
                        answer = "Touchez « Demander à l'IA » depuis la fiche d'épisode ou le lecteur pour ouvrir le mini-chat contextuel."
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { showHelpDialog = false }) {
                    Text("Compris", color = DiscoverLavender)
                }
            },
            containerColor = DiscoverSurface,
            shape = RoundedCornerShape(20.dp)
        )
    }

    if (showBadgesDialog) {
        AlertDialog(
            onDismissRequest = { showBadgesDialog = false },
            title = {
                Text(
                    text = "Vos badges ($unlockedBadgeCount/${badges.size})",
                    style = MaterialTheme.typography.titleLarge,
                    color = DiscoverTextPrimary
                )
            },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    badges.forEach { badge ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(DiscoverSurfaceContainer)
                                .border(
                                    1.dp,
                                    if (badge.unlocked) DiscoverLavender.copy(alpha = 0.5f) else DiscoverBorder,
                                    RoundedCornerShape(12.dp)
                                )
                                .padding(10.dp)
                        ) {
                            Icon(
                                imageVector = if (badge.unlocked) Icons.Default.CheckCircle else Icons.Default.Lock,
                                contentDescription = null,
                                tint = if (badge.unlocked) DiscoverLavender else DiscoverTextMuted,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = badge.title,
                                    style = MaterialTheme.typography.titleSmall.copy(fontSize = 14.sp),
                                    color = if (badge.unlocked) DiscoverTextPrimary else DiscoverTextMuted
                                )
                                Text(
                                    text = badge.description,
                                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
                                    color = DiscoverTextSecondary
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showBadgesDialog = false }) {
                    Text("Fermer", color = DiscoverLavender)
                }
            },
            containerColor = DiscoverSurface,
            shape = RoundedCornerShape(20.dp)
        )
    }

    if (showAboutDialog) {
        AlertDialog(
            onDismissRequest = { showAboutDialog = false },
            title = {
                Text(
                    text = "DISCOVER",
                    style = MaterialTheme.typography.titleLarge,
                    color = DiscoverLavender
                )
            },
            text = {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "Écoute • Vois • Apprends",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = DiscoverTextPrimary
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Projet individuel universitaire : Baccouche Nourane TP6\nVersion 1.0 - Octobre 2026",
                        style = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.sp),
                        color = DiscoverTextSecondary
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "DISCOVER réunit narration audio structurée et visuels documentés synchronisés.",
                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
                        color = DiscoverLavenderLight
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { showAboutDialog = false }) {
                    Text("Fermer", color = DiscoverLavender)
                }
            },
            containerColor = DiscoverSurface,
            shape = RoundedCornerShape(20.dp)
        )
    }
}

@Composable
private fun HelpFaqItem(
    question: String,
    answer: String
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(DiscoverSurfaceContainer)
            .border(1.dp, DiscoverBorder, RoundedCornerShape(12.dp))
            .padding(10.dp)
    ) {
        Text(
            text = question,
            style = MaterialTheme.typography.titleSmall.copy(
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp
            ),
            color = DiscoverLavenderLight
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = answer,
            style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
            color = DiscoverTextSecondary
        )
    }
}

@Composable
fun StatCard(
    value: String,
    label: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .border(1.dp, DiscoverBorder, RoundedCornerShape(16.dp)),
        color = DiscoverSurface,
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(
            modifier = Modifier.padding(vertical = 14.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge.copy(
                    fontWeight = FontWeight.Bold,
                    fontSize = 20.sp
                ),
                color = DiscoverLavender
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
                color = DiscoverTextMuted,
                maxLines = 1
            )
        }
    }
}

@Composable
fun ProfileMenuItem(
    icon: ImageVector,
    title: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .border(1.dp, DiscoverBorder, RoundedCornerShape(16.dp))
            .clickable(onClick = onClick),
        color = DiscoverSurface,
        shape = RoundedCornerShape(16.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = DiscoverLavenderLight,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(14.dp))
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium
                    ),
                    color = DiscoverTextPrimary
                )
            }

            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowForwardIos,
                contentDescription = null,
                tint = DiscoverTextMuted,
                modifier = Modifier.size(14.dp)
            )
        }
    }
}
