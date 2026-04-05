package com.runanywhere.kotlin_starter_example.services

import android.content.ContentUris
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.provider.MediaStore
import android.provider.Settings
import android.util.Log
import android.widget.Toast

object AppAutomationService {

    private const val TAG = "AppAutomation"
    private const val MY_PLAYLIST_ID = "PLGWrZycz_IuF4Bf2v5uG1QjI3DsVM62Bb"

    private val MY_CONTACTS = mapOf(
        "piyush" to "919634867544",
        "mummy" to "919555207580",
        "mom"    to "919555207580",
        "sujal"  to "918700504557"
    )

    fun handleCommand(context: Context, command: String): String {
        val lower = command.lowercase().trim()
        return when {
            lower.contains("what is ai") ||
                    lower.contains("what is artificial intelligence") ->
                "AI = Artificial Intelligence. Machines that can learn, reason and solve problems like humans."
            lower.contains("full form of ai") ->
                "AI = Artificial Intelligence."
            lower.contains("what is ml") || lower.contains("machine learning") ->
                "ML = Machine Learning. Computers learn patterns from data automatically."
            lower.contains("what is runanywhere") ->
                "RunAnywhere is an on-device AI SDK. It runs LLM, STT and TTS models locally — no internet needed."
            lower.contains("what time") || lower.contains("current time") -> {
                val now = java.util.Calendar.getInstance()
                val h = now.get(java.util.Calendar.HOUR_OF_DAY)
                val m = now.get(java.util.Calendar.MINUTE)
                val ap = if (h >= 12) "PM" else "AM"
                val h12 = if (h > 12) h - 12 else if (h == 0) 12 else h
                "Current time: $h12:${m.toString().padStart(2,'0')} $ap"
            }
            lower.contains("what date") || lower.contains("today date") ||
                    lower.contains("what is today") -> {
                val cal = java.util.Calendar.getInstance()
                val months = listOf("Jan","Feb","Mar","Apr","May","Jun","Jul","Aug","Sep","Oct","Nov","Dec")
                "Today: ${cal.get(java.util.Calendar.DAY_OF_MONTH)} " +
                        "${months[cal.get(java.util.Calendar.MONTH)]} ${cal.get(java.util.Calendar.YEAR)}"
            }
            lower.contains("what day") -> {
                val days = listOf("Sunday","Monday","Tuesday","Wednesday","Thursday","Friday","Saturday")
                "Today is ${days[java.util.Calendar.getInstance().get(java.util.Calendar.DAY_OF_WEEK) - 1]}"
            }
            (lower.contains("send") || lower.contains("share")) &&
                    (lower.contains("photo") || lower.contains("pic") || lower.contains("image")) -> {
                val contact = extractContact(lower)
                sendLatestPhoto(context, contact)
                if (contact.isNotBlank()) "Sending photo to $contact on WhatsApp..."
                else "Opening share for latest photo..."
            }
            (lower.contains("take") || lower.contains("click") || lower.contains("capture")) &&
                    (lower.contains("photo") || lower.contains("pic") || lower.contains("selfie")) -> {
                openCameraWithCountdown(context); "Camera opening! 5 second countdown..."
            }
            lower.contains("playlist") || lower.contains("to go song") ||
                    lower.contains("fav playlist") || lower.contains("my playlist") ||
                    lower.contains("favourite song") -> {
                openMyPlaylist(context); "Opening your playlist on YouTube..."
            }
            lower.contains("whatsapp") -> {
                val contact = extractContact(lower)
                if (contact.isNotBlank()) {
                    openWhatsAppContact(context, contact)
                    "Opening WhatsApp chat with $contact..."
                } else { launchPkg(context, "com.whatsapp"); "Opening WhatsApp..." }
            }
            lower.contains("navigate") || lower.contains("direction") ||
                    lower.contains("take me to") || lower.contains("maps") -> {
                val dest = lower.replace("navigate to","").replace("directions to","")
                    .replace("take me to","").replace("maps","").trim()
                openMaps(context, dest)
                if (dest.isNotBlank()) "Navigating to $dest..." else "Opening Maps..."
            }
            lower.contains("youtube") -> { openYouTube(context); "Opening YouTube..." }
            lower.contains("camera") -> { openCamera(context); "Opening camera..." }
            lower.contains("instagram") -> { launchPkg(context,"com.instagram.android"); "Opening Instagram..." }
            lower.contains("spotify") -> { launchPkg(context,"com.spotify.music"); "Opening Spotify..." }
            lower.contains("settings") -> {
                context.startActivity(Intent(Settings.ACTION_SETTINGS).apply { flags = Intent.FLAG_ACTIVITY_NEW_TASK })
                "Opening Settings..."
            }
            lower.contains("search") || lower.contains("google") -> {
                val q = lower.replace("search for","").replace("search","").replace("google","").trim()
                openBrowser(context, q)
                if (q.isNotBlank()) "Searching: $q..." else "Opening browser..."
            }
            lower.contains("gpay") || lower.contains("google pay") -> {
                launchPkg(context,"com.google.android.apps.nbu.paisa.user"); "Opening Google Pay..."
            }
            lower.contains("phonepe") -> { launchPkg(context,"com.phonepe.app"); "Opening PhonePe..." }
            lower.contains("paytm") -> { launchPkg(context,"net.one97.paytm"); "Opening Paytm..." }
            lower.contains("swiggy") -> { launchPkg(context,"in.swiggy.android"); "Opening Swiggy..." }
            lower.contains("zomato") -> { launchPkg(context,"com.application.zomato"); "Opening Zomato..." }
            lower.contains("amazon") -> { launchPkg(context,"in.amazon.mShop.android.shopping"); "Opening Amazon..." }
            lower.contains("flipkart") -> { launchPkg(context,"com.flipkart.android"); "Opening Flipkart..." }
            else -> "I couldn't understand that command."
        }
    }

