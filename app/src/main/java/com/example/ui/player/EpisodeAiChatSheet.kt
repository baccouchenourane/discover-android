package com.example.ui.player

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.Episode
import com.example.utils.AiChatMessage
import com.example.utils.InputValidator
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
 * Feuille modale de dialogue avec l'assistant IA contextuel (« Demander à l'IA »)
 * reliée à l'épisode, sa transcription et ses visuels synchronisés.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EpisodeAiChatSheet(
    episode: Episode?,
    messages: List<AiChatMessage>,
    isLoading: Boolean,
    errorMessage: String?,
    onSendMessage: (String) -> Unit,
    onRetry: () -> Unit,
    onClearChat: () -> Unit,
    onDismiss: () -> Unit
) {
    if (episode == null) return

    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var inputText by remember { mutableStateOf("") }
    var inputError by remember { mutableStateOf<String?>(null) }
    val listState = rememberLazyListState()

    val suggestedQuestions = remember(episode.id) {
        when (episode.id) {
            1L -> listOf(
                "Explique-moi l'effet McGurk simplement",
                "Différence Système 1 et Système 2 ?",
                "Comment contrer le biais de confirmation ?"
            )
            2L -> listOf(
                "Qu'est-ce que le Fond Diffus Cosmologique ?",
                "Pourquoi l'inflation cosmique est-elle importante ?",
                "Que découvre James Webb ?"
            )
            3L -> listOf(
                "Que signifie l'Eudaimonia d'Aristote ?",
                "Résume la citadelle intérieure stoïcienne",
                "Quel est le paradoxe hédoniste ?"
            )
            4L -> listOf(
                "Comment Ératosthène a mesuré la Terre ?",
                "À quoi servaient les Pinakes ?",
                "Qui était Hypatie d'Alexandrie ?"
            )
            else -> listOf(
                "Résume les idées clés de cet épisode",
                "Explique ce sujet simplement"
            )
        }
    }

    LaunchedEffect(messages.size, messages.lastOrNull()?.text?.length) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.lastIndex)
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = DiscoverSurface,
        contentColor = DiscoverTextPrimary,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 240.dp, max = 600.dp)
                .navigationBarsPadding()
                .imePadding()
                .padding(horizontal = 18.dp)
                .padding(bottom = 14.dp)
                .testTag("episode_ai_chat_sheet")
        ) {
            // En-tête du mini-chat IA
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(DiscoverLavenderContainer)
                            .border(1.dp, DiscoverLavender.copy(alpha = 0.5f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.AutoAwesome,
                            contentDescription = "Assistant IA",
                            tint = DiscoverLavenderLight,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    Spacer(modifier = Modifier.width(12.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Demander à l'IA",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = DiscoverTextPrimary
                        )
                        Text(
                            text = episode.title,
                            style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
                            color = DiscoverLavenderLight,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (messages.isNotEmpty()) {
                        IconButton(
                            onClick = onClearChat,
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.DeleteSweep,
                                contentDescription = "Effacer la discussion",
                                tint = DiscoverTextMuted
                            )
                        }
                    }

                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Fermer le chat",
                            tint = DiscoverTextPrimary
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Suggestions rapides liées à l'épisode
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(vertical = 4.dp)
            ) {
                items(suggestedQuestions) { suggestion ->
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(16.dp))
                            .background(DiscoverSurfaceContainer)
                            .border(1.dp, DiscoverLavender.copy(alpha = 0.35f), RoundedCornerShape(16.dp))
                            .clickable(enabled = !isLoading) {
                                inputError = null
                                onSendMessage(suggestion)
                            }
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        Text(
                            text = suggestion,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium
                            ),
                            color = DiscoverLavenderLight
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Zone de conversation
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(vertical = 6.dp)
            ) {
                if (messages.isEmpty()) {
                    item {
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.dp, DiscoverBorder, RoundedCornerShape(16.dp)),
                            color = DiscoverSurfaceContainer,
                            shape = RoundedCornerShape(16.dp)
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Text(
                                    text = "Posez une question sur cet épisode",
                                    style = MaterialTheme.typography.titleSmall.copy(
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 14.sp
                                    ),
                                    color = DiscoverTextPrimary
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = "L'assistant s'appuie sur la narration, les notions scientifiques/historiques et les visuels documentés de « ${episode.title} » pour vous répondre simplement.",
                                    style = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.sp),
                                    color = DiscoverTextSecondary
                                )
                            }
                        }
                    }
                } else {
                    items(messages, key = { it.id }) { msg ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = if (msg.isUser) Arrangement.End else Arrangement.Start
                        ) {
                            Surface(
                                modifier = Modifier
                                    .widthIn(max = 310.dp)
                                    .border(
                                        1.dp,
                                        if (msg.isUser) DiscoverLavender.copy(alpha = 0.45f) else DiscoverBorder,
                                        RoundedCornerShape(16.dp)
                                    ),
                                color = if (msg.isUser) DiscoverLavenderContainer else DiscoverSurfaceContainer,
                                shape = RoundedCornerShape(16.dp)
                            ) {
                                Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                                    if (msg.text.isNotEmpty()) {
                                        Text(
                                            text = msg.text,
                                            style = MaterialTheme.typography.bodyMedium.copy(
                                                fontSize = 14.sp,
                                                lineHeight = 20.sp
                                            ),
                                            color = DiscoverTextPrimary
                                        )
                                    }
                                    if (msg.isStreaming) {
                                        if (msg.text.isNotEmpty()) {
                                            Spacer(modifier = Modifier.height(6.dp))
                                        }
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            CircularProgressIndicator(
                                                color = DiscoverLavender,
                                                strokeWidth = 2.dp,
                                                modifier = Modifier.size(14.dp)
                                            )
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text(
                                                text = if (msg.text.isEmpty()) "Réflexion en cours..." else "Rédaction en cours...",
                                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 12.sp),
                                                color = DiscoverLavenderLight
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (!errorMessage.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(6.dp))
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.55f), RoundedCornerShape(14.dp)),
                    color = DiscoverSurfaceContainer,
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = errorMessage,
                            style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
                            color = DiscoverTextPrimary,
                            modifier = Modifier.weight(1f)
                        )
                        TextButton(onClick = onRetry) {
                            Icon(
                                imageVector = Icons.Default.Refresh,
                                contentDescription = null,
                                tint = DiscoverLavender,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Réessayer", color = DiscoverLavender)
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Champ de saisie avec validation clavier (ImeAction.Send)
            val submitMessage = {
                if (!isLoading) {
                    val validation = InputValidator.validateChatQuestion(inputText)
                    if (validation != null) {
                        inputError = validation
                    } else {
                        val q = inputText.trim()
                        inputError = null
                        inputText = ""
                        onSendMessage(q)
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = inputText,
                    onValueChange = {
                        inputText = it
                        inputError = null
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("ai_chat_input"),
                    isError = inputError != null,
                    supportingText = if (inputError != null) {
                        {
                            Text(
                                text = inputError!!,
                                color = MaterialTheme.colorScheme.error,
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    } else null,
                    placeholder = {
                        Text(
                            text = "Ex. : Explique ce concept simplement...",
                            style = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.sp),
                            color = DiscoverTextMuted
                        )
                    },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                    keyboardActions = KeyboardActions(onSend = { submitMessage() }),
                    shape = RoundedCornerShape(18.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = DiscoverSurfaceContainer,
                        unfocusedContainerColor = DiscoverSurfaceContainer,
                        focusedBorderColor = DiscoverLavender,
                        unfocusedBorderColor = DiscoverBorder,
                        errorBorderColor = MaterialTheme.colorScheme.error,
                        focusedTextColor = DiscoverTextPrimary,
                        unfocusedTextColor = DiscoverTextPrimary
                    )
                )

                Spacer(modifier = Modifier.width(8.dp))

                IconButton(
                    onClick = submitMessage,
                    enabled = inputText.isNotBlank() && !isLoading,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(
                            if (inputText.isNotBlank() && !isLoading) DiscoverLavender
                            else DiscoverSurfaceContainer
                        )
                        .testTag("ai_chat_send_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Send,
                        contentDescription = "Envoyer la question",
                        tint = if (inputText.isNotBlank() && !isLoading) DiscoverBackground else DiscoverTextMuted,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}
