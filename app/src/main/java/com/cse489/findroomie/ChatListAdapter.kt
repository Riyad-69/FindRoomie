package com.cse489.findroomie

import android.text.format.DateFormat
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import java.util.Date

class ChatListAdapter(
    private val chatList: List<ChatItem>,
    private val onClick: (ChatItem) -> Unit
) : RecyclerView.Adapter<ChatListAdapter.ChatViewHolder>() {

    class ChatViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val tvName: TextView = itemView.findViewById(R.id.tvName)
        val tvPreview: TextView = itemView.findViewById(R.id.tvPreview)
        val tvTime: TextView = itemView.findViewById(R.id.tvTime)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ChatViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_chat, parent, false)
        return ChatViewHolder(view)
    }

    override fun onBindViewHolder(holder: ChatViewHolder, position: Int) {
        val context = holder.itemView.context
        val chat = chatList[position]

        holder.tvName.text = chat.otherUserName.ifBlank {
            context.getString(R.string.unknown_user)
        }
        holder.tvPreview.text = chat.lastMessage.ifBlank {
            context.getString(R.string.no_messages_yet)
        }
        holder.tvTime.text = if (chat.lastMessageAt > 0) {
            DateFormat.getTimeFormat(context).format(Date(chat.lastMessageAt))
        } else {
            ""
        }

        holder.itemView.setOnClickListener { onClick(chat) }
    }

    override fun getItemCount(): Int = chatList.size
}
