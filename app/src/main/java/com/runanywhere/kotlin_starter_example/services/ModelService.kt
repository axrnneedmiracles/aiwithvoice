package com.runanywhere.kotlin_starter_example.services
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.runanywhere.sdk.core.types.InferenceFramework
import com.runanywhere.sdk.public.RunAnywhere
import com.runanywhere.sdk.public.extensions.Models.ModelCategory
import com.runanywhere.sdk.public.extensions.downloadModel
import com.runanywhere.sdk.public.extensions.loadLLMModel
import com.runanywhere.sdk.public.extensions.loadSTTModel
import com.runanywhere.sdk.public.extensions.loadTTSVoice
import com.runanywhere.sdk.public.extensions.registerModel
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.launch


class ModelService : ViewModel() {

    companion object {
        private const val TAG = "ModelService"

        const val LLM_MODEL_ID = "smollm2-360m-q4-v2"  // just rename the id
        const val STT_MODEL_ID = "sherpa-onnx-whisper-tiny.en"
        const val TTS_MODEL_ID = "vits-piper-en_US-lessac-medium"

        fun registerDefaultModels() {
            try {
                RunAnywhere.registerModel(
                    id = LLM_MODEL_ID,
                    name = "SmolLM2 360M Q4 (Fast)",
                    url = "https://huggingface.co/bartowski/SmolLM2-360M-Instruct-GGUF/resolve/main/SmolLM2-360M-Instruct-Q4_K_M.gguf",
                    framework = InferenceFramework.LLAMA_CPP,
                    modality = ModelCategory.LANGUAGE,
                    memoryRequirement = 200_000_000L
                )
                RunAnywhere.registerModel(
                    id = STT_MODEL_ID,
                    name = "Whisper Tiny EN",
                    url = "https://github.com/RunanywhereAI/sherpa-onnx/releases/download/runanywhere-models-v1/sherpa-onnx-whisper-tiny.en.tar.gz",
                    framework = InferenceFramework.ONNX,
                    modality = ModelCategory.SPEECH_RECOGNITION
                )
                RunAnywhere.registerModel(
                    id = TTS_MODEL_ID,
                    name = "Piper TTS US English",
                    url = "https://github.com/RunanywhereAI/sherpa-onnx/releases/download/runanywhere-models-v1/vits-piper-en_US-lessac-medium.tar.gz",
                    framework = InferenceFramework.ONNX,
                    modality = ModelCategory.SPEECH_SYNTHESIS
                )
                Log.d(TAG, "✅ Models registered")
            } catch (e: Exception) {
                Log.e(TAG, "Registration error: ${e.message}")
            }
        }
    }

    var isLLMDownloading by mutableStateOf(false)
        private set
    var isLLMLoading by mutableStateOf(false)
        private set
    var isLLMLoaded by mutableStateOf(false)
        private set
    var llmDownloadProgress by mutableFloatStateOf(0f)
        private set

    // ── STT state ──
    var isSTTDownloading by mutableStateOf(false)
        private set
    var isSTTLoading by mutableStateOf(false)
        private set
    var isSTTLoaded by mutableStateOf(false)
        private set
    var sttDownloadProgress by mutableFloatStateOf(0f)
        private set

    // ── TTS state ──
    var isTTSDownloading by mutableStateOf(false)
        private set
    var isTTSLoading by mutableStateOf(false)
        private set
    var isTTSLoaded by mutableStateOf(false)
        private set
    var ttsDownloadProgress by mutableFloatStateOf(0f)
        private set

    // ── VLM state (stub — no crash) ──        👈 ADD THIS WHOLE BLOCK
    var isVLMDownloading by mutableStateOf(false)
        private set
    var isVLMLoading by mutableStateOf(false)
        private set
    var isVLMLoaded by mutableStateOf(false)
        private set
    var vlmDownloadProgress by mutableFloatStateOf(0f)
        private set
    var errorMessage by mutableStateOf<String?>(null)
        private set


