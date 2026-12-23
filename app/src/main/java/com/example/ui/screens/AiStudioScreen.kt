package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Send
import androidx.compose.material.icons.outlined.AttachFile
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DeleteSweep
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.core.data.AiMode
import com.example.core.data.DocumentRecord
import com.example.core.i18n.AppLanguage
import com.example.core.i18n.LocalAppStrings
import com.example.core.ui.StatusPill
import com.example.core.ui.WorkTilCard
import com.example.ui.AiUiState
import com.example.ui.WorkTilViewModel

@Composable
fun AiStudioScreen(
    documents: List<DocumentRecord>,
    viewModel: WorkTilViewModel
) {
    val s = LocalAppStrings.current
    val clipboard = LocalClipboardManager.current
    val messages by viewModel.aiMessages.collectAsStateWithLifecycle()
    val aiState by viewModel.aiState.collectAsStateWithLifecycle()
    val attachedName by viewModel.aiAttachedName.collectAsStateWithLifecycle()
    val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()

    var mode by remember { mutableStateOf(AiMode.SUMMARY) }
    var prompt by remember { mutableStateOf("") }
    var targetLang by remember { mutableStateOf("English") }
    var showDocPicker by remember { mutableStateOf(false) }

    val listState = rememberLazyListState()
    LaunchedEffect(messages.size, aiState) {
        val lastIdx = when (aiState) {
            AiUiState.Idle -> messages.size - 1
            else -> messages.size
        }
        if (lastIdx >= 0) {
            listState.animateScrollToItem(lastIdx)
        }
    }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp)
        ) {
            // Header artwork card
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp)
                    .height(112.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(Color(0xFF0C1E38))
            ) {
                Image(
                    painter = painterResource(R.drawable.img_ai_assistant_1797994444604),
                    contentDescription = s.aiBannerTitle,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.horizontalGradient(
                                listOf(Color(0xDE0B1D36), Color(0x880B1D36), Color(0x220B1D36))
                            )
                        )
                )
                Row(
                    modifier = Modifier.fillMaxSize().padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        StatusPill(label = "Cloud AI · Gemini", color = Color(0xFF93C5FD))
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(s.aiBannerTitle, style = MaterialTheme.typography.titleLarge, color = Color.White)
                        Text(
                            s.aiBannerDesc,
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFFD6E4F7),
                            maxLines = 1
                        )
                    }
                    if (messages.isNotEmpty()) {
                        IconButton(onClick = { viewModel.clearAiHistory() }) {
                            Icon(Icons.Outlined.DeleteSweep, contentDescription = s.clear, tint = Color.White)
                        }
                    }
                }
            }

            // Mode Chips
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = mode == AiMode.SUMMARY,
                    onClick = { mode = AiMode.SUMMARY },
                    label = { Text(s.aiModeSummary) },
                    modifier = Modifier.testTag("ai_mode_summary")
                )
                FilterChip(
                    selected = mode == AiMode.CHAT,
                    onClick = { mode = AiMode.CHAT },
                    label = { Text(s.aiModeChat) },
                    modifier = Modifier.testTag("ai_mode_chat")
                )
                FilterChip(
                    selected = mode == AiMode.TRANSLATE,
                    onClick = { mode = AiMode.TRANSLATE },
                    label = { Text(s.aiModeTranslate) },
                    modifier = Modifier.testTag("ai_mode_translate")
                )
                FilterChip(
                    selected = mode == AiMode.PROOFREAD,
                    onClick = { mode = AiMode.PROOFREAD },
                    label = { Text(s.aiModeProofread) },
                    modifier = Modifier.testTag("ai_mode_proofread")
                )
            }

            if (mode == AiMode.TRANSLATE) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(if (s.lang == AppLanguage.ID) "Ke:" else "To:", style = MaterialTheme.typography.labelSmall)
                    listOf("English", "Bahasa Indonesia", "Japanese", "Arabic", "Mandarin").forEach { lang ->
                        FilterChip(
                            selected = targetLang == lang,
                            onClick = { targetLang = lang },
                            label = { Text(lang) }
                        )
                    }
                }
            }

            // Messages Stream
            LazyColumn(
                state = listState,
                modifier = Modifier.weight(1f).fillMaxWidth(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (messages.isEmpty() && aiState is AiUiState.Idle) {
                    item {
                        WorkTilCard {
                            Text(
                                text = s.aiNoContextHint,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            val quickSamples = if (s.lang == AppLanguage.ID) {
                                listOf(
                                    "Perbaiki tata bahasa email penawaran kerja sama ini",
                                    "Ringkas poin utama kontrak & tenggat waktu",
                                    "Apa risiko utama dalam dokumen ini?"
                                )
                            } else {
                                listOf(
                                    "Proofread this partnership email draft",
                                    "Summarize key points & deadlines",
                                    "What are the main risks in this document?"
                                )
                            }
                            quickSamples.forEach { sample ->
                                Surface(
                                    onClick = { prompt = sample },
                                    shape = RoundedCornerShape(10.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                                    modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp)
                                ) {
                                    Text(
                                        sample,
                                        modifier = Modifier.padding(10.dp),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }
                    }
                }

                items(messages, key = { it.id }) { msg ->
                    val isUser = msg.role == "user"
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start
                    ) {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = if (isUser) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
                            border = if (isUser) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.widthIn(max = 320.dp)
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                if (!msg.attachmentName.isNullOrBlank() && isUser) {
                                    Text(
                                        "📎 ${msg.attachmentName}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color(0xFFDCE8FA)
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                }
                                Text(
                                    text = msg.content,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = if (isUser) Color.White else MaterialTheme.colorScheme.onSurface
                                )
                                if (!isUser) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.End
                                    ) {
                                        IconButton(onClick = {
                                            clipboard.setText(AnnotatedString(msg.content))
                                            viewModel.emitMessage(s.copied)
                                        }) {
                                            Icon(
                                                Icons.Outlined.ContentCopy,
                                                contentDescription = s.copy,
                                                modifier = Modifier.size(16.dp),
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                when (val st = aiState) {
                    is AiUiState.Loading -> {
                        item {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(8.dp)) {
                                CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(s.processing, style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                    is AiUiState.Streaming -> {
                        item {
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.5f)),
                                modifier = Modifier.widthIn(max = 320.dp)
                            ) {
                                Text(
                                    text = st.partialText,
                                    style = MaterialTheme.typography.bodyMedium,
                                    modifier = Modifier.padding(12.dp)
                                )
                            }
                        }
                    }
                    is AiUiState.Error -> {
                        item {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.errorContainer,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Row(verticalAlignment = Alignment.Top) {
                                        Icon(
                                            Icons.Outlined.ErrorOutline,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.error,
                                            modifier = Modifier.padding(top = 2.dp)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = st.message,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onErrorContainer,
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.End
                                    ) {
                                        IconButton(onClick = {
                                            clipboard.setText(AnnotatedString(st.message))
                                            viewModel.emitMessage(s.copied)
                                        }) {
                                            Icon(
                                                Icons.Outlined.ContentCopy,
                                                contentDescription = s.copy,
                                                modifier = Modifier.size(16.dp),
                                                tint = MaterialTheme.colorScheme.onErrorContainer
                                            )
                                        }
                                        TextButton(onClick = {
                                            viewModel.retryLastAiPrompt()
                                        }) { Text(s.retry) }
                                    }
                                }
                            }
                        }
                    }
                    AiUiState.Idle -> Unit
                }
            }

            if (isBusy) {
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            }

            // Attachment badge + Input bar
            Surface(
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                    attachedName?.let { name ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .padding(bottom = 6.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f))
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Text("📎 $name", style = MaterialTheme.typography.labelSmall, modifier = Modifier.weight(1f))
                            IconButton(onClick = { viewModel.clearAiAttachment() }) {
                                Icon(Icons.Outlined.Close, contentDescription = "Remove attachment", modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        IconButton(onClick = { showDocPicker = true }, modifier = Modifier.testTag("ai_attach_btn")) {
                            Icon(Icons.Outlined.AttachFile, contentDescription = s.aiAttachDoc, tint = MaterialTheme.colorScheme.primary)
                        }
                        OutlinedTextField(
                            value = prompt,
                            onValueChange = { prompt = it },
                            placeholder = { Text(s.aiPlaceholder, maxLines = 1) },
                            maxLines = 3,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.weight(1f).testTag("ai_prompt_input")
                        )
                        IconButton(
                            onClick = {
                                val text = prompt
                                prompt = ""
                                viewModel.sendAiPrompt(mode, text, targetLang)
                            },
                            enabled = aiState !is AiUiState.Loading && aiState !is AiUiState.Streaming,
                            modifier = Modifier.testTag("ai_send_btn")
                        ) {
                            Icon(
                                Icons.AutoMirrored.Outlined.Send,
                                contentDescription = s.aiSend,
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }
        }
    }

    if (showDocPicker) {
        AlertDialog(
            onDismissRequest = { showDocPicker = false },
            title = { Text(s.aiAttachDoc) },
            text = {
                if (documents.isEmpty()) {
                    Text(s.emptyDocsTitle)
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        documents.take(8).forEach { doc ->
                            Text(
                                text = "${doc.docType.badge} · ${doc.name}",
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable {
                                        viewModel.attachDocumentForAi(doc)
                                        showDocPicker = false
                                    }
                                    .padding(10.dp),
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showDocPicker = false }) { Text(s.close) }
            }
        )
    }
}
