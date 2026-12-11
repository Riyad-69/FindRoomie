package com.cse489.findroomie

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import java.text.NumberFormat

class RoomAdapter(
    private var rooms: List<Room>,
    private val onItemClick: (Room) -> Unit
) : RecyclerView.Adapter<RoomAdapter.RoomViewHolder>() {

    class RoomViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val tvRent: TextView = itemView.findViewById(R.id.tvRent)
        val tvLocation: TextView = itemView.findViewById(R.id.tvLocation)
        val tvPreferences: TextView = itemView.findViewById(R.id.tvPreferences)
    }

    fun submit(newRooms: List<Room>) {
        rooms = newRooms
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RoomViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_room, parent, false)
        return RoomViewHolder(view)
    }

    override fun onBindViewHolder(holder: RoomViewHolder, position: Int) {
        val room = rooms[position]
        val context = holder.itemView.context
        val rent = NumberFormat.getIntegerInstance().format(room.rent)

        holder.tvRent.text = context.getString(R.string.rent_per_month, rent)
        holder.tvLocation.text = room.location
        holder.tvPreferences.text = room.preferences.ifBlank {
            context.getString(R.string.no_preferences)
        }
        holder.itemView.contentDescription =
            context.getString(R.string.room_summary, holder.tvRent.text, room.location)

        holder.itemView.setOnClickListener { onItemClick(room) }
    }

    override fun getItemCount(): Int = rooms.size
}
