package com.example.ui.welcome

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.DiscoverBorder
import com.example.ui.theme.DiscoverLavender
import com.example.ui.theme.DiscoverLavenderContainer
import com.example.ui.theme.DiscoverLavenderLight
import com.example.ui.theme.DiscoverSurface
import com.example.ui.theme.DiscoverSurfaceContainer
import com.example.ui.theme.DiscoverTextMuted
import com.example.ui.theme.DiscoverTextPrimary
import com.example.ui.theme.DiscoverTextSecondary

@Composable
fun DiscoverWelcomeHeader(
    firstName: String,
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    onOpenAbout: () -> Unit,
    onOpenProfile: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "DISCOVER",
                style = MaterialTheme.typography.headlineMedium.copy(
                    letterSpacing = 1.sp,
                    fontWeight = FontWeight.Bold
                ),
                color = DiscoverTextPrimary
            )

            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = onOpenAbout,
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(DiscoverSurfaceContainer)
                        .border(1.dp, DiscoverBorder, CircleShape)
                ) {
                    Icon(
                        imageVector = Icons.Default.Info,
                        contentDescription = "À propos",
                        tint = DiscoverLavenderLight,
                        modifier = Modifier.size(18.dp)
                    )
                }

                Spacer(modifier = Modifier.width(8.dp))

                IconButton(
                    onClick = onOpenProfile,
                    modifier = Modifier
                        .size(42.dp)
                        .clip(CircleShape)
                        .background(DiscoverLavenderContainer)
                        .border(1.dp, DiscoverLavender.copy(alpha = 0.5f), CircleShape)
                        .testTag("home_profile_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Person,
                        contentDescription = "Profil",
                        tint = DiscoverLavenderLight,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        Text(
            text = "Bonjour $firstName 👋",
            style = MaterialTheme.typography.displayMedium,
            color = DiscoverTextPrimary
        )

        Spacer(modifier = Modifier.height(4.dp))

        Text(
            text = "Prête à explorer de nouveaux horizons ?",
            style = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.sp),
            color = DiscoverTextSecondary
        )

        Spacer(modifier = Modifier.height(16.dp))

        OutlinedTextField(
            value = searchQuery,
            onValueChange = onSearchQueryChange,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("search_text_field"),
            placeholder = {
                Text(
                    text = "Rechercher un sujet, une époque...",
                    style = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.sp),
                    color = DiscoverTextMuted
                )
            },
            leadingIcon = {
                Icon(
                    imageVector = Icons.Default.Search,
                    contentDescription = "Rechercher",
                    tint = DiscoverLavenderLight
                )
            },
            trailingIcon = {
                if (searchQuery.isNotEmpty()) {
                    IconButton(onClick = { onSearchQueryChange("") }) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Effacer",
                            tint = DiscoverTextSecondary
                        )
                    }
                }
            },
            singleLine = true,
            shape = RoundedCornerShape(16.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = DiscoverSurfaceContainer,
                unfocusedContainerColor = DiscoverSurfaceContainer,
                focusedBorderColor = DiscoverLavender,
                unfocusedBorderColor = DiscoverBorder,
                focusedTextColor = DiscoverTextPrimary,
                unfocusedTextColor = DiscoverTextPrimary
            )
        )
    }
}

@Composable
fun AboutDiscoverDialog(
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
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
                    text = "Projet individuel universitaire : Baccouche Nourane TP6\nApplication Android de découverte audio-visuelle synchronisée.",
                    style = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.sp),
                    color = DiscoverTextSecondary
                )
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = "Le Visual Storytelling synchronise narration et ressources documentées sans aucune image purement décorative.",
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
                    color = DiscoverLavenderLight
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Fermer", color = DiscoverLavender)
            }
        },
        containerColor = DiscoverSurface,
        shape = RoundedCornerShape(20.dp)
    )
}
