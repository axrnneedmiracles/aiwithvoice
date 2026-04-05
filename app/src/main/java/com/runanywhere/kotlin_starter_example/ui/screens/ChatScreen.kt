package com.runanywhere.kotlin_starter_example.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.SmartToy
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.runanywhere.kotlin_starter_example.services.AppAutomationService
import com.runanywhere.kotlin_starter_example.services.ModelService
import com.runanywhere.kotlin_starter_example.ui.components.ModelLoaderWidget
import com.runanywhere.kotlin_starter_example.ui.theme.*
import com.runanywhere.sdk.public.RunAnywhere
import com.runanywhere.sdk.public.extensions.chat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout

// ── System prompt for better AI responses ──
private const val SYSTEM_PROMPT = """You are a helpful mobile AI assistant running on-device via RunAnywhere SDK.
Keep responses SHORT (1-3 sentences max).
Be direct, friendly, and practical.
If asked to open an app or do a task, say you'll try.
If you don't know something, say so briefly."""

data class ChatMessage(
    val text: String,
    val isUser: Boolean,
    val timestamp: Long = System.currentTimeMillis()
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatScreen(
    onNavigateBack: () -> Unit,
    modelService: ModelService = viewModel(),
    modifier: Modifier = Modifier
) {
    // Conversation memory — last 5 exchanges
    val conversationHistory = remember { mutableListOf<Pair<String, String>>() }

    var messages by remember {
        mutableStateOf(
            listOf(
                ChatMessage(
                    "Hi! I'm your AI assistant powered by RunAnywhere — running 100% on your device. How can I help?",
                    isUser = false
                )
            )
        )
    }
    var inputText by remember { mutableStateOf("") }
    var isGenerating by remember { mutableStateOf(false) }

    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()

    // ── Build context prompt with history ──
    fun buildPrompt(userMessage: String): String {
        val historyStr = if (conversationHistory.isEmpty()) ""
        else conversationHistory.takeLast(5).joinToString("\n") { (u, a) ->
            "User: $u\nAssistant: $a"
        }
        return buildString {
            append(SYSTEM_PROMPT)
            append("\n\n")
            if (historyStr.isNotBlank()) {
                append("Previous conversation:\n")
                append(historyStr)
                append("\n\n")
            }
            append("User: $userMessage\nAssistant:")
        }
    }

    // ── Send message ──
    fun sendMessage() {
        val userMessage = inputText.trim()
        if (userMessage.isBlank() || isGenerating) return

        // Check if model is ready BEFORE doing anything
        if (!modelService.isLLMLoaded) {
            messages = messages + ChatMessage(
                "⚠️ Model is not loaded yet. Please wait for download to complete.",
                isUser = false
            )
            return
        }

        inputText = ""
        isGenerating = true
        messages = messages + ChatMessage(userMessage, isUser = true)

        scope.launch {
            listState.animateScrollToItem(messages.size)

            val response = withContext(Dispatchers.IO) {
                try {
                    val prompt = buildPrompt(userMessage)
                    android.util.Log.d("ChatScreen", "Sending to LLM: ${userMessage.take(50)}")
                    withTimeout(30_000L) {  // increased to 30 seconds
                        RunAnywhere.chat(prompt)
                    }
                } catch (e: TimeoutCancellationException) {
                    android.util.Log.e("ChatScreen", "LLM timeout")
                    "Sorry, I took too long. Try a shorter question."
                } catch (e: Exception) {
                    android.util.Log.e("ChatScreen", "LLM error: ${e.message}")
                    "Error: ${e.message?.take(100) ?: "Unknown error"}"
                }
            }

            conversationHistory.add(Pair(userMessage, response))
            messages = messages + ChatMessage(response, isUser = false)
            isGenerating = false
            listState.animateScrollToItem(messages.size)
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("AI Chat")
                        Text(
                            if (modelService.isLLMLoaded) "🟢 Model ready"
                            else if (modelService.isLLMDownloading) "⬇️ Downloading ${(modelService.llmDownloadProgress * 100).toInt()}%"
                            else if (modelService.isLLMLoading) "⚙️ Loading..."
                            else "🔴 Model not loaded",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (modelService.isLLMLoaded) Color(0xFF4CAF50) else Color(0xFFFF9800)
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Back")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = PrimaryDark)
            )
        },
        containerColor = PrimaryDark
    ) { padding ->
        Column(
            modifier = modifier.fillMaxSize().padding(padding)
        ) {
            // ── Model loader (shown if not loaded) ──
            if (!modelService.isLLMLoaded) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(16.dp)
                ) {
                    ModelLoaderWidget(
                        modelName = "SmolLM2 360M Q4 (Fast AI)",
                        isDownloading = modelService.isLLMDownloading,
                        isLoading = modelService.isLLMLoading,
                        isLoaded = modelService.isLLMLoaded,
                        downloadProgress = modelService.llmDownloadProgress,
                        onLoadClick = { modelService.downloadAndLoadLLM() }
                    )
                    modelService.errorMessage?.let { error ->
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = error,
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(horizontal = 4.dp)
                        )
                    }
                }
            }

            // ── Message list ──
            LazyColumn(
                state = listState,
                modifier = Modifier.weight(1f).fillMaxWidth().padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                contentPadding = PaddingValues(vertical = 16.dp)
            ) {
                items(messages) { message ->
                    ChatBubble(message)
                }

                // Thinking indicator
                if (isGenerating) {
                    item {
                        Row(
                            horizontalArrangement = Arrangement.Start,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Rounded.SmartToy, null,
                                tint = AccentCyan, modifier = Modifier.size(32.dp))
                            Spacer(Modifier.width(8.dp))
                            Card(
                                shape = RoundedCornerShape(4.dp, 16.dp, 16.dp, 16.dp),
                                colors = CardDefaults.cardColors(containerColor = SurfaceCard)
                            ) {
                                Row(modifier = Modifier.padding(16.dp, 12.dp)) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(16.dp),
                                        color = AccentCyan,
                                        strokeWidth = 2.dp
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text("Thinking...", color = TextMuted,
                                        style = MaterialTheme.typography.bodyMedium)
                                }
                            }
                        }
                    }
                }
            }

            // ── Input area ──
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = SurfaceCard.copy(alpha = 0.8f),
                shadowElevation = 8.dp
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    verticalAlignment = Alignment.Bottom
                ) {
                    TextField(
                        value = inputText,
                        onValueChange = { inputText = it },
                        modifier = Modifier.weight(1f),
                        placeholder = {
                            Text(
                                if (!modelService.isLLMLoaded) "Load model above first..."
                                else "Ask me anything...",
                                color = TextMuted
                            )
                        },
                        enabled = modelService.isLLMLoaded && !isGenerating,
                        colors = TextFieldDefaults.colors(
                            focusedContainerColor = PrimaryMid,
                            unfocusedContainerColor = PrimaryMid,
                            disabledContainerColor = PrimaryMid.copy(alpha = 0.5f),
                            focusedIndicatorColor = Color.Transparent,
                            unfocusedIndicatorColor = Color.Transparent,
                            disabledIndicatorColor = Color.Transparent
                        ),
                        shape = RoundedCornerShape(12.dp),
                        maxLines = 4
                    )

                    Spacer(Modifier.width(8.dp))

                    FloatingActionButton(
                        onClick = { sendMessage() },
                        containerColor = when {
                            isGenerating -> AccentViolet
                            !modelService.isLLMLoaded -> TextMuted
                            inputText.isBlank() -> TextMuted
                            else -> AccentCyan
                        }
                    ) {
                        if (isGenerating) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(24.dp),
                                color = Color.White,
                                strokeWidth = 2.dp
                            )
                        } else {
                            Icon(Icons.AutoMirrored.Rounded.Send, "Send", tint = Color.White)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ChatBubble(message: ChatMessage) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (message.isUser) Arrangement.End else Arrangement.Start
    ) {
        if (!message.isUser) {
            Icon(Icons.Rounded.SmartToy, null, tint = AccentCyan,
                modifier = Modifier.size(32.dp).padding(top = 4.dp))
            Spacer(Modifier.width(8.dp))
        }
        Card(
            modifier = Modifier.widthIn(max = 280.dp),
            shape = RoundedCornerShape(
                topStart = if (message.isUser) 16.dp else 4.dp,
                topEnd = if (message.isUser) 4.dp else 16.dp,
                bottomStart = 16.dp, bottomEnd = 16.dp
            ),
            colors = CardDefaults.cardColors(
                containerColor = if (message.isUser) AccentCyan else SurfaceCard
            )
        ) {
            Text(
                text = message.text,
                modifier = Modifier.padding(12.dp),
                style = MaterialTheme.typography.bodyMedium,
                color = if (message.isUser) Color.White else TextPrimary
            )
        }
        if (message.isUser) {
            Spacer(Modifier.width(8.dp))
            Icon(Icons.Rounded.Person, null, tint = AccentViolet,
                modifier = Modifier.size(32.dp).padding(top = 4.dp))
        }
    }
}