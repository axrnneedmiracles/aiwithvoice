package com.runanywhere.kotlin_starter_example

import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.util.Log
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.runanywhere.kotlin_starter_example.services.ModelService
import com.runanywhere.kotlin_starter_example.ui.screens.CalendarScreen
import com.runanywhere.kotlin_starter_example.ui.screens.ChatScreen
import com.runanywhere.kotlin_starter_example.ui.screens.HomeScreen
import com.runanywhere.kotlin_starter_example.ui.screens.NotificationScreen
import com.runanywhere.kotlin_starter_example.ui.screens.SpeechToTextScreen
import com.runanywhere.kotlin_starter_example.ui.screens.TextToSpeechScreen
import com.runanywhere.kotlin_starter_example.ui.screens.ToolCallingScreen
import com.runanywhere.kotlin_starter_example.ui.screens.VisionScreen
import com.runanywhere.kotlin_starter_example.ui.screens.VoicePipelineScreen
import com.runanywhere.kotlin_starter_example.ui.theme.KotlinStarterTheme
import com.runanywhere.sdk.core.onnx.ONNX
import com.runanywhere.sdk.foundation.bridge.extensions.CppBridgeModelPaths
import com.runanywhere.sdk.llm.llamacpp.LlamaCPP
import com.runanywhere.sdk.public.RunAnywhere
import com.runanywhere.sdk.public.SDKEnvironment
import com.runanywhere.sdk.public.extensions.downloadModel
import com.runanywhere.sdk.public.extensions.loadLLMModel
import com.runanywhere.sdk.storage.AndroidPlatformContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    companion object {
        var isSdkReady = false
        private const val TAG = "MainActivity"
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        // Photo permission
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (checkSelfPermission(android.Manifest.permission.READ_MEDIA_IMAGES)
                != PackageManager.PERMISSION_GRANTED)
                requestPermissions(arrayOf(android.Manifest.permission.READ_MEDIA_IMAGES), 100)
        } else {
            if (checkSelfPermission(android.Manifest.permission.READ_EXTERNAL_STORAGE)
                != PackageManager.PERMISSION_GRANTED)
                requestPermissions(arrayOf(android.Manifest.permission.READ_EXTERNAL_STORAGE), 100)
        }

        // Calendar permission
        if (checkSelfPermission(android.Manifest.permission.WRITE_CALENDAR)
            != PackageManager.PERMISSION_GRANTED)
            requestPermissions(arrayOf(
                android.Manifest.permission.WRITE_CALENDAR,
                android.Manifest.permission.READ_CALENDAR), 101)

        // Init RunAnywhere SDK
        AndroidPlatformContext.initialize(this)
        RunAnywhere.initialize(environment = SDKEnvironment.DEVELOPMENT)
        val runanywherePath = java.io.File(filesDir, "runanywhere").absolutePath
        CppBridgeModelPaths.setBaseDirectory(runanywherePath)

        try { LlamaCPP.register(priority = 100) }
        catch (e: Throwable) { Log.w(TAG, "LlamaCPP: ${e.message}") }
        ONNX.register(priority = 100)
        ModelService.registerDefaultModels()

        // Auto download LLM in background
        lifecycleScope.launch(Dispatchers.IO) {
            try {
                RunAnywhere.downloadModel(ModelService.LLM_MODEL_ID).collect { p ->
                    Log.d(TAG, "LLM: ${(p.progress * 100).toInt()}%")
                }
                RunAnywhere.loadLLMModel(ModelService.LLM_MODEL_ID)
                isSdkReady = true
                Log.d(TAG, "✅ LLM ready!")
            } catch (e: Exception) {
                Log.e(TAG, "LLM failed: ${e.message}")
            }
        }

        // Notification access
        val listeners = Settings.Secure.getString(contentResolver, "enabled_notification_listeners")
        if (listeners == null || !listeners.contains(packageName))
            startActivity(Intent("android.settings.ACTION_NOTIFICATION_LISTENER_SETTINGS"))

        // Floating ball
        if (Settings.canDrawOverlays(this)) {
            startService(Intent(this, FloatingBallService::class.java))
        } else {
            Toast.makeText(this, "Enable 'Display over other apps' for floating assistant", Toast.LENGTH_LONG).show()
            startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                android.net.Uri.parse("package:$packageName")))
        }

        setContent { KotlinStarterTheme { RunAnywhereApp() } }
    }

    override fun onResume() {
        super.onResume()
        if (Settings.canDrawOverlays(this))
            startService(Intent(this, FloatingBallService::class.java))
    }
}

@Composable
fun RunAnywhereApp() {
    val navController = rememberNavController()
    val modelService: ModelService = viewModel()

    NavHost(navController = navController, startDestination = "home") {
        composable("home") {
            HomeScreen(
                onNavigateToChat = { navController.navigate("chat") },
                onNavigateToSTT = { navController.navigate("stt") },
                onNavigateToTTS = { navController.navigate("tts") },
                onNavigateToVoicePipeline = { navController.navigate("voice_pipeline") },
                onNavigateToToolCalling = { navController.navigate("tool_calling") },
                onNavigateToVision = { navController.navigate("vision") },
                onNavigateToNotifications = { navController.navigate("notifications") },
                onNavigateToCalendar = { navController.navigate("calendar") }
            )
        }
        composable("chat") {
            ChatScreen(onNavigateBack = { navController.popBackStack() }, modelService = modelService)
        }
        composable("stt") {
            SpeechToTextScreen(onNavigateBack = { navController.popBackStack() }, modelService = modelService)
        }
        composable("tts") {
            TextToSpeechScreen(onNavigateBack = { navController.popBackStack() }, modelService = modelService)
        }
        composable("voice_pipeline") {
            VoicePipelineScreen(onNavigateBack = { navController.popBackStack() }, modelService = modelService)
        }
        composable("tool_calling") {
            ToolCallingScreen(onNavigateBack = { navController.popBackStack() }, modelService = modelService)
        }
        composable("vision") {
            VisionScreen(onNavigateBack = { navController.popBackStack() }, modelService = modelService)
        }
        composable("notifications") {
            NotificationScreen(onNavigateBack = { navController.popBackStack() })
        }
        composable("calendar") {
            CalendarScreen(onNavigateBack = { navController.popBackStack() })
        }
    }
}