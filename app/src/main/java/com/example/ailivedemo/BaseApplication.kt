package com.example.ailivedemo

import android.app.Application
import io.livekit.android.LiveKit

class BaseApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        // Initialize LiveKit if needed, or other global setup
        // LiveKit.create(this) // Usually created in Activity/ViewModel context or manually
        
        // LiveKit 日志（如果 SDK 支持）
        // LiveKit.loggingEnabled = true
        
        // 🧪 自动化测试 - 已启用
//        AutoTestHelper.runTests(this)
    }
}
