package com.runanywhere.kotlin_starter_example

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.Color
import android.graphics.PixelFormat
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.util.Log
import android.view.Gravity
import android.view.KeyEvent
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputMethodManager
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.core.app.NotificationCompat
import com.runanywhere.kotlin_starter_example.services.AppAutomationService
import com.runanywhere.kotlin_starter_example.services.NotificationAnalyserService
import com.runanywhere.sdk.public.RunAnywhere
import com.runanywhere.sdk.public.extensions.chat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class FloatingBallService : Service() {

    private lateinit var windowManager: WindowManager
    private lateinit var ballView: View
    private var inputPanelView: View? = null
    private lateinit var ballParams: WindowManager.LayoutParams
    private val scope = CoroutineScope(Dispatchers.IO)

    private var lastX = 0; private var lastY = 0
    private var startRawX = 0f; private var startRawY = 0f
    private var isDragging = false
    private var lastTapTime = 0L
    private val doubleTapInterval = 350L

    companion object {
        private const val TAG = "FloatingBall"
        private const val CHANNEL_ID = "floating_ball_channel"
        private const val NOTIF_ID = 999
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        val notif = buildNotification()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(NOTIF_ID, notif, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
        } else {
            startForeground(NOTIF_ID, notif)
        }
        showBall()
        Log.d(TAG, "FloatingBallService started ✅")
    }

    private fun buildNotification(): Notification {
        val nm = getSystemService(NOTIFICATION_SERVICE) as NotificationManager
        nm.createNotificationChannel(NotificationChannel(CHANNEL_ID, "AI Assistant", NotificationManager.IMPORTANCE_LOW))
        val pi = PendingIntent.getActivity(this, 0,
            packageManager.getLaunchIntentForPackage(packageName), PendingIntent.FLAG_IMMUTABLE)
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("🤖 AI Assistant Active")
            .setContentText("Tap = command | Double tap = open app")
            .setSmallIcon(android.R.drawable.ic_btn_speak_now)
            .setContentIntent(pi).setOngoing(true).build()
    }

    private fun showBall() {
        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager
        val container = FrameLayout(this)
        val ball = FrameLayout(this).apply {
            setBackgroundColor(Color.parseColor("#6200EE")); elevation = 10f
        }
        val icon = TextView(this).apply {
            text = "🤖"; textSize = 20f; gravity = Gravity.CENTER
        }
        ball.addView(icon, FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT))
        container.addView(ball, FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT))
        ballView = container

        ballParams = WindowManager.LayoutParams(130, 130,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT).apply { gravity = Gravity.TOP or Gravity.START; x = 50; y = 300 }

        ballView.setOnTouchListener(object : View.OnTouchListener {
            @Suppress("ClickableViewAccessibility")
            override fun onTouch(v: View, event: MotionEvent): Boolean {
                when (event.action) {
                    MotionEvent.ACTION_DOWN -> {
                        lastX = ballParams.x; lastY = ballParams.y
                        startRawX = event.rawX; startRawY = event.rawY; isDragging = false
                    }
                    MotionEvent.ACTION_MOVE -> {
                        val dx = event.rawX - startRawX; val dy = event.rawY - startRawY
                        if (kotlin.math.abs(dx) > 10 || kotlin.math.abs(dy) > 10) {
                            isDragging = true
                            ballParams.x = lastX + dx.toInt(); ballParams.y = lastY + dy.toInt()
                            windowManager.updateViewLayout(ballView, ballParams)
                        }
                    }
                    MotionEvent.ACTION_UP -> {
                        if (!isDragging) {
                            val now = System.currentTimeMillis()
                            if (now - lastTapTime < doubleTapInterval) {
                                hideInputPanel(); openMainApp(); lastTapTime = 0L
                            } else {
                                lastTapTime = now
                                Handler(Looper.getMainLooper()).postDelayed({
                                    if (System.currentTimeMillis() - lastTapTime >= doubleTapInterval)
                                        toggleInputPanel()
                                }, doubleTapInterval)
                            }
                        }
                    }
                }
                return true
            }
        })
        windowManager.addView(ballView, ballParams)
    }

    private fun openMainApp() {
        packageManager.getLaunchIntentForPackage(packageName)?.apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
        }?.let { startActivity(it) }
    }

    private fun toggleInputPanel() {
        if (inputPanelView != null) hideInputPanel() else showInputPanel()
    }

    private fun showInputPanel() {
        val panel = object : LinearLayout(this) {
            override fun dispatchKeyEvent(event: KeyEvent): Boolean {
                if (event.keyCode == KeyEvent.KEYCODE_BACK && event.action == KeyEvent.ACTION_UP) {
                    hideInputPanel(); return true
                }
                return super.dispatchKeyEvent(event)
            }
        }.apply {
            orientation = LinearLayout.HORIZONTAL
            setBackgroundColor(Color.parseColor("#1E1E2E"))
            elevation = 20f; setPadding(20, 14, 20, 14)
            isFocusableInTouchMode = true; isFocusable = true
        }

        val editText = EditText(this).apply {
            hint = "Ask anything or give a command..."
            setHintTextColor(Color.parseColor("#888888"))
            setTextColor(Color.WHITE)
            setBackgroundColor(Color.parseColor("#2D2D3E"))
            setPadding(20, 14, 20, 14)
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            maxLines = 1; imeOptions = EditorInfo.IME_ACTION_SEND
            setOnKeyListener { _, keyCode, event ->
                if (keyCode == KeyEvent.KEYCODE_BACK && event.action == KeyEvent.ACTION_UP) {
                    hideInputPanel(); true
                } else false
            }
        }

        val sendBtn = TextView(this).apply {
            text = " ➤ "; textSize = 22f
            setTextColor(Color.parseColor("#BB86FC"))
            setPadding(12, 8, 8, 8); gravity = Gravity.CENTER
        }

        val closeBtn = TextView(this).apply {
            text = " ✕ "; textSize = 18f
            setTextColor(Color.parseColor("#FF5555"))
            setPadding(8, 8, 8, 8); gravity = Gravity.CENTER
        }

        panel.addView(editText); panel.addView(sendBtn); panel.addView(closeBtn)
        inputPanelView = panel

        val pp = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_WATCH_OUTSIDE_TOUCH,
            PixelFormat.TRANSLUCENT).apply { gravity = Gravity.BOTTOM; y = 120 }

        windowManager.addView(panel, pp)
        editText.requestFocus()
        Handler(Looper.getMainLooper()).postDelayed({
            (getSystemService(INPUT_METHOD_SERVICE) as InputMethodManager)
                .showSoftInput(editText, InputMethodManager.SHOW_IMPLICIT)
        }, 200)

        sendBtn.setOnClickListener {
            val cmd = editText.text.toString().trim()
            if (cmd.isNotBlank()) { executeCommand(cmd); editText.setText(""); hideInputPanel() }
        }
        closeBtn.setOnClickListener { hideInputPanel() }
        editText.setOnEditorActionListener { _, actionId, _ ->
            if (actionId == EditorInfo.IME_ACTION_SEND) {
                val cmd = editText.text.toString().trim()
                if (cmd.isNotBlank()) { executeCommand(cmd); editText.setText(""); hideInputPanel() }
                true
            } else false
        }
        panel.setOnTouchListener { _, event ->
            if (event.action == MotionEvent.ACTION_OUTSIDE) hideInputPanel(); false
        }
    }

    private fun hideInputPanel() {
        inputPanelView?.let {
            (getSystemService(INPUT_METHOD_SERVICE) as InputMethodManager)
                .hideSoftInputFromWindow(it.windowToken, 0)
            try { windowManager.removeView(it) } catch (_: Exception) {}
        }
        inputPanelView = null
    }

    private fun executeCommand(command: String) {
        val lower = command.lowercase()

        val stored = checkStoredData(lower)
        if (stored != null) { showToast(stored); return }

        val result = AppAutomationService.handleCommand(applicationContext, command)
        if (!result.contains("couldn't understand")) { showToast(result); return }

        showToast("🤔 Thinking...")
        scope.launch {
            try {
                val ai = RunAnywhere.chat(
                    "Answer briefly in max 2 sentences: \"$command\""
                )
                Handler(Looper.getMainLooper()).post { showToast(ai) }
                AppAutomationService.handleCommand(applicationContext, ai)
            } catch (e: Exception) {
                Handler(Looper.getMainLooper()).post {
                    showToast("Try: 'what is AI' • 'open maps' • 'any meetings?'")
                }
            }
        }
    }

    private fun checkStoredData(lower: String): String? {
        val n = NotificationAnalyserService.analysedNotifications
        return when {
            lower.contains("meeting") || lower.contains("schedule") -> {
                val l = n.filter { it.category == "MEETING" }
                if (l.isEmpty()) "📅 No meetings found."
                else "📅 ${l.size} meeting(s): ${l.take(3).joinToString { it.title }}"
            }
            lower.contains("bill") || lower.contains("due") -> {
                val l = n.filter { it.category == "BILL" }
                if (l.isEmpty()) "💰 No bills found."
                else "💰 ${l.size} bill(s): ${l.take(3).joinToString { it.title }}"
            }
            lower.contains("scam") || lower.contains("fraud") -> {
                val l = n.filter { it.category == "SCAM" }
                if (l.isEmpty()) "✅ No scams detected."
                else "⚠️ ${l.size} scam(s): ${l.take(3).joinToString { it.title }}"
            }
            lower.contains("order") || lower.contains("delivery") -> {
                val l = n.filter { it.category == "ORDER" }
                if (l.isEmpty()) "📦 No orders found."
                else "📦 ${l.size} order(s): ${l.take(3).joinToString { it.title }}"
            }
            else -> null
        }
    }

    private fun showToast(msg: String) {
        Handler(Looper.getMainLooper()).post {
            Toast.makeText(applicationContext, msg, Toast.LENGTH_LONG).show()
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        hideInputPanel()
        if (::ballView.isInitialized) try { windowManager.removeView(ballView) } catch (_: Exception) {}
    }
}