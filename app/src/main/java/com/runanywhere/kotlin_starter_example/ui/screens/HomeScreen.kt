package com.runanywhere.kotlin_starter_example.ui.screens
import androidx.compose.runtime.LaunchedEffect
import com.runanywhere.kotlin_starter_example.services.ModelService
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.runanywhere.kotlin_starter_example.ui.components.FeatureCard
import com.runanywhere.kotlin_starter_example.ui.theme.*

@Composable
fun HomeScreen(
    onNavigateToChat: () -> Unit,
    onNavigateToSTT: () -> Unit,
    onNavigateToTTS: () -> Unit,
    onNavigateToVoicePipeline: () -> Unit,
    onNavigateToToolCalling: () -> Unit,
    onNavigateToVision: () -> Unit,
    onNavigateToNotifications: () -> Unit,
    onNavigateToCalendar: () -> Unit,
    modelService: ModelService,
    modifier: Modifier = Modifier
) {LaunchedEffect(Unit) {
    modelService.downloadAndLoadLLM()
}
    Box(
        modifier = modifier.fillMaxSize().background(
            Brush.linearGradient(colors = listOf(PrimaryDark, Color(0xFF0F1629), PrimaryMid))
        )
    ) {
        Column(
            modifier = Modifier.fillMaxSize()
                .verticalScroll(rememberScrollState()).padding(24.dp)
        ) {
            Spacer(Modifier.height(20.dp))
            Header()
            Spacer(Modifier.height(32.dp))
            PrivacyInfoCard()
            Spacer(Modifier.height(12.dp))

            // AI Notification Centre
            BannerCard(
                emoji = "🧠",
                title = "AI Notification Centre",
                subtitle = "Scam alerts • Meetings • Orders • Bills",
                colors = listOf(Color(0xFF6200EE), Color(0xFF9C27B0)),
                onClick = onNavigateToNotifications
            )
            Spacer(Modifier.height(10.dp))

            // Calendar
            BannerCard(
                emoji = "📅",
                title = "My Calendar",
                subtitle = "Auto-detected meetings & events",
                colors = listOf(Color(0xFF1565C0), Color(0xFF1E88E5)),
                onClick = onNavigateToCalendar
            )
            Spacer(Modifier.height(24.dp))

            // Feature grid
            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                modifier = Modifier.height(700.dp)
            ) {
                item {
                    FeatureCard("Chat", "LLM Text Generation",
                        Icons.Rounded.Chat, listOf(AccentCyan, Color(0xFF0EA5E9)), onNavigateToChat)
                }
                item {
                    FeatureCard("Speech", "Speech to Text",
                        Icons.Rounded.Mic, listOf(AccentViolet, Color(0xFF7C3AED)), onNavigateToSTT)
                }
                item {
                    FeatureCard("Voice", "Text to Speech",
                        Icons.Rounded.VolumeUp, listOf(AccentPink, Color(0xFFDB2777)), onNavigateToTTS)
                }
                item {
                    FeatureCard("Pipeline", "Voice Agent",
                        Icons.Rounded.AutoAwesome, listOf(AccentGreen, Color(0xFF059669)), onNavigateToVoicePipeline)
                }
                item {
                    FeatureCard("Tools", "Function Calling",
                        Icons.Rounded.Build, listOf(AccentOrange, Color(0xFFEA580C)), onNavigateToToolCalling)
                }
                item {
                    FeatureCard("Vision", "Image Understanding",
                        Icons.Rounded.RemoveRedEye, listOf(AccentPink, Color(0xFFDB2777)), onNavigateToVision)
                }
            }

            Spacer(Modifier.height(32.dp))
            ModelInfoSection()
            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
private fun BannerCard(
    emoji: String, title: String, subtitle: String,
    colors: List<Color>, onClick: () -> Unit
) {
    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color.Transparent)
    ) {
        Box(
            modifier = Modifier.fillMaxWidth()
                .background(Brush.linearGradient(colors = colors))
                .padding(18.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier.size(44.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color.White.copy(alpha = 0.2f)),
                    contentAlignment = Alignment.Center
                ) { Text(emoji, fontSize = 22.sp) }
                Spacer(Modifier.width(14.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(title, style = MaterialTheme.typography.titleMedium,
                        color = Color.White, fontWeight = FontWeight.Bold)
                    Text(subtitle, style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.8f))
                }
                Icon(Icons.Rounded.ArrowForward, null, tint = Color.White)
            }
        }
    }
}

@Composable
private fun Header() {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier.size(56.dp).clip(RoundedCornerShape(16.dp))
                .background(Brush.linearGradient(listOf(AccentCyan, AccentViolet))),
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Rounded.Bolt, null, tint = Color.White, modifier = Modifier.size(32.dp))
        }
        Spacer(Modifier.width(16.dp))
        Column {
            Text("RunAnywhere", style = MaterialTheme.typography.headlineLarge, color = TextPrimary)
            Text("AI Notification Manager", style = MaterialTheme.typography.bodyMedium, color = AccentCyan)
        }
    }
}

@Composable
private fun PrivacyInfoCard() {
    Card(
        modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = SurfaceCard.copy(alpha = 0.6f))
    ) {
        Row(modifier = Modifier.fillMaxWidth().padding(20.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Rounded.PrivacyTip, null, tint = AccentCyan.copy(alpha = 0.8f), modifier = Modifier.size(28.dp))
            Spacer(Modifier.width(16.dp))
            Column {
                Text("Privacy-First On-Device AI", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                Spacer(Modifier.height(4.dp))
                Text("All AI runs locally on your device. No data ever leaves your phone.",
                    style = MaterialTheme.typography.bodySmall, color = TextMuted)
            }
        }
    }
}

@Composable
private fun ModelInfoSection() {
    Card(
        modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = SurfaceCard.copy(alpha = 0.5f))
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(20.dp)) {
            ModelRow(Icons.Rounded.Memory, "LLM", "SmolLM2 360M Q4 (Fast)")
            Spacer(Modifier.height(12.dp))
            ModelRow(Icons.Rounded.RemoveRedEye, "VLM", "SmolVLM 256M")
            Spacer(Modifier.height(12.dp))
            ModelRow(Icons.Rounded.Hearing, "STT", "Whisper Tiny")
            Spacer(Modifier.height(12.dp))
            ModelRow(Icons.Rounded.RecordVoiceOver, "TTS", "Piper Lessac")
        }
    }
}

@Composable
private fun ModelRow(icon: androidx.compose.ui.graphics.vector.ImageVector, title: String, value: String) {
    Row(modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, null, tint = TextMuted, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(12.dp))
            Text(title, style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
        }
        Text(value, style = MaterialTheme.typography.bodySmall, color = AccentCyan)
    }
}