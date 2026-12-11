package com.cse489.findroomie

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.button.MaterialButton
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import java.text.NumberFormat

class ProviderDashboardActivity : AppCompatActivity() {

    private lateinit var db: FirebaseFirestore
    private lateinit var uid: String

    private lateinit var tvRoomStatus: TextView
    private lateinit var tvRoomSummary: TextView
    private lateinit var tvNoRoomHint: TextView
    private lateinit var btnAddEditRoom: MaterialButton
    private lateinit var btnDeleteRoom: MaterialButton
    private lateinit var progress: ProgressBar

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_provider_dashboard)

        val currentUid = FirebaseAuth.getInstance().currentUser?.uid
        if (currentUid == null) {
            goToLogin()
            return
        }
        uid = currentUid
        db = FirebaseFirestore.getInstance()

        tvRoomStatus = findViewById(R.id.tvRoomStatus)
        tvRoomSummary = findViewById(R.id.tvRoomSummary)
        tvNoRoomHint = findViewById(R.id.tvNoRoomHint)
        btnAddEditRoom = findViewById(R.id.btnAddEditRoom)
        btnDeleteRoom = findViewById(R.id.btnDeleteRoom)
        progress = findViewById(R.id.progressProvider)

        btnAddEditRoom.setOnClickListener {
            startActivity(Intent(this, AddEditRoomActivity::class.java))
        }
        btnDeleteRoom.setOnClickListener { confirmDelete() }
        findViewById<MaterialButton>(R.id.btnMessages).setOnClickListener {
            startActivity(Intent(this, ChatsActivity::class.java))
        }
        findViewById<MaterialButton>(R.id.btnLogout).setOnClickListener {
            confirmLogout()
        }

        Profiles.fetchName(db, uid, getString(R.string.unknown_user)) { name ->
            findViewById<TextView>(R.id.tvGreeting).text =
                getString(R.string.greeting, name)
        }
    }

    override fun onResume() {
        super.onResume()
        if (::db.isInitialized) loadRoom()
    }

    private fun loadRoom() {
        progress.visibility = View.VISIBLE
        db.collection("rooms").document(uid).get()
            .addOnSuccessListener { document ->
                progress.visibility = View.GONE
                val room = document.toObject(Room::class.java)
                if (room != null && room.rent > 0) {
                    val rent = NumberFormat.getIntegerInstance().format(room.rent)
                    tvRoomStatus.text = getString(R.string.room_live)
                    tvRoomSummary.text = getString(R.string.room_summary, getString(
                        R.string.rent_per_month,
                        rent
                    ), room.location)
                    tvNoRoomHint.visibility = View.GONE
                    btnAddEditRoom.setText(R.string.edit_room)
                    btnDeleteRoom.isEnabled = true
                } else {
                    tvRoomStatus.text = getString(R.string.no_room_yet)
                    tvRoomSummary.text = ""
                    tvNoRoomHint.visibility = View.VISIBLE
                    btnAddEditRoom.setText(R.string.list_a_room)
                    btnDeleteRoom.isEnabled = false
                }
            }
            .addOnFailureListener {
                progress.visibility = View.GONE
                Toast.makeText(this, R.string.error_load_rooms, Toast.LENGTH_LONG).show()
            }
    }

    private fun confirmDelete() {
        MaterialAlertDialogBuilder(this)
            .setTitle(R.string.delete_room_title)
            .setMessage(R.string.delete_room_message)
            .setNegativeButton(R.string.cancel, null)
            .setPositiveButton(R.string.delete) { _, _ ->
                db.collection("rooms").document(uid).delete()
                    .addOnSuccessListener {
                        Toast.makeText(this, R.string.room_deleted, Toast.LENGTH_SHORT).show()
                        loadRoom()
                    }
                    .addOnFailureListener {
                        Toast.makeText(this, R.string.delete_failed, Toast.LENGTH_LONG).show()
                    }
            }
            .show()
    }

    private fun confirmLogout() {
        MaterialAlertDialogBuilder(this)
            .setTitle(R.string.logout_title)
            .setMessage(R.string.logout_message)
            .setNegativeButton(R.string.cancel, null)
            .setPositiveButton(R.string.logout) { _, _ ->
                FirebaseAuth.getInstance().signOut()
                goToLogin()
            }
            .show()
    }

    private fun goToLogin() {
        val intent = Intent(this, LoginActivity::class.java)
        intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        startActivity(intent)
        finish()
    }
}