    // ── LLM ──
    fun downloadAndLoadLLM() {
        if (isLLMLoaded || isLLMDownloading || isLLMLoading) return
        viewModelScope.launch {
            isLLMDownloading = true
            isLLMLoaded = false
            errorMessage = null
            Log.d(TAG, "⬇️ Starting LLM download...")

            RunAnywhere.downloadModel(LLM_MODEL_ID)
                .catch { e ->
                    Log.e(TAG, "LLM download failed FULL ERROR: ${e::class.java.simpleName} — ${e.message}")
                    e.printStackTrace()  // 👈 only these 4 lines changed
                    errorMessage = "Download failed: ${e::class.java.simpleName}: ${e.message}"
                    isLLMDownloading = false
                }
                .collect { progress ->
                    llmDownloadProgress = progress.progress
                    Log.d(TAG, "LLM download: ${(progress.progress * 100).toInt()}%")

                    if (progress.progress >= 1f) {
                        isLLMDownloading = false
                        isLLMLoading = true
                        Log.d(TAG, "📦 Loading LLM model...")

                        try {
                            RunAnywhere.loadLLMModel(LLM_MODEL_ID)
                            isLLMLoaded = true
                            com.runanywhere.kotlin_starter_example.MainActivity.isSdkReady = true
                            Log.d(TAG, "✅ LLM loaded and ready!")
                        } catch (e: Exception) {
                            Log.e(TAG, "LLM load failed: ${e.message}")
                            errorMessage = "Load failed: ${e.message}"
                        } finally {
                            isLLMLoading = false
                        }
                    }
                }
        }
    }
    // ── STT ──
    fun downloadAndLoadSTT() {
        if (isSTTLoaded || isSTTDownloading || isSTTLoading) return
        viewModelScope.launch {
            isSTTDownloading = true
            Log.d(TAG, "⬇️ Starting STT download...")

            RunAnywhere.downloadModel(STT_MODEL_ID)
                .catch { e ->
                    Log.e(TAG, "STT download failed: ${e.message}")
                    errorMessage = "STT download failed: ${e.message}"
                    isSTTDownloading = false
                }
                .collect { progress ->
                    sttDownloadProgress = progress.progress
                    if (progress.progress >= 1f) {
                        isSTTDownloading = false
                        isSTTLoading = true
                        try {
                            RunAnywhere.loadSTTModel(STT_MODEL_ID)
                            isSTTLoaded = true
                            Log.d(TAG, "✅ STT loaded!")
                        } catch (e: Exception) {
                            Log.e(TAG, "STT load failed: ${e.message}")
                            errorMessage = "STT load failed: ${e.message}"
                        } finally {
                            isSTTLoading = false
                        }
                    }
                }
        }
    }

    // ── TTS ──
    fun downloadAndLoadTTS() {
        if (isTTSLoaded || isTTSDownloading || isTTSLoading) return
        viewModelScope.launch {
            isTTSDownloading = true
            Log.d(TAG, "⬇️ Starting TTS download...")

            RunAnywhere.downloadModel(TTS_MODEL_ID)
                .catch { e ->
                    Log.e(TAG, "TTS download failed: ${e.message}")
                    errorMessage = "TTS download failed: ${e.message}"
                    isTTSDownloading = false
                }
                .collect { progress ->
                    ttsDownloadProgress = progress.progress
                    if (progress.progress >= 1f) {
                        isTTSDownloading = false
                        isTTSLoading = true
                        try {
                            RunAnywhere.loadTTSVoice(TTS_MODEL_ID)
                            isTTSLoaded = true
                            Log.d(TAG, "✅ TTS loaded!")
                        } catch (e: Exception) {
                            Log.e(TAG, "TTS load failed: ${e.message}")
                            errorMessage = "TTS load failed: ${e.message}"
                        } finally {
                            isTTSLoading = false
                        }
                    }
                }
        }
    }

    // ── VLM stub — prevents crash in VisionScreen ──
    fun downloadAndLoadVLM() {
        Log.d(TAG, "VLM not configured in this build")
    }

    fun downloadAndLoadAllModels() {
        downloadAndLoadLLM()
        downloadAndLoadSTT()
        downloadAndLoadTTS()
    }
}