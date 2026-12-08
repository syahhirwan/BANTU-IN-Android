package com.example.bantu_in

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView

// Format Data Chat
data class ChatMessage(val senderId: String, val message: String, val isMe: Boolean)

class ChatAdapter(private val chatList: List<ChatMessage>) : RecyclerView.Adapter<RecyclerView.ViewHolder>() {

    private val VIEW_TYPE_ME = 1
    private val VIEW_TYPE_OTHER = 2

    override fun getItemViewType(position: Int): Int {
        return if (chatList[position].isMe) VIEW_TYPE_ME else VIEW_TYPE_OTHER
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
        return if (viewType == VIEW_TYPE_ME) {
            val view = LayoutInflater.from(parent.context).inflate(R.layout.item_chat_me, parent, false)
            MyChatViewHolder(view)
        } else {
            val view = LayoutInflater.from(parent.context).inflate(R.layout.item_chat_other, parent, false)
            OtherChatViewHolder(view)
        }
    }

    override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
        val chat = chatList[position]
        if (holder is MyChatViewHolder) {
            holder.tvMyMessage.text = chat.message
        } else if (holder is OtherChatViewHolder) {
            holder.tvOtherMessage.text = chat.message
        }
    }

    override fun getItemCount(): Int = chatList.size

    class MyChatViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val tvMyMessage: TextView = itemView.findViewById(R.id.tvMyMessage)
    }

    class OtherChatViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val tvOtherMessage: TextView = itemView.findViewById(R.id.tvOtherMessage)
    }
}