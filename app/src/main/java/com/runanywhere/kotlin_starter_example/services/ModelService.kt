package com.runanywhere.kotlin_starter_example.services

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

        // Q4 = 2x faster than Q8, uses less RAM
        const val LLM_MODEL_ID = "smollm2-360m-instruct-q4_k_m"
        const val STT_MODEL_ID = "sherpa-onnx-whisper-tiny.en"
        const val TTS_MODEL_ID = "vits-piper-en_US-lessac-medium"

        fun registerDefaultModels() {
            try {
                // LLM — faster Q4 quantized model
                RunAnywhere.registerModel(
                    id = LLM_MODEL_ID,
                    name = "SmolLM2 360M Q4 (Fast)",
                    url = "https://huggingface.co/HuggingFaceTB/SmolLM2-360M-Instruct-GGUF/resolve/main/smollm2-360m-instruct-q4_k_m.gguf",
                    framework = InferenceFramework.LLAMA_CPP,
                    modality = ModelCategory.LANGUAGE,
                    memoryRequirement = 200_000_000L
                )
                // STT
                RunAnywhere.registerModel(
                    id = STT_MODEL_ID,
                    name = "Whisper Tiny EN",
                    url = "https://github.com/RunanywhereAI/sherpa-onnx/releases/download/runanywhere-models-v1/sherpa-onnx-whisper-tiny.en.tar.gz",
                    framework = InferenceFramework.ONNX,
                    modality = ModelCategory.SPEECH_RECOGNITION
                )
                // TTS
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

    val isVLMLoading: Boolean
        get() {
            TODO()
        }
    val vlmDownloadProgress: Float
        get() {
            TODO()
        }
    val isVLMDownloading: Boolean
        get() {
            TODO()
        }
    val isVLMLoaded: Boolean
        get() {
            TODO()
        }
    var isLLMDownloading = false; private set
    var isLLMLoading = false; private set
    var isLLMLoaded = false; private set
    var llmDownloadProgress = 0f; private set

    var isSTTDownloading = false; private set
    var isSTTLoading = false; private set
    var isSTTLoaded = false; private set
    var sttDownloadProgress = 0f; private set

    var isTTSDownloading = false; private set
    var isTTSLoading = false; private set
    var isTTSLoaded = false; private set
    var ttsDownloadProgress = 0f; private set

    var errorMessage: String? = null; private set

    fun downloadAndLoadLLM() {
        if (isLLMLoaded || isLLMDownloading) return
        viewModelScope.launch {
            isLLMDownloading = true
            errorMessage = null
            RunAnywhere.downloadModel(LLM_MODEL_ID)
                .catch { e ->
                    errorMessage = "LLM download failed: ${e.message}"
                    isLLMDownloading = false
                }
                .collect { progress ->
                    llmDownloadProgress = progress.progress
                    if (progress.progress >= 1f) {
                        isLLMDownloading = false
                        isLLMLoading = true
                        try {
                            RunAnywhere.loadLLMModel(LLM_MODEL_ID)
                            isLLMLoaded = true
                            com.runanywhere.kotlin_starter_example.MainActivity.isSdkReady = true
                            Log.d(TAG, "✅ LLM loaded!")
                        } catch (e: Exception) {
                            errorMessage = "LLM load failed: ${e.message}"
                        }
                        isLLMLoading = false
                    }
                }
        }
    }

    fun downloadAndLoadSTT() {
        if (isSTTLoaded || isSTTDownloading) return
        viewModelScope.launch {
            isSTTDownloading = true
            RunAnywhere.downloadModel(STT_MODEL_ID)
                .catch { e ->
                    errorMessage = "STT failed: ${e.message}"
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
                            errorMessage = "STT load failed: ${e.message}"
                        }
                        isSTTLoading = false
                    }
                }
        }
    }

    fun downloadAndLoadTTS() {
        if (isTTSLoaded || isTTSDownloading) return
        viewModelScope.launch {
            isTTSDownloading = true
            RunAnywhere.downloadModel(TTS_MODEL_ID)
                .catch { e ->
                    errorMessage = "TTS failed: ${e.message}"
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
                            errorMessage = "TTS load failed: ${e.message}"
                        }
                        isTTSLoading = false
                    }
                }
        }
    }

    fun downloadAndLoadAllModels() {
        downloadAndLoadLLM()
        downloadAndLoadSTT()
        downloadAndLoadTTS()
    }

    fun downloadAndLoadVLM() {
        TODO("Not yet implemented")
    }
}