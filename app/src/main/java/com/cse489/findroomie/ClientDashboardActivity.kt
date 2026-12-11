package com.cse489.findroomie

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.button.MaterialButton
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.textfield.TextInputEditText
import com.google.android.material.textfield.TextInputLayout
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

class ClientDashboardActivity : AppCompatActivity() {

    private lateinit var db: FirebaseFirestore
    private lateinit var adapter: RoomAdapter

    private val allRooms = mutableListOf<Room>()
    private var locationFilter: String = ""
    private var maxRentFilter: Int? = null

    private lateinit var etLocationFilter: TextInputEditText
    private lateinit var etBudgetFilter: TextInputEditText
    private lateinit var tilBudget: TextInputLayout
    private lateinit var tvRoomCount: TextView
    private lateinit var tvEmpty: TextView
    private lateinit var emptyState: View
    private lateinit var btnRetry: MaterialButton
    private lateinit var progress: ProgressBar

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_client_dashboard)

        val uid = FirebaseAuth.getInstance().currentUser?.uid
        if (uid == null) {
            goToLogin()
            return
        }

        db = FirebaseFirestore.getInstance()
        adapter = RoomAdapter(emptyList()) { room ->
            val intent = Intent(this, RoomDetailActivity::class.java)
            intent.putExtra("providerId", room.providerId)
            startActivity(intent)
        }

        val rvRooms = findViewById<RecyclerView>(R.id.rvRooms)
        rvRooms.layoutManager = LinearLayoutManager(this)
        rvRooms.adapter = adapter

        etLocationFilter = findViewById(R.id.etLocationFilter)
        etBudgetFilter = findViewById(R.id.etBudgetFilter)
        tilBudget = findViewById(R.id.tilBudget)
        tvRoomCount = findViewById(R.id.tvRoomCount)
        tvEmpty = findViewById(R.id.tvEmpty)
        emptyState = findViewById(R.id.emptyState)
        btnRetry = findViewById(R.id.btnRetry)
        progress = findViewById(R.id.progressRooms)

        findViewById<MaterialButton>(R.id.btnApplyFilter).setOnClickListener {
            applyFiltersFromInputs()
        }
        findViewById<MaterialButton>(R.id.btnClearFilters).setOnClickListener {
            etLocationFilter.setText("")
            etBudgetFilter.setText("")
            tilBudget.error = null
            locationFilter = ""
            maxRentFilter = null
            render()
        }
        btnRetry.setOnClickListener { loadRooms() }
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
        if (::db.isInitialized) loadRooms()
    }

    private fun applyFiltersFromInputs() {
        tilBudget.error = null
        val budgetText = etBudgetFilter.text?.toString()?.trim().orEmpty()
        val parsedBudget = if (budgetText.isEmpty()) null else Validation.parseRent(budgetText)

        if (budgetText.isNotEmpty() && parsedBudget == null) {
            tilBudget.error = getString(R.string.error_budget)
            return
        }

        locationFilter = etLocationFilter.text?.toString()?.trim().orEmpty()
        maxRentFilter = parsedBudget
        render()
    }

    private fun loadRooms() {
        progress.visibility = View.VISIBLE
        emptyState.visibility = View.GONE
        btnRetry.visibility = View.GONE

        db.collection("rooms")
            .orderBy("rent")
            .get()
            .addOnSuccessListener { result ->
                allRooms.clear()
                for (document in result) {
                    val room = document.toObject(Room::class.java)
                    if (room != null && room.providerId.isNotBlank() && room.rent > 0) {
                        allRooms.add(room)
                    }
                }
                progress.visibility = View.GONE
                render()
            }
            .addOnFailureListener {
                progress.visibility = View.GONE
                allRooms.clear()
                adapter.submit(emptyList())
                tvRoomCount.text = ""
                tvEmpty.text = getString(R.string.error_load_rooms)
                emptyState.visibility = View.VISIBLE
                btnRetry.visibility = View.VISIBLE
            }
    }

    private fun render() {
        val filtered = Validation.filterRooms(allRooms, locationFilter, maxRentFilter)
        adapter.submit(filtered)
        tvRoomCount.text = resources.getQuantityString(
            R.plurals.rooms_available,
            filtered.size,
            filtered.size
        )

        when {
            filtered.isEmpty() -> {
                tvEmpty.text = getString(
                    if (allRooms.isEmpty()) R.string.empty_rooms else R.string.empty_rooms_filter
                )
                emptyState.visibility = View.VISIBLE
                btnRetry.visibility = View.GONE
            }
            else -> {
                emptyState.visibility = View.GONE
                btnRetry.visibility = View.GONE
            }
        }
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
