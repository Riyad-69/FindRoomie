package com.cse489.findroomie

import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions

/**
 * `users/{uid}` is private (owner-only). Other people only ever read the
 * display name and role from `public_profiles/{uid}`.
 */
object Profiles {
    fun ensurePublicProfile(
        db: FirebaseFirestore,
        uid: String,
        onComplete: (() -> Unit)? = null
    ) {
        db.collection("users").document(uid).get()
            .addOnSuccessListener { document ->
                val name = document.getString("name")
                val role = document.getString("role")
                if (name.isNullOrBlank() || (role != "client" && role != "provider")) {
                    onComplete?.invoke()
                    return@addOnSuccessListener
                }
                db.collection("public_profiles").document(uid)
                    .set(
                        mapOf("uid" to uid, "name" to name, "role" to role),
                        SetOptions.merge()
                    )
                    .addOnCompleteListener { onComplete?.invoke() }
            }
            .addOnFailureListener { onComplete?.invoke() }
    }

    fun fetchName(
        db: FirebaseFirestore,
        uid: String,
        fallback: String,
        onResult: (String) -> Unit
    ) {
        db.collection("public_profiles").document(uid).get()
            .addOnSuccessListener { document ->
                val name = document.getString("name")
                onResult(if (name.isNullOrBlank()) fallback else name)
            }
            .addOnFailureListener { onResult(fallback) }
    }
}
