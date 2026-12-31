package com.example.ui.screens

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Send
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.DeleteSweep
import androidx.compose.material.icons.outlined.PrivacyTip
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.components.VaultCard
import com.example.ui.theme.GoldSoft
import com.example.ui.theme.Navy900
import com.example.ui.viewmodel.WealthUiState
import com.example.ui.viewmodel.WealthViewModel

@Composable
fun AiAssistantScreen(
    state: WealthUiState,
    viewModel: WealthViewModel,
    modifier: Modifier = Modifier
) {
    var promptText by remember { mutableStateOf("") }
    val suggestedPrompts = remember {
        listOf(
            "What is my current net worth?",
            "Which FDs are maturing soon?",
            "Which property appreciated the most?",
            "How much did I save this month?",
            "Summarize my total investments & P/L"
        )
    }

    if (!state.aiConsentAccepted) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .padding(20.dp),
            contentAlignment = Alignment.Center
        ) {
            VaultCard(modifier = Modifier.widthIn(max = 520.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Icon(Icons.Outlined.PrivacyTip, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Text("Privacy Consent Required", style = MaterialTheme.typography.titleLarge)
                    }
                    Text(
                        "When you ask a question, WealthVault sends a summarized, read-only snapshot of your recorded balances and dates to the AI service to generate an answer.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Text(
                        "• Never sent: passwords, login tokens, bank PINs, or private document files/URIs.\n• You can revoke this permission anytime in Vault → Security & Family.\n• Responses are informational summaries only, not financial advice.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Button(
                        onClick = { viewModel.setAiConsent(true) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("accept_ai_consent_button")
                    ) {
                        Text("I Understand — Enable Assistant")
                    }
                }
            }
        }
        return
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Disclaimer banner
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = GoldSoft,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(modifier = Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Outlined.AutoAwesome, contentDescription = null, tint = Navy900, modifier = Modifier.size(16.dp))
                    Text(
                        stringResource(R.string.ai_disclaimer),
                        style = MaterialTheme.typography.labelSmall,
                        color = Navy900
                    )
                }
                if (state.chatMessages.isNotEmpty()) {
                    IconButton(onClick = viewModel::clearAiChat) {
                        Icon(Icons.Outlined.DeleteSweep, contentDescription = "Clear conversation", tint = Navy900)
                    }
                }
            }
        }

        // Quick prompt chips
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            suggestedPrompts.forEach { q ->
                AssistChip(
                    onClick = {
                        if (!state.aiBusy) viewModel.askAiAssistant(q)
                    },
                    label = { Text(q, style = MaterialTheme.typography.labelSmall) }
                )
            }
        }

        // Messages list
        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (state.chatMessages.isEmpty()) {
                item {
                    VaultCard {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("Ask about your wealth", style = MaterialTheme.typography.titleMedium)
                            Text(
                                "Every response reads directly from your live WealthVault records in INR (₹) without inventing balances or market prices.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            } else {
                items(state.chatMessages, key = { it.id }) { msg ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = if (msg.fromUser) Arrangement.End else Arrangement.Start
                    ) {
                        Surface(
                            shape = RoundedCornerShape(
                                topStart = 16.dp,
                                topEnd = 16.dp,
                                bottomStart = if (msg.fromUser) 16.dp else 4.dp,
                                bottomEnd = if (msg.fromUser) 4.dp else 16.dp
                            ),
                            color = if (msg.fromUser) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
                            tonalElevation = if (msg.fromUser) 0.dp else 1.dp,
                            modifier = Modifier.widthIn(max = 560.dp)
                        ) {
                            Box(modifier = Modifier.padding(12.dp)) {
                                if (msg.streaming && msg.text.isBlank()) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                                        Text("Analyzing your snapshot...", style = MaterialTheme.typography.bodySmall)
                                    }
                                } else {
                                    Text(
                                        text = msg.text,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = if (msg.fromUser) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }
                }
            }

            state.aiError?.let { err ->
                item {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.errorContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = err,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }
            }
        }

        // Input bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = promptText,
                onValueChange = { promptText = it },
                placeholder = { Text("Ask about net worth, FDs, savings...") },
                singleLine = true,
                enabled = !state.aiBusy,
                keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
                    imeAction = androidx.compose.ui.text.input.ImeAction.Send
                ),
                keyboardActions = androidx.compose.foundation.text.KeyboardActions(
                    onSend = {
                        val q = promptText.trim()
                        if (q.isNotBlank() && !state.aiBusy) {
                            promptText = ""
                            viewModel.askAiAssistant(q)
                        }
                    }
                ),
                modifier = Modifier
                    .weight(1f)
                    .testTag("ai_prompt_input")
            )
            IconButton(
                onClick = {
                    val q = promptText.trim()
                    if (q.isNotBlank() && !state.aiBusy) {
                        promptText = ""
                        viewModel.askAiAssistant(q)
                    }
                },
                enabled = !state.aiBusy && promptText.isNotBlank(),
                modifier = Modifier.testTag("ai_send_button")
            ) {
                if (state.aiBusy) {
                    CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                } else {
                    Icon(Icons.AutoMirrored.Outlined.Send, contentDescription = "Send question", tint = MaterialTheme.colorScheme.primary)
                }
            }
        }
        Spacer(Modifier.size(2.dp))
    }
}