    private fun extractContact(cmd: String): String {
        val i = cmd.lastIndexOf(" to ")
        return if (i != -1) cmd.substring(i + 4).trim()
            .replace(".", "").replace(",", "").trim() else ""
    }

    private fun sendLatestPhoto(context: Context, contactName: String) {
        try {
            val uri = getLatestImg(context) ?: run {
                Toast.makeText(context,"No photos found. Grant photo permission.",Toast.LENGTH_LONG).show()
                return
            }
            val number = MY_CONTACTS[contactName.lowercase()]
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "image/*"
                putExtra(Intent.EXTRA_STREAM, uri)
                if (!number.isNullOrBlank()) putExtra("jid","$number@s.whatsapp.net")
                setPackage("com.whatsapp")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            if (intent.resolveActivity(context.packageManager) != null) {
                context.startActivity(intent)
                Handler(Looper.getMainLooper()).postDelayed({
                    Toast.makeText(context,
                        "📤 Tap SEND to send${if (contactName.isNotBlank()) " to $contactName" else ""} ✅",
                        Toast.LENGTH_LONG).show()
                }, 2500)
            } else Toast.makeText(context,"WhatsApp not found",Toast.LENGTH_SHORT).show()
        } catch (e: Exception) { Log.e(TAG,"Photo error: ${e.message}") }
    }

