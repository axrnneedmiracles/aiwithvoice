package com.runanywhere.kotlin_starter_example.services

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.ContentValues
import android.content.Intent
import android.provider.CalendarContract
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import android.util.Log
import androidx.core.app.NotificationCompat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.util.Calendar

class NotificationAnalyserService : NotificationListenerService() {

    private val scope = CoroutineScope(Dispatchers.IO)
    private val processedIds = mutableSetOf<String>()

    companion object {
        private const val TAG = "NotifAnalyser"
        val analysedNotifications = mutableListOf<AnalysedNotification>()

        private val SCAM_KEYWORDS = listOf(
            "congratulation", "you won", "gift card", "kyc urgent",
            "verify kyc", "click here to claim", "lottery", "prize money",
            "otp share", "account blocked", "urgent kyc", "free reward",
            "winner selected", "redeem now", "act now", "limited time offer",
            "send otp", "account will be", "suspended", "verify immediately",
            "claim your prize", "you have been selected", "lucky winner"
        )
        private val MEETING_KEYWORDS = listOf(
            "meeting", "scheduled", "appointment", "interview", "call at",
            "zoom", "google meet", "teams meeting", "calendar invite",
            "reminder:", "event:", "webinar", "conference", "standup",
            "sync at", "discussion at", "session at", "meet at"
        )
        private val BILL_KEYWORDS = listOf(
            "bill due", "payment due", "due date", "outstanding amount",
            "invoice", "subscription", "renew", "recharge", "electricity bill",
            "water bill", "credit card", "emi due", "pay now", "overdue",
            "minimum payment", "auto debit", "amount payable", "last date"
        )
        private val ORDER_KEYWORDS = listOf(
            "out for delivery", "arriving today", "delivered",
            "shipment", "order shipped", "package", "dispatch",
            "delivery boy", "will be delivered", "picked up",
            "on the way", "order placed", "expected delivery"
        )
    }

    override fun onListenerConnected() {
        super.onListenerConnected()
        Log.d(TAG, "✅ Listener connected")
    }

    override fun onNotificationPosted(sbn: StatusBarNotification) {
        val key = sbn.key
        if (processedIds.contains(key)) return
        processedIds.add(key)

        val appName = sbn.packageName ?: return
        if (appName == applicationContext.packageName) return
        if (appName == "android") return
        if (appName == "com.android.systemui") return
        if (appName == "com.android.settings") return

        val title = sbn.notification.extras.getString("android.title") ?: ""
        val text = sbn.notification.extras.getString("android.text") ?: ""
        if (title.isBlank() && text.isBlank()) return

        val fullText = "$title $text".lowercase()
        scope.launch { analyseNotification(appName, title, text, fullText) }
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification) {
        processedIds.remove(sbn.key)
    }

    private fun analyseNotification(
        appName: String, title: String, text: String, fullText: String
    ) {
        when {
            SCAM_KEYWORDS.any { fullText.contains(it) } -> {
                analysedNotifications.add(0, AnalysedNotification(
                    appName, title,
                    "⚠️ Possible scam! Do not click links or share OTP.",
                    "SCAM", true, null, null
                ))
                showNotif(3001, "scam_alerts", "Scam Alerts",
                    "⚠️ SCAM ALERT — Do Not Respond!",
                    "\"$title\" looks like a scam!",
                    NotificationManager.IMPORTANCE_HIGH)
            }
            MEETING_KEYWORDS.any { fullText.contains(it) } -> {
                val info = extractMeetingInfo(title, text)
                analysedNotifications.add(0, AnalysedNotification(
                    appName, title, info.summary, "MEETING", false, null, info
                ))
                addToCalendar(title, text, info)
                showNotif(3002, "meetings", "Meetings",
                    "📅 Meeting Added to Calendar", info.summary,
                    NotificationManager.IMPORTANCE_DEFAULT)
            }
            BILL_KEYWORDS.any { fullText.contains(it) } -> {
                val billInfo = extractBillInfo(title, text)
                analysedNotifications.add(0, AnalysedNotification(
                    appName, title, billInfo, "BILL", false, null, null
                ))
                showNotif(3003, "bills", "Bill Reminders",
                    "💰 Bill Due: $title", billInfo,
                    NotificationManager.IMPORTANCE_DEFAULT)
            }
            ORDER_KEYWORDS.any { fullText.contains(it) } -> {
                analysedNotifications.add(0, AnalysedNotification(
                    appName, title, text, "ORDER", true, null, null
                ))
                showNotif(3004, "orders", "Orders",
                    "📦 Order Update!", text,
                    NotificationManager.IMPORTANCE_HIGH)
            }
            else -> {
                analysedNotifications.add(0, AnalysedNotification(
                    appName, title, text, "MESSAGE", false, null, null
                ))
            }
        }
    }

