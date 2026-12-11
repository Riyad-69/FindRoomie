package com.cse489.findroomie

import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.View
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.appbar.MaterialToolbar
import com.google.android.material.button.MaterialButton
import com.google.android.material.textfield.TextInputEditText
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.SetOptions

class ChatActivity : AppCompatActivity() {

    private lateinit var db: FirebaseFirestore
    private lateinit var chatRef: com.google.firebase.firestore.DocumentReference
    private lateinit var currentUserId: String

    private val messageList = mutableListOf<Message>()
    private lateinit var adapter: MessageAdapter
    private var messagesRegistration: ListenerRegistration? = null

    private lateinit var etMessage: TextInputEditText
    private lateinit var btnSend: MaterialButton
    private lateinit var tvChatEmpty: TextView
    private lateinit var progress: ProgressBar
    private lateinit var rvMessages: RecyclerView

    private var chatReady = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_chat)

        val uid = FirebaseAuth.getInstance().currentUser?.uid
        val otherUserId = intent.getStringExtra("otherUserId")
            ?: intent.getStringExtra("providerId")
        if (uid == null || otherUserId.isNullOrBlank() || otherUserId == uid) {
            finish()
            return
        }
        currentUserId = uid
        db = FirebaseFirestore.getInstance()

        rvMessages = findViewById(R.id.rvMessages)
        etMessage = findViewById(R.id.etMessage)
        btnSend = findViewById(R.id.btnSend)
        tvChatEmpty = findViewById(R.id.tvChatEmpty)
        progress = findViewById(R.id.progressChat)

        adapter = MessageAdapter(messageList, currentUserId)
        rvMessages.layoutManager = LinearLayoutManager(this)
        rvMessages.adapter = adapter

        findViewById<MaterialToolbar>(R.id.toolbar).setNavigationOnClickListener { finish() }

        val chatId = ChatIds.forParticipants(currentUserId, otherUserId)
        chatRef = db.collection("chats").document(chatId)

        Profiles.fetchName(db, otherUserId, getString(R.string.unknown_user)) { name ->
            findViewById<MaterialToolbar>(R.id.toolbar).title = name
        }

        btnSend.isEnabled = false
        btnSend.setOnClickListener { sendMessage() }
        etMessage.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                updateSendEnabled()
            }
            override fun afterTextChanged(s: Editable?) = Unit
        })

        ensureChat(otherUserId)
    }

    private fun ensureChat(otherUserId: String) {
        val participants = listOf(currentUserId, otherUserId).sorted()
        chatRef.set(mapOf("participants" to participants), SetOptions.merge())
            .addOnSuccessListener {
                chatReady = true
                progress.visibility = View.GONE
                attachMessageListener()
                updateSendEnabled()
            }
            .addOnFailureListener {
                progress.visibility = View.GONE
                tvChatEmpty.setText(R.string.error_chat_access)
                tvChatEmpty.visibility = View.VISIBLE
                btnSend.isEnabled = false
            }
    }

    private fun attachMessageListener() {
        messagesRegistration = chatRef.collection("messages")
            .orderBy("timestamp", Query.Direction.ASCENDING)
            .addSnapshotListener { snapshots, error ->
                if (error != null) {
                    tvChatEmpty.setText(R.string.error_chat_access)
                    tvChatEmpty.visibility = View.VISIBLE
                    return@addSnapshotListener
                }

                messageList.clear()
                snapshots?.forEach { document ->
                    document.toObject(Message::class.java)?.let { messageList.add(it) }
                }
                adapter.notifyDataSetChanged()
                tvChatEmpty.visibility =
                    if (messageList.isEmpty()) View.VISIBLE else View.GONE
                if (messageList.isNotEmpty()) {
                    rvMessages.scrollToPosition(messageList.size - 1)
                }
            }
    }

    private fun sendMessage() {
        val text = etMessage.text?.toString()?.trim().orEmpty()
        if (text.isEmpty()) return
        if (!Validation.isValidMessage(text)) {
            Toast.makeText(this, R.string.error_message_long, Toast.LENGTH_LONG).show()
            return
        }
        if (!chatReady) {
            Toast.makeText(this, R.string.error_connecting, Toast.LENGTH_SHORT).show()
            return
        }

        val now = System.currentTimeMillis()
        val message = mapOf(
            "senderId" to currentUserId,
            "text" to text,
            "timestamp" to now
        )
        val chatMeta = mapOf(
            "lastMessage" to text.take(140),
            "lastMessageAt" to now,
            "lastSenderId" to currentUserId
        )

        btnSend.isEnabled = false
        val batch = db.batch()
        batch.set(chatRef.collection("messages").document(), message)
        batch.set(chatRef, chatMeta, SetOptions.merge())
        batch.commit()
            .addOnSuccessListener {
                etMessage.setText("")
                updateSendEnabled()
            }
            .addOnFailureListener {
                updateSendEnabled()
                Toast.makeText(this, R.string.error_send_failed, Toast.LENGTH_LONG).show()
            }
    }

    private fun updateSendEnabled() {
        btnSend.isEnabled = chatReady && !etMessage.text.isNullOrBlank()
    }

    override fun onDestroy() {
        messagesRegistration?.remove()
        super.onDestroy()
    }
}
