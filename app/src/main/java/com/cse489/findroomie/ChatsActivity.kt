package com.cse489.findroomie

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.ProgressBar
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.appbar.MaterialToolbar
import com.google.android.material.button.MaterialButton
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

class ChatsActivity : AppCompatActivity() {

    private lateinit var db: FirebaseFirestore
    private lateinit var uid: String
    private lateinit var adapter: ChatListAdapter

    private val chats = mutableListOf<ChatItem>()
    private val nameCache = mutableMapOf<String, String>()

    private lateinit var emptyState: View
    private lateinit var tvEmpty: TextView
    private lateinit var btnRetry: MaterialButton
    private lateinit var progress: ProgressBar

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_chats)

        val currentUid = FirebaseAuth.getInstance().currentUser?.uid
        if (currentUid == null) {
            goToLogin()
            return
        }
        uid = currentUid
        db = FirebaseFirestore.getInstance()

        emptyState = findViewById(R.id.emptyState)
        tvEmpty = findViewById(R.id.tvEmpty)
        btnRetry = findViewById(R.id.btnRetry)
        progress = findViewById(R.id.progressChats)

        adapter = ChatListAdapter(chats) { chat ->
            val intent = Intent(this, ChatActivity::class.java)
            intent.putExtra("otherUserId", chat.otherUserId)
            startActivity(intent)
        }
        val rvChats = findViewById<RecyclerView>(R.id.rvChats)
        rvChats.layoutManager = LinearLayoutManager(this)
        rvChats.adapter = adapter

        findViewById<MaterialToolbar>(R.id.toolbar).setNavigationOnClickListener { finish() }
        btnRetry.setOnClickListener { loadChats() }
    }

    override fun onResume() {
        super.onResume()
        if (::db.isInitialized) loadChats()
    }

    private fun loadChats() {
        progress.visibility = View.VISIBLE
        emptyState.visibility = View.GONE
        btnRetry.visibility = View.GONE

        db.collection("chats")
            .whereArrayContains("participants", uid)
            .get()
            .addOnSuccessListener { result ->
                chats.clear()
                for (document in result.documents) {
                    val participants = (document.get("participants") as? List<*>)
                        ?.mapNotNull { it as? String }
                        ?: continue
                    val otherUserId = ChatIds.otherParticipant(participants, uid) ?: continue
                    chats.add(
                        ChatItem(
                            chatId = document.id,
                            otherUserId = otherUserId,
                            otherUserName = nameCache[otherUserId].orEmpty(),
                            lastMessage = document.getString("lastMessage").orEmpty(),
                            lastMessageAt = document.getLong("lastMessageAt") ?: 0L
                        )
                    )
                }
                chats.sortByDescending { it.lastMessageAt }
                adapter.notifyDataSetChanged()
                progress.visibility = View.GONE

                if (chats.isEmpty()) {
                    tvEmpty.setText(R.string.empty_chats)
                    emptyState.visibility = View.VISIBLE
                } else {
                    emptyState.visibility = View.GONE
                    loadMissingNames()
                }
            }
            .addOnFailureListener {
                progress.visibility = View.GONE
                chats.clear()
                adapter.notifyDataSetChanged()
                tvEmpty.setText(R.string.error_load_chats)
                emptyState.visibility = View.VISIBLE
                btnRetry.visibility = View.VISIBLE
            }
    }

    private fun loadMissingNames() {
        val missing = chats.map { it.otherUserId }
            .distinct()
            .filter { !nameCache.containsKey(it) }

        for (userId in missing) {
            Profiles.fetchName(db, userId, getString(R.string.unknown_user)) { name ->
                nameCache[userId] = name
                var changed = false
                chats.filter { it.otherUserId == userId }.forEach {
                    it.otherUserName = name
                    changed = true
                }
                if (changed) adapter.notifyDataSetChanged()
            }
        }
    }

    private fun goToLogin() {
        val intent = Intent(this, LoginActivity::class.java)
        intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        startActivity(intent)
        finish()
    }
}
