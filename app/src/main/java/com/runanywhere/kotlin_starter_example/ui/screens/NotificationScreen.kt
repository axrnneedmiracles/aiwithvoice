package com.runanywhere.kotlin_starter_example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.runanywhere.kotlin_starter_example.services.AnalysedNotification
import com.runanywhere.kotlin_starter_example.services.NotificationAnalyserService

private val CATEGORIES = listOf("ALL", "SCAM", "MEETING", "ORDER", "BILL", "MESSAGE", "OTHER")

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NotificationScreen(onNavigateBack: () -> Unit) {

    var notifications by remember {
        mutableStateOf(NotificationAnalyserService.analysedNotifications.toList())
    }
    var selectedCategory by remember { mutableStateOf("ALL") }

    val filtered = remember(notifications, selectedCategory) {
        if (selectedCategory == "ALL") notifications
        else notifications.filter { it.category == selectedCategory }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("🧠 AI Notification Centre", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Back")
                    }
                },
                actions = {
                    IconButton(onClick = {
                        notifications = NotificationAnalyserService.analysedNotifications.toList()
                    }) {
                        Icon(Icons.Default.Refresh, "Refresh")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color(0xFF6200EE),
                    titleContentColor = Color.White,
                    navigationIconContentColor = Color.White,
                    actionIconContentColor = Color.White
                )
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier.fillMaxSize()
                .background(Color(0xFFF5F5F5)).padding(padding)
        ) {
            // Stats row
            StatsRow(notifications)

            // Filter chips
            LazyRow(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(CATEGORIES) { cat ->
                    FilterChip(
                        selected = selectedCategory == cat,
                        onClick = { selectedCategory = cat },
                        label = { Text("${catEmoji(cat)} $cat", fontSize = 12.sp) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = catColor(cat),
                            selectedLabelColor = Color.White
                        )
                    )
                }
            }

            HorizontalDivider()

            if (filtered.isEmpty()) {
                EmptyNotifState(selectedCategory)
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(filtered) { notif -> NotifCard(notif) }
                }
            }
        }
    }
}

@Composable
private fun StatsRow(notifications: List<AnalysedNotification>) {
    Row(
        modifier = Modifier.fillMaxWidth().background(Color.White).padding(12.dp),
        horizontalArrangement = Arrangement.SpaceEvenly
    ) {
        StatItem("⚠️", notifications.count { it.category == "SCAM" }, "Scams", Color(0xFFE53935))
        StatItem("📅", notifications.count { it.category == "MEETING" }, "Meetings", Color(0xFF1E88E5))
        StatItem("📦", notifications.count { it.category == "ORDER" }, "Orders", Color(0xFF43A047))
        StatItem("💰", notifications.count { it.category == "BILL" }, "Bills", Color(0xFFFB8C00))
        StatItem("🔔", notifications.size, "Total", Color(0xFF6200EE))
    }
}

@Composable
private fun StatItem(emoji: String, count: Int, label: String, color: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(emoji, fontSize = 18.sp)
        Text(count.toString(), fontWeight = FontWeight.Bold, fontSize = 18.sp, color = color)
        Text(label, fontSize = 10.sp, color = Color.Gray)
    }
}

@Composable
private fun NotifCard(notif: AnalysedNotification) {
    val bgColor = catColor(notif.category).copy(alpha = 0.08f)
    val borderColor = catColor(notif.category)

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(3.dp)
    ) {
        Row(modifier = Modifier.fillMaxWidth()) {
            Box(modifier = Modifier.width(5.dp).fillMaxHeight().background(borderColor))
            Column(modifier = Modifier.fillMaxWidth().background(bgColor).padding(12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                    Text(catEmoji(notif.category), fontSize = 20.sp)
                    Spacer(Modifier.width(8.dp))
                    Text(notif.title, fontWeight = FontWeight.Bold, fontSize = 15.sp,
                        maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                    if (notif.isUrgent) {
                        Spacer(Modifier.width(6.dp))
                        Box(modifier = Modifier.clip(RoundedCornerShape(4.dp))
                            .background(Color(0xFFE53935)).padding(horizontal = 6.dp, vertical = 2.dp)) {
                            Text("URGENT", color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
                Spacer(Modifier.height(6.dp))
                Text(notif.summary, fontSize = 13.sp, color = Color.DarkGray,
                    maxLines = 3, overflow = TextOverflow.Ellipsis)
                Spacer(Modifier.height(6.dp))
                Row(modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text(notif.appName.removePrefix("com.").split(".").first().replaceFirstChar { it.uppercase() },
                        fontSize = 11.sp, color = Color.Gray)
                    Box(modifier = Modifier.clip(RoundedCornerShape(20.dp))
                        .background(catColor(notif.category)).padding(horizontal = 8.dp, vertical = 3.dp)) {
                        Text(notif.category, color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Medium)
                    }
                }
                if (!notif.suggestedReply.isNullOrBlank()) {
                    Spacer(Modifier.height(8.dp))
                    HorizontalDivider()
                    Spacer(Modifier.height(6.dp))
                    Text("💬 Suggested: ${notif.suggestedReply}", fontSize = 12.sp,
                        color = Color(0xFF6200EE))
                }
            }
        }
    }
}

@Composable
private fun EmptyNotifState(category: String) {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text("🔕", fontSize = 48.sp)
            Spacer(Modifier.height(16.dp))
            Text(if (category == "ALL") "No notifications analysed yet" else "No $category notifications",
                fontSize = 18.sp, fontWeight = FontWeight.Medium, color = Color.Gray)
            Spacer(Modifier.height(8.dp))
            Text(
                if (category == "ALL") "Enable notification access in\nSettings → Notification Access"
                else "Switch to ALL to see everything",
                fontSize = 13.sp, color = Color.LightGray, textAlign = TextAlign.Center
            )
        }
    }
}

private fun catEmoji(cat: String) = when(cat) {
    "SCAM" -> "⚠️"; "MEETING" -> "📅"; "ORDER" -> "📦"
    "BILL" -> "💰"; "MESSAGE" -> "💬"; "ALL" -> "📋"; else -> "🔔"
}

private fun catColor(cat: String) = when(cat) {
    "SCAM" -> Color(0xFFE53935); "MEETING" -> Color(0xFF1E88E5)
    "ORDER" -> Color(0xFF43A047); "BILL" -> Color(0xFFFB8C00)
    "MESSAGE" -> Color(0xFF8E24AA); "ALL" -> Color(0xFF6200EE); else -> Color(0xFF757575)
}