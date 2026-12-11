package com.cse489.findroomie

import android.text.format.DateFormat
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.RecyclerView
import java.util.Date

class MessageAdapter(
    private val messageList: List<Message>,
    private val currentUserId: String
) : RecyclerView.Adapter<MessageAdapter.MessageViewHolder>() {

    class MessageViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val row: LinearLayout = itemView.findViewById(R.id.messageRow)
        val tvMessage: TextView = itemView.findViewById(R.id.tvMessage)
        val tvTime: TextView = itemView.findViewById(R.id.tvTime)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): MessageViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_message, parent, false)
        return MessageViewHolder(view)
    }

    override fun onBindViewHolder(holder: MessageViewHolder, position: Int) {
        val context = holder.itemView.context
        val message = messageList[position]
        val isMine = message.senderId == currentUserId

        holder.tvMessage.text = message.text
        holder.tvMessage.setBackgroundResource(
            if (isMine) R.drawable.bg_bubble_out else R.drawable.bg_bubble_in
        )
        holder.tvMessage.setTextColor(
            ContextCompat.getColor(
                context,
                if (isMine) R.color.on_bubble_out else R.color.on_bubble_in
            )
        )
        holder.row.gravity = if (isMine) Gravity.END else Gravity.START
        holder.tvTime.text = if (message.timestamp > 0) {
            DateFormat.getTimeFormat(context).format(Date(message.timestamp))
        } else {
            ""
        }
        holder.tvTime.gravity = if (isMine) Gravity.END else Gravity.START
    }

    override fun getItemCount(): Int = messageList.size
}
