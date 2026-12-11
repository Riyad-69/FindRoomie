package com.cse489.findroomie

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.ProgressBar
import android.widget.RadioGroup
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.button.MaterialButton
import com.google.android.material.textfield.TextInputEditText
import com.google.android.material.textfield.TextInputLayout
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

class SignupActivity : AppCompatActivity() {

    private lateinit var auth: FirebaseAuth
    private lateinit var db: FirebaseFirestore

    private lateinit var tilName: TextInputLayout
    private lateinit var tilEmail: TextInputLayout
    private lateinit var tilPassword: TextInputLayout
    private lateinit var tilConfirmPassword: TextInputLayout
    private lateinit var etName: TextInputEditText
    private lateinit var etEmail: TextInputEditText
    private lateinit var etPassword: TextInputEditText
    private lateinit var etConfirmPassword: TextInputEditText
    private lateinit var rgRole: RadioGroup
    private lateinit var btnSignup: MaterialButton
    private lateinit var progress: ProgressBar

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_signup)

        auth = FirebaseAuth.getInstance()
        db = FirebaseFirestore.getInstance()

        tilName = findViewById(R.id.tilName)
        tilEmail = findViewById(R.id.tilEmail)
        tilPassword = findViewById(R.id.tilPassword)
        tilConfirmPassword = findViewById(R.id.tilConfirmPassword)
        etName = findViewById(R.id.etName)
        etEmail = findViewById(R.id.etEmail)
        etPassword = findViewById(R.id.etPassword)
        etConfirmPassword = findViewById(R.id.etConfirmPassword)
        rgRole = findViewById(R.id.rgRole)
        btnSignup = findViewById(R.id.btnSignup)
        progress = findViewById(R.id.progressSignup)

        findViewById<TextView>(R.id.tvLogin).setOnClickListener { finish() }
        btnSignup.setOnClickListener { attemptSignup() }
    }

    private fun attemptSignup() {
        clearErrors()

        val name = etName.text?.toString()?.trim().orEmpty()
        val email = etEmail.text?.toString()?.trim().orEmpty()
        val password = etPassword.text?.toString().orEmpty()
        val confirmPassword = etConfirmPassword.text?.toString().orEmpty()
        val selectedRoleId = rgRole.checkedRadioButtonId

        var valid = true
        if (!Validation.isValidName(name)) {
            tilName.error = getString(R.string.error_name_short)
            valid = false
        }
        if (!Validation.isValidEmail(email)) {
            tilEmail.error = getString(R.string.error_invalid_email)
            valid = false
        }
        if (!Validation.isValidPassword(password)) {
            tilPassword.error = getString(R.string.error_password_short)
            valid = false
        }
        if (password != confirmPassword) {
            tilConfirmPassword.error = getString(R.string.error_passwords_mismatch)
            valid = false
        }
        if (selectedRoleId != R.id.rbClient && selectedRoleId != R.id.rbProvider) {
            Toast.makeText(this, R.string.error_role_required, Toast.LENGTH_LONG).show()
            valid = false
        }
        if (!valid) return

        val role = if (selectedRoleId == R.id.rbClient) "client" else "provider"

        setLoading(true)
        auth.createUserWithEmailAndPassword(email, password)
            .addOnSuccessListener { result ->
                val user = result.user
                val uid = user?.uid
                if (user == null || uid == null) {
                    setLoading(false)
                    showError(getString(R.string.error_generic))
                    return@addOnSuccessListener
                }

                val userDocument = mapOf(
                    "uid" to uid,
                    "name" to name,
                    "email" to email,
                    "role" to role,
                    "createdAt" to System.currentTimeMillis()
                )
                val publicDocument = mapOf(
                    "uid" to uid,
                    "name" to name,
                    "role" to role
                )

                val batch = db.batch()
                batch.set(db.collection("users").document(uid), userDocument)
                batch.set(db.collection("public_profiles").document(uid), publicDocument)
                batch.commit()
                    .addOnSuccessListener {
                        setLoading(false)
                        Toast.makeText(this, R.string.account_created, Toast.LENGTH_SHORT).show()
                        val target = if (role == "client") {
                            ClientDashboardActivity::class.java
                        } else {
                            ProviderDashboardActivity::class.java
                        }
                        val intent = Intent(this, target)
                        intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                        startActivity(intent)
                        finish()
                    }
                    .addOnFailureListener {
                        setLoading(false)
                        // Do not leave a half-created account signed in.
                        user.delete()
                        auth.signOut()
                        showError(getString(R.string.error_save_profile))
                    }
            }
            .addOnFailureListener { error ->
                setLoading(false)
                showError(AuthMessages.forError(this, error))
            }
    }

    private fun clearErrors() {
        tilName.error = null
        tilEmail.error = null
        tilPassword.error = null
        tilConfirmPassword.error = null
    }

    private fun setLoading(loading: Boolean) {
        progress.visibility = if (loading) View.VISIBLE else View.GONE
        btnSignup.isEnabled = !loading
        btnSignup.text = getString(if (loading) R.string.please_wait else R.string.signup)
    }

    private fun showError(message: String) {
        Toast.makeText(this, message, Toast.LENGTH_LONG).show()
    }
}
