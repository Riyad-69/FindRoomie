package com.cse489.findroomie

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.ProgressBar
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.appbar.MaterialToolbar
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import java.text.NumberFormat

class RoomDetailActivity : AppCompatActivity() {

    private lateinit var db: FirebaseFirestore

    private lateinit var roomContent: View
    private lateinit var tvProviderName: TextView
    private lateinit var tvProviderRole: TextView
    private lateinit var tvRent: TextView
    private lateinit var tvLocation: TextView
    private lateinit var tvPreferences: TextView
    private lateinit var tvOwnerNote: TextView
    private lateinit var tvRoomError: TextView
    private lateinit var btnChat: Button
    private lateinit var progress: ProgressBar

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_room_detail)

        db = FirebaseFirestore.getInstance()

        roomContent = findViewById(R.id.roomContent)
        tvProviderName = findViewById(R.id.tvProviderName)
        tvProviderRole = findViewById(R.id.tvProviderRole)
        tvRent = findViewById(R.id.tvRent)
        tvLocation = findViewById(R.id.tvLocation)
        tvPreferences = findViewById(R.id.tvPreferences)
        tvOwnerNote = findViewById(R.id.tvOwnerNote)
        tvRoomError = findViewById(R.id.tvRoomError)
        btnChat = findViewById(R.id.btnChat)
        progress = findViewById(R.id.progressRoom)

        findViewById<MaterialToolbar>(R.id.toolbar).setNavigationOnClickListener { finish() }

        val providerId = intent.getStringExtra("providerId").orEmpty()
        if (providerId.isBlank()) {
            showError()
            return
        }

        val currentUid = FirebaseAuth.getInstance().currentUser?.uid
        val isOwner = currentUid == providerId
        tvOwnerNote.visibility = if (isOwner) View.VISIBLE else View.GONE
        btnChat.visibility = if (isOwner) View.GONE else View.VISIBLE

        btnChat.setOnClickListener {
            val chatIntent = Intent(this, ChatActivity::class.java)
            chatIntent.putExtra("otherUserId", providerId)
            startActivity(chatIntent)
        }

        loadRoom(providerId)
        Profiles.fetchName(db, providerId, getString(R.string.unknown_user)) { name ->
            tvProviderName.text = name
        }
        tvProviderRole.setText(R.string.room_provider)
    }

    private fun loadRoom(providerId: String) {
        progress.visibility = View.VISIBLE
        db.collection("rooms").document(providerId).get()
            .addOnSuccessListener { document ->
                progress.visibility = View.GONE
                val room = document.toObject(Room::class.java)
                if (!document.exists() || room == null || room.rent <= 0) {
                    showError()
                    return@addOnSuccessListener
                }

                val rent = NumberFormat.getIntegerInstance().format(room.rent)
                tvRent.text = getString(R.string.rent_per_month, rent)
                tvLocation.text = room.location
                tvPreferences.text = room.preferences.ifBlank {
                    getString(R.string.no_preferences)
                }
                roomContent.visibility = View.VISIBLE
                tvRoomError.visibility = View.GONE
            }
            .addOnFailureListener {
                progress.visibility = View.GONE
                showError()
            }
    }

    private fun showError() {
        progress.visibility = View.GONE
        roomContent.visibility = View.GONE
        tvRoomError.setText(R.string.error_room_not_found)
        tvRoomError.visibility = View.VISIBLE
    }
}
