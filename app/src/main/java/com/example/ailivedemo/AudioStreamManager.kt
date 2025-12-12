package com.example.ailivedemo

import android.util.Log
import io.livekit.android.room.participant.RemoteParticipant
import io.livekit.android.room.track.RemoteAudioTrack
import io.livekit.android.room.track.Track
// import org.webrtc.AudioTrackSink
import java.nio.ByteBuffer
import java.util.concurrent.ConcurrentHashMap

class AudioStreamManager {
    
    companion object {
        private const val TAG = "AudioStreamManager"
    }

    // 存储每个参与者的 AudioSink，key 是 participant.identity
    // private val sinks = ConcurrentHashMap<String, AudioSinkImpl>()

    // 处理新订阅的音频轨道
    fun onTrackSubscribed(track: Track, participant: RemoteParticipant) {
        if (track is RemoteAudioTrack) {
            Log.d(TAG, "订阅音频轨道: ${participant.identity}")
            
            // 获取底层的 WebRTC AudioTrack
            val rtcAudioTrack = track.rtcTrack
            if (rtcAudioTrack == null) {
                Log.e(TAG, "WebRTC AudioTrack 为空")
                return
            }

            // TODO: 等待 WebRTC 依赖解决后启用
            // val sink = AudioSinkImpl(participant.identity)
            // rtcAudioTrack.addSink(sink)
            // sinks[participant.identity] = sink
        }
    }

    // 处理取消订阅
    fun onTrackUnsubscribed(track: Track, participant: RemoteParticipant) {
        if (track is RemoteAudioTrack) {
            Log.d(TAG, "取消订阅音频轨道: ${participant.identity}")
            // sinks.remove(participant.identity)?.let { sink ->
            //     track.rtcTrack?.removeSink(sink)
            // }
        }
    }

    // 清理资源
    fun cleanup() {
        // sinks.clear()
    }

    /*
    // 内部类实现 WebRTC AudioTrackSink
    private class AudioSinkImpl(val identity: String) : AudioTrackSink {
        
        override fun onData(
            audioData: ByteBuffer?,
            bitsPerSample: Int,
            sampleRate: Int,
            numberOfChannels: Int,
            numberOfFrames: Int,
            absoluteCaptureTimestampMs: Long
        ) {
            // 这里是音频数据的回调线程（非主线程）
            // audioData 包含原始 PCM 数据
            
            // 简单的数据统计日志，证明我们拿到了数据
            val dataSize = audioData?.remaining() ?: 0
            if (dataSize > 0) {
                 Log.v(TAG, "[$identity] 收到音频: $dataSize bytes, $sampleRate Hz, $numberOfChannels channels")
            }
            
            // TODO: 这里是后续对接语音识别 ASR 的核心接入点
            // 下一步我们会在这里将数据放入队列，发送给 ASR 服务
        }
    }
    */
}