    private fun extractMeetingInfo(title: String, text: String): MeetingInfo {
        val fullText = "$title $text"
        val cal = Calendar.getInstance()

        val timePatterns = listOf(
            "(\\d{1,2}:\\d{2}\\s*[AaPp][Mm])".toRegex(),
            "(\\d{1,2}\\s*[AaPp][Mm])".toRegex(),
            "(\\d{2}:\\d{2})".toRegex(),
            "at\\s+(\\d{1,2})".toRegex()
        )
        var timeFound = false
        for (pattern in timePatterns) {
            val match = pattern.find(fullText) ?: continue
            try {
                val ts = match.groupValues[1].trim()
                val isPM = ts.lowercase().contains("pm")
                val isAM = ts.lowercase().contains("am")
                val digits = ts.replace(Regex("[^0-9:]"), "")
                val parts = digits.split(":")
                var hour = parts[0].toIntOrNull() ?: continue
                val min = if (parts.size > 1) parts[1].toIntOrNull() ?: 0 else 0
                if (isPM && hour < 12) hour += 12
                if (isAM && hour == 12) hour = 0
                if (hour in 0..23) {
                    cal.set(Calendar.HOUR_OF_DAY, hour)
                    cal.set(Calendar.MINUTE, min)
                    cal.set(Calendar.SECOND, 0)
                    timeFound = true; break
                }
            } catch (e: Exception) { continue }
        }
        if (!timeFound) cal.add(Calendar.HOUR, 1)

        val lower = fullText.lowercase()
        val monthMap = mapOf(
            "january" to 0, "february" to 1, "march" to 2, "april" to 3,
            "may" to 4, "june" to 5, "july" to 6, "august" to 7,
            "september" to 8, "october" to 9, "november" to 10, "december" to 11,
            "jan" to 0, "feb" to 1, "mar" to 2, "apr" to 3,
            "jun" to 5, "jul" to 6, "aug" to 7, "sep" to 8,
            "oct" to 9, "nov" to 10, "dec" to 11
        )
        when {
            lower.contains("today") -> {}
            lower.contains("tomorrow") -> cal.add(Calendar.DAY_OF_YEAR, 1)
            lower.contains("monday") -> setDay(cal, Calendar.MONDAY)
            lower.contains("tuesday") -> setDay(cal, Calendar.TUESDAY)
            lower.contains("wednesday") -> setDay(cal, Calendar.WEDNESDAY)
            lower.contains("thursday") -> setDay(cal, Calendar.THURSDAY)
            lower.contains("friday") -> setDay(cal, Calendar.FRIDAY)
            lower.contains("saturday") -> setDay(cal, Calendar.SATURDAY)
            lower.contains("sunday") -> setDay(cal, Calendar.SUNDAY)
            else -> {
                for ((mn, mv) in monthMap) {
                    if (lower.contains(mn)) {
                        val dp = "(\\d{1,2})\\s*$mn|$mn\\s*(\\d{1,2})".toRegex()
                        val dm = dp.find(lower)
                        if (dm != null) {
                            val day = dm.groupValues[1].toIntOrNull()
                                ?: dm.groupValues[2].toIntOrNull()
                            if (day != null && day in 1..31) {
                                cal.set(Calendar.MONTH, mv)
                                cal.set(Calendar.DAY_OF_MONTH, day)
                            }
                        }; break
                    }
                }
            }
        }
        return MeetingInfo(title, "📅 $title\n🕐 ${fmtDT(cal)}", cal.timeInMillis)
    }

    private fun setDay(cal: Calendar, day: Int) {
        val t = cal.get(Calendar.DAY_OF_WEEK)
        var d = day - t; if (d <= 0) d += 7
        cal.add(Calendar.DAY_OF_YEAR, d)
    }

