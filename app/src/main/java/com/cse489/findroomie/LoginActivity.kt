package com.cse489.findroomie

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.view.inputmethod.EditorInfo
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.button.MaterialButton
import com.google.android.material.textfield.TextInputEditText
import com.google.android.material.textfield.TextInputLayout
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

class LoginActivity : AppCompatActivity() {

    private lateinit var auth: FirebaseAuth
    private lateinit var db: FirebaseFirestore

    private lateinit var tilEmail: TextInputLayout
    private lateinit var tilPassword: TextInputLayout
    private lateinit var etEmail: TextInputEditText
    private lateinit var etPassword: TextInputEditText
    private lateinit var btnLogin: MaterialButton
    private lateinit var progress: ProgressBar

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_login)

        auth = FirebaseAuth.getInstance()
        db = FirebaseFirestore.getInstance()

        tilEmail = findViewById(R.id.tilEmail)
        tilPassword = findViewById(R.id.tilPassword)
        etEmail = findViewById(R.id.etEmail)
        etPassword = findViewById(R.id.etPassword)
        btnLogin = findViewById(R.id.btnLogin)
        progress = findViewById(R.id.progressLogin)

        findViewById<TextView>(R.id.tvSignup).setOnClickListener {
            startActivity(Intent(this, SignupActivity::class.java))
        }
        findViewById<TextView>(R.id.tvForgotPassword).setOnClickListener {
            sendPasswordReset()
        }
        btnLogin.setOnClickListener { attemptLogin() }
        etPassword.setOnEditorActionListener { _, actionId, _ ->
            if (actionId == EditorInfo.IME_ACTION_DONE) {
                attemptLogin()
                true
            } else {
                false
            }
        }

        auth.currentUser?.let { routeToDashboard(it.uid) }
    }

    private fun attemptLogin() {
        tilEmail.error = null
        tilPassword.error = null

        val email = etEmail.text?.toString()?.trim().orEmpty()
        val password = etPassword.text?.toString().orEmpty()

        var valid = true
        if (!Validation.isValidEmail(email)) {
            tilEmail.error = getString(R.string.error_invalid_email)
            valid = false
        }
        if (password.isEmpty()) {
            tilPassword.error = getString(R.string.error_password_required)
            valid = false
        }
        if (!valid) return

        setLoading(true)
        auth.signInWithEmailAndPassword(email, password)
            .addOnSuccessListener { result ->
                val uid = result.user?.uid
                if (uid == null) {
                    setLoading(false)
                    showError(getString(R.string.error_generic))
                } else {
                    routeToDashboard(uid)
                }
            }
            .addOnFailureListener { error ->
                setLoading(false)
                showError(AuthMessages.forError(this, error))
            }
    }

    private fun routeToDashboard(uid: String) {
        setLoading(true)
        db.collection("users").document(uid).get()
            .addOnSuccessListener { document ->
                val role = document.getString("role")
                if (role != "client" && role != "provider") {
                    auth.signOut()
                    setLoading(false)
                    showError(getString(R.string.error_missing_profile))
                    return@addOnSuccessListener
                }

                Profiles.ensurePublicProfile(db, uid)
                val target = if (role == "client") {
                    ClientDashboardActivity::class.java
                } else {
                    ProviderDashboardActivity::class.java
                }
                startActivity(Intent(this, target))
                finish()
            }
            .addOnFailureListener { error ->
                setLoading(false)
                showError(AuthMessages.forError(this, error))
            }
    }

    private fun sendPasswordReset() {
        val email = etEmail.text?.toString()?.trim().orEmpty()
        if (!Validation.isValidEmail(email)) {
            tilEmail.error = getString(R.string.error_invalid_email)
            return
        }

        tilEmail.error = null
        setLoading(true)
        auth.sendPasswordResetEmail(email)
            .addOnSuccessListener {
                setLoading(false)
                Toast.makeText(this, R.string.reset_email_sent, Toast.LENGTH_LONG).show()
            }
            .addOnFailureListener { error ->
                setLoading(false)
                showError(AuthMessages.forError(this, error))
            }
    }

    private fun setLoading(loading: Boolean) {
        progress.visibility = if (loading) View.VISIBLE else View.GONE
        btnLogin.isEnabled = !loading
        btnLogin.text = getString(if (loading) R.string.please_wait else R.string.login)
    }

    private fun showError(message: String) {
        Toast.makeText(this, message, Toast.LENGTH_LONG).show()
    }
}