    private fun getLatestImg(context: Context): Uri? {
        return try {
            val col = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q)
                MediaStore.Images.Media.getContentUri(MediaStore.VOLUME_EXTERNAL)
            else MediaStore.Images.Media.EXTERNAL_CONTENT_URI
            context.contentResolver.query(col,
                arrayOf(MediaStore.Images.Media._ID), null, null,
                "${MediaStore.Images.Media.DATE_ADDED} DESC")?.use { c ->
                if (c.moveToFirst()) ContentUris.withAppendedId(
                    MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
                    c.getLong(c.getColumnIndexOrThrow(MediaStore.Images.Media._ID))
                ) else null
            }
        } catch (e: Exception) { null }
    }

    private fun openCameraWithCountdown(context: Context) {
        openCamera(context)
        val h = Handler(Looper.getMainLooper())
        listOf(5,4,3,2,1).forEachIndexed { i, c ->
            h.postDelayed({ Toast.makeText(context,"📸 $c",Toast.LENGTH_SHORT).show() }, i*1000L)
        }
        h.postDelayed({
            Toast.makeText(context,"📸 CLICK NOW!",Toast.LENGTH_SHORT).show()
            try { Runtime.getRuntime().exec(arrayOf("input","keyevent","24")) } catch (_: Exception) {}
        }, 5000)
    }

    private fun openYouTube(context: Context) {
        for (p in listOf("com.google.android.youtube","com.google.android.apps.youtube.music")) {
            val i = context.packageManager.getLaunchIntentForPackage(p) ?: continue
            i.flags = Intent.FLAG_ACTIVITY_NEW_TASK; context.startActivity(i); return
        }
        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://www.youtube.com")).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK })
    }

    private fun openMyPlaylist(context: Context) {
        val url = "https://www.youtube.com/playlist?list=$MY_PLAYLIST_ID"
        for (p in listOf("com.google.android.youtube","com.google.android.apps.youtube.music")) {
            val i = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply { setPackage(p); flags = Intent.FLAG_ACTIVITY_NEW_TASK }
            if (i.resolveActivity(context.packageManager) != null) { context.startActivity(i); return }
        }
        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply { flags = Intent.FLAG_ACTIVITY_NEW_TASK })
    }

    private fun openMaps(context: Context, destination: String) {
        try {
            val uri = if (destination.isNotBlank())
                Uri.parse("google.navigation:q=${Uri.encode(destination)}&mode=d") else Uri.parse("geo:0,0")
            for (p in listOf("com.google.android.apps.maps","com.google.android.apps.mapslite")) {
                val i = Intent(Intent.ACTION_VIEW, uri).apply { setPackage(p); flags = Intent.FLAG_ACTIVITY_NEW_TASK }
                if (i.resolveActivity(context.packageManager) != null) {
                    context.startActivity(i)
                    Handler(Looper.getMainLooper()).postDelayed({
                        Toast.makeText(context,"Tap START to begin navigation ✅",Toast.LENGTH_LONG).show()
                    }, 2000); return
                }
            }
            val fb = Intent(Intent.ACTION_VIEW, uri).apply { flags = Intent.FLAG_ACTIVITY_NEW_TASK }
            if (fb.resolveActivity(context.packageManager) != null) context.startActivity(fb)
        } catch (e: Exception) { Log.e(TAG,"Maps error: ${e.message}") }
    }

    private fun openWhatsAppContact(context: Context, name: String) {
        val number = MY_CONTACTS[name.lowercase()]
        if (!number.isNullOrBlank()) {
            try {
                val intent = Intent(Intent.ACTION_VIEW,
                    Uri.parse("https://api.whatsapp.com/send?phone=$number")).apply {
                    setPackage("com.whatsapp")
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK
                }
                // Don't use resolveActivity — just try/catch startActivity directly
                context.startActivity(intent)
                return
            } catch (e: Exception) {
                Log.e(TAG, "WhatsApp deep link failed: ${e.message}")
            }
        }
        // Fallback: open WhatsApp directly
        launchPkg(context, "com.whatsapp")
        if (name.isNotBlank()) Handler(Looper.getMainLooper()).postDelayed({
            Toast.makeText(context, "Search '$name' in WhatsApp", Toast.LENGTH_LONG).show()
        }, 1500)
    }

    private fun launchPkg(context: Context, pkg: String) {
        val i = context.packageManager.getLaunchIntentForPackage(pkg)
        if (i != null) { i.flags = Intent.FLAG_ACTIVITY_NEW_TASK; context.startActivity(i) }
        else Toast.makeText(context,"App not installed",Toast.LENGTH_SHORT).show()
    }

    private fun openCamera(context: Context) {
        context.startActivity(Intent(MediaStore.ACTION_IMAGE_CAPTURE).apply { flags = Intent.FLAG_ACTIVITY_NEW_TASK })
    }

    private fun openBrowser(context: Context, query: String) {
        val url = if (query.startsWith("http")) query
        else if (query.isNotBlank()) "https://www.google.com/search?q=${Uri.encode(query)}"
        else "https://www.google.com"
        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply { flags = Intent.FLAG_ACTIVITY_NEW_TASK })
    }
}