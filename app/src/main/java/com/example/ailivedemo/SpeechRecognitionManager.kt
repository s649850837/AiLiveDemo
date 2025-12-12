package com.example.ailivedemo

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.util.Log
import java.util.Locale

class SpeechRecognitionManager(
    private val context: Context,
    private val onResult: (String) -> Unit,
    private val onError: (String) -> Unit
) {
    private var speechRecognizer: SpeechRecognizer? = null
    private val recognizerIntent: Intent
    
    companion object {
        private const val TAG = "SpeechRecognition"
        
        // 检查语音识别服务是否可用
        fun isRecognitionAvailable(context: Context): Boolean {
            return SpeechRecognizer.isRecognitionAvailable(context)
        }
    }

    init {
        recognizerIntent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.getDefault())
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
        }
    }

    fun startListening() {
        if (!SpeechRecognizer.isRecognitionAvailable(context)) {
            Log.e(TAG, "语音识别服务不可用！")
            onError("语音识别服务不可用，请检查是否安装了 Google 应用或语音服务")
            return
        }
        
        if (speechRecognizer == null) {
            speechRecognizer = SpeechRecognizer.createSpeechRecognizer(context)
            speechRecognizer?.setRecognitionListener(createRecognitionListener())
        }
        
        Log.d(TAG, "开始语音识别")
        speechRecognizer?.startListening(recognizerIntent)
    }

    fun stopListening() {
        Log.d(TAG, "停止语音识别")
        speechRecognizer?.stopListening()
    }

    fun destroy() {
        Log.d(TAG, "销毁语音识别器")
        speechRecognizer?.destroy()
        speechRecognizer = null
    }

    private fun createRecognitionListener() = object : RecognitionListener {
        override fun onReadyForSpeech(params: Bundle?) {
            Log.d(TAG, "准备接收语音")
        }

        override fun onBeginningOfSpeech() {
            Log.d(TAG, "开始说话")
        }

        override fun onRmsChanged(rmsdB: Float) {
            // 音量变化，可用于显示音量指示器
        }

        override fun onBufferReceived(buffer: ByteArray?) {
            // 接收到音频缓冲区
        }

        override fun onEndOfSpeech() {
            Log.d(TAG, "说话结束")
        }

        override fun onError(error: Int) {
            val errorMessage = when (error) {
                SpeechRecognizer.ERROR_AUDIO -> "音频错误"
                SpeechRecognizer.ERROR_CLIENT -> "客户端错误"
                SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "权限不足"
                SpeechRecognizer.ERROR_NETWORK -> "网络错误"
                SpeechRecognizer.ERROR_NETWORK_TIMEOUT -> "网络超时"
                SpeechRecognizer.ERROR_NO_MATCH -> "无匹配结果"
                SpeechRecognizer.ERROR_RECOGNIZER_BUSY -> "识别器忙"
                SpeechRecognizer.ERROR_SERVER -> "服务器错误"
                SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "语音超时"
                else -> "未知错误: $error"
            }
            Log.e(TAG, "识别错误: $errorMessage")
            onError(errorMessage)
            
            // 自动重启识别（除非是权限问题）
            if (error != SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS) {
                startListening()
            }
        }

        override fun onResults(results: Bundle?) {
            val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
            if (!matches.isNullOrEmpty()) {
                val recognizedText = matches[0]
                Log.d(TAG, "识别结果: $recognizedText")
                onResult(recognizedText)
            }
            
            // 持续监听
            startListening()
        }

        override fun onPartialResults(partialResults: Bundle?) {
            val matches = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
            if (!matches.isNullOrEmpty()) {
                val partialText = matches[0]
                Log.d(TAG, "部分结果: $partialText")
            }
        }

        override fun onEvent(eventType: Int, params: Bundle?) {
            // 其他事件
        }
    }
}