    private fun fmtDT(cal: Calendar): String {
        val months = listOf("Jan","Feb","Mar","Apr","May","Jun","Jul","Aug","Sep","Oct","Nov","Dec")
        val h = cal.get(Calendar.HOUR_OF_DAY); val m = cal.get(Calendar.MINUTE)
        val ap = if (h >= 12) "PM" else "AM"
        val h12 = if (h > 12) h - 12 else if (h == 0) 12 else h
        return "${cal.get(Calendar.DAY_OF_MONTH)} ${months[cal.get(Calendar.MONTH)]} " +
                "${cal.get(Calendar.YEAR)} at $h12:${m.toString().padStart(2,'0')} $ap"
    }

    private fun extractBillInfo(title: String, text: String): String {
        val ft = "$title $text"
        val amt = "(Rs\\.?\\s*\\d+|₹\\s*\\d+|INR\\s*\\d+|\\d+\\.\\d{2})".toRegex().find(ft)?.value ?: ""
        val due = "(\\d{1,2}[/-]\\d{1,2}[/-]\\d{2,4}|\\d{1,2}\\s+(?:Jan|Feb|Mar|Apr|May|Jun|Jul|Aug|Sep|Oct|Nov|Dec)\\w*)".toRegex().find(ft)?.value ?: ""
        return buildString {
            append(text)
            if (amt.isNotBlank()) append(" | Amount: $amt")
            if (due.isNotBlank()) append(" | Due: $due")
        }
    }

    private fun addToCalendar(title: String, desc: String, info: MeetingInfo) {
        try {
            val values = ContentValues().apply {
                put(CalendarContract.Events.TITLE, title)
                put(CalendarContract.Events.DESCRIPTION, desc)
                put(CalendarContract.Events.DTSTART, info.timeMillis)
                put(CalendarContract.Events.DTEND, info.timeMillis + 3_600_000L)
                put(CalendarContract.Events.EVENT_TIMEZONE, "Asia/Kolkata")
                put(CalendarContract.Events.CALENDAR_ID, 1L)
                put(CalendarContract.Events.HAS_ALARM, 1)
            }
            val uri = contentResolver.insert(CalendarContract.Events.CONTENT_URI, values)
            if (uri != null) {
                val eid = uri.lastPathSegment?.toLongOrNull()
                if (eid != null) {
                    contentResolver.insert(CalendarContract.Reminders.CONTENT_URI,
                        ContentValues().apply {
                            put(CalendarContract.Reminders.EVENT_ID, eid)
                            put(CalendarContract.Reminders.METHOD, CalendarContract.Reminders.METHOD_ALERT)
                            put(CalendarContract.Reminders.MINUTES, 30)
                        })
                }
                Log.d(TAG, "✅ Calendar event added")
            } else openCalUI(title, desc, info)
        } catch (e: Exception) {
            Log.e(TAG, "Calendar error: ${e.message}")
            openCalUI(title, desc, info)
        }
    }

    private fun openCalUI(title: String, desc: String, info: MeetingInfo) {
        try {
            val intent = Intent(Intent.ACTION_INSERT).apply {
                data = CalendarContract.Events.CONTENT_URI
                putExtra(CalendarContract.Events.TITLE, title)
                putExtra(CalendarContract.Events.DESCRIPTION, desc)
                putExtra(CalendarContract.Events.EVENT_TIMEZONE, "Asia/Kolkata")
                putExtra(CalendarContract.EXTRA_EVENT_BEGIN_TIME, info.timeMillis)
                putExtra(CalendarContract.EXTRA_EVENT_END_TIME, info.timeMillis + 3_600_000L)
                setPackage("com.google.android.calendar")
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
            if (intent.resolveActivity(packageManager) != null) startActivity(intent)
            else startActivity(intent.apply { setPackage(null) })
        } catch (e: Exception) { Log.e(TAG, "Cal UI error: ${e.message}") }
    }

    private fun showNotif(id: Int, chId: String, chName: String,
                          title: String, text: String, importance: Int) {
        val nm = getSystemService(NOTIFICATION_SERVICE) as NotificationManager
        nm.createNotificationChannel(NotificationChannel(chId, chName, importance))
        nm.notify(id, NotificationCompat.Builder(this, chId)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle(title).setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true).build())
    }
}

data class AnalysedNotification(
    val appName: String, val title: String, val summary: String,
    val category: String, val isUrgent: Boolean,
    val suggestedReply: String?, val extraData: Any?
)

data class MeetingInfo(
    val title: String, val summary: String, val timeMillis: Long
)