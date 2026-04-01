package com.runanywhere.kotlin_starter_example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.runanywhere.kotlin_starter_example.services.MeetingInfo
import com.runanywhere.kotlin_starter_example.services.NotificationAnalyserService
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CalendarScreen(onNavigateBack: () -> Unit) {

    val meetings = remember {
        NotificationAnalyserService.analysedNotifications
            .filter { it.category == "MEETING" }
            .sortedBy { (it.extraData as? MeetingInfo)?.timeMillis ?: Long.MAX_VALUE }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("📅 My Calendar", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Back")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color(0xFF1565C0),
                    titleContentColor = Color.White,
                    navigationIconContentColor = Color.White
                )
            )
        }
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize()
            .background(Color(0xFFF5F5F5)).padding(padding)) {

            // Stats
            Row(modifier = Modifier.fillMaxWidth()
                .background(Color.White).padding(16.dp),
                horizontalArrangement = Arrangement.SpaceEvenly) {
                CalStat("Total", meetings.size.toString(), Color(0xFF1565C0))
                CalStat("Today", meetings.count {
                    isToday((it.extraData as? MeetingInfo)?.timeMillis)
                }.toString(), Color(0xFF2E7D32))
                CalStat("Upcoming", meetings.count {
                    isFuture((it.extraData as? MeetingInfo)?.timeMillis)
                }.toString(), Color(0xFFE65100))
            }

            HorizontalDivider()

            if (meetings.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("📅", fontSize = 48.sp)
                        Spacer(Modifier.height(16.dp))
                        Text("No meetings detected yet", fontSize = 18.sp,
                            fontWeight = FontWeight.Medium, color = Color.Gray)
                        Spacer(Modifier.height(8.dp))
                        Text("Meetings from notifications will appear here automatically",
                            fontSize = 13.sp, color = Color.LightGray, textAlign = TextAlign.Center,
                            modifier = Modifier.padding(horizontal = 32.dp))
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(meetings) { notif ->
                        val info = notif.extraData as? MeetingInfo
                        MeetingCard(
                            title = notif.title,
                            summary = notif.summary,
                            appName = notif.appName,
                            timeMillis = info?.timeMillis,
                            isToday = isToday(info?.timeMillis),
                            isPast = isPast(info?.timeMillis)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CalStat(label: String, value: String, color: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, fontSize = 24.sp, fontWeight = FontWeight.Bold, color = color)
        Text(label, fontSize = 12.sp, color = Color.Gray)
    }
}

@Composable
private fun MeetingCard(
    title: String, summary: String, appName: String,
    timeMillis: Long?, isToday: Boolean, isPast: Boolean
) {
    val bgColor = when { isToday -> Color(0xFFE3F2FD); isPast -> Color(0xFFF5F5F5); else -> Color.White }
    val borderColor = when { isToday -> Color(0xFF1565C0); isPast -> Color.LightGray; else -> Color(0xFF42A5F5) }

    Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = bgColor),
        elevation = CardDefaults.cardElevation(3.dp)) {
        Row(modifier = Modifier.fillMaxWidth()) {
            Box(modifier = Modifier.width(5.dp).fillMaxHeight().background(borderColor))
            Column(modifier = Modifier.fillMaxWidth().padding(14.dp)) {
                Row(modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically) {
                    Text(title, fontWeight = FontWeight.Bold, fontSize = 15.sp,
                        modifier = Modifier.weight(1f))
                    if (isToday) {
                        Box(modifier = Modifier.background(Color(0xFF1565C0),
                            RoundedCornerShape(4.dp)).padding(horizontal = 8.dp, vertical = 2.dp)) {
                            Text("TODAY", color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                    if (isPast) {
                        Box(modifier = Modifier.background(Color.Gray,
                            RoundedCornerShape(4.dp)).padding(horizontal = 8.dp, vertical = 2.dp)) {
                            Text("PAST", color = Color.White, fontSize = 10.sp)
                        }
                    }
                }
                Spacer(Modifier.height(6.dp))
                if (timeMillis != null) {
                    Text(fmtFullDT(timeMillis), fontSize = 13.sp,
                        color = if (isToday) Color(0xFF1565C0) else Color.DarkGray,
                        fontWeight = if (isToday) FontWeight.Medium else FontWeight.Normal)
                }
                Spacer(Modifier.height(4.dp))
                Text(appName.removePrefix("com.").split(".").first().replaceFirstChar { it.uppercase() },
                    fontSize = 11.sp, color = Color.Gray)
            }
        }
    }
}

private fun fmtFullDT(millis: Long): String =
    SimpleDateFormat("EEE, dd MMM yyyy 'at' hh:mm a", Locale.getDefault()).format(Date(millis))

private fun isToday(millis: Long?): Boolean {
    if (millis == null) return false
    val c1 = Calendar.getInstance().apply { timeInMillis = millis }
    val c2 = Calendar.getInstance()
    return c1.get(Calendar.YEAR) == c2.get(Calendar.YEAR) &&
            c1.get(Calendar.DAY_OF_YEAR) == c2.get(Calendar.DAY_OF_YEAR)
}

private fun isFuture(millis: Long?): Boolean = millis != null && millis > System.currentTimeMillis()
private fun isPast(millis: Long?): Boolean = millis != null && millis < System.currentTimeMillis() && !isToday(millis)