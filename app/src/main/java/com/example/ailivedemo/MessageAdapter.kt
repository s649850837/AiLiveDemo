package com.example.ailivedemo

import android.view.Gravity
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.example.ailivedemo.data.ChatMessage
import com.example.ailivedemo.databinding.ItemMessageBinding
import java.text.SimpleDateFormat
import java.util.*

class MessageAdapter : ListAdapter<ChatMessage, MessageAdapter.MessageViewHolder>(MessageDiffCallback()) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): MessageViewHolder {
        val binding = ItemMessageBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return MessageViewHolder(binding)
    }

    override fun onBindViewHolder(holder: MessageViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    class MessageViewHolder(private val binding: ItemMessageBinding) :
        RecyclerView.ViewHolder(binding.root) {

        private val dateFormat = SimpleDateFormat("HH:mm", Locale.getDefault())

        fun bind(message: ChatMessage) {
            binding.tvMessage.text = message.text
            binding.tvTimestamp.text = dateFormat.format(Date(message.timestamp))

            // 使用 FrameLayout.LayoutParams 控制对齐
            val cardParams = binding.cardMessage.layoutParams as android.widget.FrameLayout.LayoutParams
            
            if (message.isMine) {
                // 本地消息：左对齐，蓝色背景
                cardParams.gravity = Gravity.START
                binding.messageContainer.setBackgroundColor(
                    ContextCompat.getColor(binding.root.context, android.R.color.holo_blue_light)
                )
                binding.tvUserName.text = "我"
            } else {
                // 远程消息：右对齐，灰色背景，显示对方名称
                cardParams.gravity = Gravity.END
                binding.messageContainer.setBackgroundColor(
                    ContextCompat.getColor(binding.root.context, android.R.color.darker_gray)
                )
                // 显示对方的真实名称
                binding.tvUserName.text = message.userName
            }
            
            binding.cardMessage.layoutParams = cardParams
        }
    }

    class MessageDiffCallback : DiffUtil.ItemCallback<ChatMessage>() {
        override fun areItemsTheSame(oldItem: ChatMessage, newItem: ChatMessage): Boolean {
            return oldItem.id == newItem.id
        }

        override fun areContentsTheSame(oldItem: ChatMessage, newItem: ChatMessage): Boolean {
            return oldItem == newItem
        }
    }
}
