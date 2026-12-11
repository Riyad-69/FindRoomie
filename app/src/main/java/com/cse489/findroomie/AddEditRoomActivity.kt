package com.cse489.findroomie

import android.os.Bundle
import android.view.View
import android.widget.ProgressBar
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.appbar.MaterialToolbar
import com.google.android.material.button.MaterialButton
import com.google.android.material.textfield.TextInputEditText
import com.google.android.material.textfield.TextInputLayout
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions

class AddEditRoomActivity : AppCompatActivity() {

    private lateinit var db: FirebaseFirestore
    private lateinit var providerId: String

    private lateinit var tilRent: TextInputLayout
    private lateinit var tilLocation: TextInputLayout
    private lateinit var tilPreferences: TextInputLayout
    private lateinit var etRent: TextInputEditText
    private lateinit var etLocation: TextInputEditText
    private lateinit var etPreferences: TextInputEditText
    private lateinit var btnSave: MaterialButton
    private lateinit var progress: ProgressBar

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_add_edit_room)

        val uid = FirebaseAuth.getInstance().currentUser?.uid
        if (uid == null) {
            finish()
            return
        }
        providerId = uid
        db = FirebaseFirestore.getInstance()

        tilRent = findViewById(R.id.tilRent)
        tilLocation = findViewById(R.id.tilLocation)
        tilPreferences = findViewById(R.id.tilPreferences)
        etRent = findViewById(R.id.etRent)
        etLocation = findViewById(R.id.etLocation)
        etPreferences = findViewById(R.id.etPreferences)
        btnSave = findViewById(R.id.btnSaveRoom)
        progress = findViewById(R.id.progressSave)

        findViewById<MaterialToolbar>(R.id.toolbar).setNavigationOnClickListener { finish() }
        btnSave.setOnClickListener { saveRoom() }

        db.collection("rooms").document(providerId).get()
            .addOnSuccessListener { document ->
                findViewById<MaterialToolbar>(R.id.toolbar).setTitle(
                    if (document.exists()) R.string.edit_listing else R.string.new_listing
                )
                if (document.exists()) {
                    etRent.setText(document.getLong("rent")?.toString().orEmpty())
                    etLocation.setText(document.getString("location").orEmpty())
                    etPreferences.setText(document.getString("preferences").orEmpty())
                }
            }
    }

    private fun saveRoom() {
        tilRent.error = null
        tilLocation.error = null
        tilPreferences.error = null

        val rentText = etRent.text?.toString()?.trim().orEmpty()
        val location = etLocation.text?.toString()?.trim().orEmpty()
        val preferences = etPreferences.text?.toString()?.trim().orEmpty()

        val rent = Validation.parseRent(rentText)
        var valid = true
        if (rent == null) {
            tilRent.error = getString(R.string.error_rent)
            valid = false
        }
        if (!Validation.isValidLocation(location)) {
            tilLocation.error = getString(R.string.error_location)
            valid = false
        }
        if (!Validation.isValidPreferences(preferences)) {
            tilPreferences.error = getString(R.string.error_preferences)
            valid = false
        }
        if (!valid || rent == null) return

        setLoading(true)
        val roomData = mapOf(
            "rent" to rent,
            "location" to location,
            "preferences" to preferences,
            "providerId" to providerId,
            "updatedAt" to FieldValue.serverTimestamp()
        )

        db.collection("rooms").document(providerId)
            .set(roomData, SetOptions.merge())
            .addOnSuccessListener {
                setLoading(false)
                Toast.makeText(this, R.string.room_saved, Toast.LENGTH_SHORT).show()
                finish()
            }
            .addOnFailureListener {
                setLoading(false)
                Toast.makeText(this, R.string.error_generic, Toast.LENGTH_LONG).show()
            }
    }

    private fun setLoading(loading: Boolean) {
        progress.visibility = if (loading) View.VISIBLE else View.GONE
        btnSave.isEnabled = !loading
        btnSave.text = getString(if (loading) R.string.saving else R.string.save_room)
    }
}
