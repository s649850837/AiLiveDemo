package com.example.ailivedemo

import android.Manifest
import android.annotation.SuppressLint
import android.content.pm.PackageManager
import android.os.Bundle
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.ailivedemo.databinding.ActivityMainBinding
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private val viewModel: VoiceChatViewModel by viewModels()
    private lateinit var messageAdapter: MessageAdapter

    private val requestPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { permissions ->
            val granted = permissions.entries.all { it.value }
            if (granted) {
                // Permissions granted
            } else {
                Toast.makeText(this, "Permissions required for voice chat", Toast.LENGTH_SHORT).show()
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setupRecyclerView()
        checkPermissions()
        setupUI()
        observeViewModel()
    }
    
    private fun setupRecyclerView() {
        messageAdapter = MessageAdapter()
        binding.rvMessages.apply {
            adapter = messageAdapter
            layoutManager = LinearLayoutManager(this@MainActivity)
        }
    }

    private fun checkPermissions() {
        val permissions = arrayOf(
            Manifest.permission.RECORD_AUDIO,
            Manifest.permission.INTERNET
        )
        val neededPermissions = permissions.filter {
            ContextCompat.checkSelfPermission(this, it) != PackageManager.PERMISSION_GRANTED
        }

        if (neededPermissions.isNotEmpty()) {
            requestPermissionLauncher.launch(neededPermissions.toTypedArray())
        }
    }

    @SuppressLint("SetTextI18n")
    override fun onResume() {
        super.onResume()
        binding.etRoomUrl.setText("wss://fengqi-s2uwf7d8.livekit.cloud")
//        binding.etToken.setText("eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9.eyJleHAiOjE3NjU3NDEwNjUsImlkZW50aXR5Ijoi5oiR55qE5LmW5LmWIiwiaXNzIjoiQVBJVDdtdjVyRVZBTHYzIiwibmJmIjoxNzY1NDQwMTY1LCJzdWIiOiLmiJHnmoTkuZbkuZYiLCJ2aWRlbyI6eyJjYW5QdWJsaXNoIjp0cnVlLCJjYW5QdWJsaXNoRGF0YSI6dHJ1ZSwiY2FuU3Vic2NyaWJlIjp0cnVlLCJyb29tIjoi6aqR54yq5Y675peF6KGMIiwicm9vbUpvaW4iOnRydWV9fQ.0FmWnUCWp7JubvjSjqir30m0OTY2AtW0mVesOrq9KZE")
//        binding.etToken.setText("eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9.eyJleHAiOjE3NjYyNjg1OTIsImlkZW50aXR5Ijoic2hsLXRlc3QiLCJpc3MiOiJBUEk5RHFCc2RYamN0SjMiLCJuYmYiOjE3NjUzNjg1OTIsInN1YiI6InNobC10ZXN0IiwidmlkZW8iOnsiY2FuUHVibGlzaCI6dHJ1ZSwiY2FuUHVibGlzaERhdGEiOnRydWUsImNhblN1YnNjcmliZSI6dHJ1ZSwicm9vbSI6IumqkeeMquWOu-aXheihjCIsInJvb21Kb2luIjp0cnVlfX0.6lDgRWJuA-mAsiTwEx8Oy3rTDG0tD5h5lAu4Z4FFh4E")
//        binding.etToken.setText("eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9.eyJleHAiOjE3NjU2Mzk4NjcsImlkZW50aXR5Ijoic2hsLXRlc3QiLCJpc3MiOiJBUEk5RHFCc2RYamN0SjMiLCJuYmYiOjE3NjU0Mzk5NjcsInN1YiI6InNobC10ZXN0IiwidmlkZW8iOnsiY2FuUHVibGlzaCI6dHJ1ZSwiY2FuUHVibGlzaERhdGEiOnRydWUsImNhblN1YnNjcmliZSI6dHJ1ZSwicm9vbSI6IumqkeeMquWOu-aXheihjCIsInJvb21Kb2luIjp0cnVlfX0.dIzyaaobFbT23Axv4tiPFC6liySn66l2nYijs17BGDg")
       //大爷来了
//        binding.etToken.setText("eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9.eyJleHAiOjE3NjU2NDIwNTQsImlkZW50aXR5Ijoi5aSn54i35p2l5LqGIiwiaXNzIjoiQVBJRVd6SFBFN0JBM0hQIiwibmJmIjoxNzY1NDQxMTU0LCJzdWIiOiLlpKfniLfmnaXkuoYiLCJ2aWRlbyI6eyJjYW5QdWJsaXNoIjp0cnVlLCJjYW5QdWJsaXNoRGF0YSI6dHJ1ZSwiY2FuU3Vic2NyaWJlIjp0cnVlLCJoaWRkZW4iOnRydWUsInJvb20iOiLpqpHnjKrljrvml4XooYwiLCJyb29tSm9pbiI6dHJ1ZX19.cXWZeULmL1KhpmVmJRZr-I2sIdWW_zTmB_TGi3FpsMg")
        binding.etToken.setText("eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9.eyJleHAiOjE3NjU4OTcxODAsImlkZW50aXR5Ijoi5oiR5piv5ZOI5ZOI5ZOIIiwiaXNzIjoiQVBJOURxQnNkWGpjdEozIiwibmJmIjoxNzY1NDUyMjgwLCJzdWIiOiLmiJHmmK_lk4jlk4jlk4giLCJ2aWRlbyI6eyJjYW5QdWJsaXNoIjp0cnVlLCJjYW5QdWJsaXNoRGF0YSI6dHJ1ZSwiY2FuU3Vic2NyaWJlIjp0cnVlLCJyb29tIjoic2J4LXZtbTlkYS1ZaVU0NEM5TEZRVjRuS3BDMkNjWTVYIiwicm9vbUpvaW4iOnRydWV9fQ.oh6cGoN58NU1DVFM5g2CS1xCfbwcHTFmMzt9hyi8KQU")
    }

    private fun setupUI() {
        // 检查语音识别服务
        if (!SpeechRecognitionManager.isRecognitionAvailable(this)) {
            Toast.makeText(
                this, 
                "语音识别服务不可用！请确保已安装 Google 应用", 
                Toast.LENGTH_LONG
            ).show()
        }
        
        binding.btnConnect.setOnClickListener {
            val url = binding.etRoomUrl.text.toString()
            val token = binding.etToken.text.toString()

            if (url.isNotBlank() && token.isNotBlank()) {
                if (viewModel.isConnected.value) {
                    viewModel.disconnect()
                } else {
                    viewModel.connectToRoom(url, token)
                }
            } else {
                Toast.makeText(this, "Please enter URL and Token", Toast.LENGTH_SHORT).show()
            }
        }

        binding.btnMute.setOnClickListener {
            viewModel.toggleMic()
        }
        
        // 发送按钮
        binding.btnSend.setOnClickListener {
            val text = binding.etMessageInput.text.toString().trim()
            if (text.isNotEmpty()) {
                viewModel.addMessage(text, isMine = true, userName = "我")
                binding.etMessageInput.text.clear()
            } else {
                Toast.makeText(this, "请输入内容", Toast.LENGTH_SHORT).show()
            }
        }
        
        // 语音按钮（预留入口）
        binding.btnVoiceInput.setOnLongClickListener {
            Toast.makeText(this, "语音功能开发中...", Toast.LENGTH_SHORT).show()
            true
        }
    }

    private fun observeViewModel() {
        lifecycleScope.launch {
            viewModel.isConnected.collectLatest { isConnected ->
                binding.btnConnect.text = if (isConnected) getString(R.string.disconnect) else getString(R.string.connect)
                binding.btnMute.isEnabled = isConnected
                // 暂时禁用语音按钮，直到实现逻辑
                binding.btnVoiceInput.isEnabled = isConnected
                binding.btnSend.isEnabled = isConnected
                binding.etMessageInput.isEnabled = isConnected
                binding.etRoomUrl.isEnabled = !isConnected
                binding.etToken.isEnabled = !isConnected
                
                binding.tvStatus.text = if (isConnected) getString(R.string.status_connected) else getString(R.string.status_disconnected)
            }
        }

        lifecycleScope.launch {
            viewModel.micEnabled.collectLatest { isEnabled ->
                binding.btnMute.text = if (isEnabled) getString(R.string.mute) else getString(R.string.unmute)
            }
        }

        // 监听加载状态
        lifecycleScope.launch {
            viewModel.isLoading.collectLatest { isLoading ->
                binding.btnConnect.isEnabled = !isLoading
                if (isLoading) {
                    Toast.makeText(this@MainActivity, "正在连接...", Toast.LENGTH_SHORT).show()
                }
            }
        }

        // 监听错误消息
        lifecycleScope.launch {
            viewModel.errorMessage.collectLatest { error ->
                error?.let {
                    Toast.makeText(this@MainActivity, it, Toast.LENGTH_LONG).show()
                }
            }
        }
        
        // 监听消息列表
        lifecycleScope.launch {
            viewModel.messages.collectLatest { messages ->
                messageAdapter.submitList(messages)
                // 自动滚动到最新消息
                if (messages.isNotEmpty()) {
                    binding.rvMessages.smoothScrollToPosition(messages.size - 1)
                }
            }
        }
        
        // 暂时移除旧的 Google 语音识别状态监听
    }
}
