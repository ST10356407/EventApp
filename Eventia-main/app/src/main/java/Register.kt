package com.example.eventplanner

import android.content.Intent
import android.os.Bundle
import android.widget.*
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.example.eventplanner.com.example.eventplanner.models.User
import com.google.android.material.textfield.TextInputEditText
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.database.FirebaseDatabase
import com.google.android.gms.auth.api.signin.GoogleSignIn
import com.google.android.gms.auth.api.signin.GoogleSignInClient
import com.google.android.gms.auth.api.signin.GoogleSignInOptions
import com.google.android.gms.common.api.ApiException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

class RegisterActivity : AppCompatActivity() {

    private lateinit var usernameEditText: TextInputEditText
    private lateinit var emailEditText: TextInputEditText
    private lateinit var passwordEditText: TextInputEditText
    private lateinit var registerButton: Button
    private lateinit var backToLoginText: TextView
    private lateinit var ageEditText: TextInputEditText
    private lateinit var googleSignInButton: Button
    private lateinit var firstNameEditText: TextInputEditText
    private lateinit var lastNameEditText: TextInputEditText

    private lateinit var firebaseAuth: FirebaseAuth
    private lateinit var googleSignInClient: GoogleSignInClient

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.fragment_register)

        // Initialize Firebase
        firebaseAuth = FirebaseAuth.getInstance()

        // Bind UI elements
        usernameEditText = findViewById(R.id.etUsername)
        firstNameEditText = findViewById(R.id.et_first_name)
        lastNameEditText = findViewById(R.id.et_last_name)
        emailEditText = findViewById(R.id.etEmail)
        passwordEditText = findViewById(R.id.etPassword)
        registerButton = findViewById(R.id.btnRegister)
        backToLoginText = findViewById(R.id.tvAlreadyAccount)
        googleSignInButton = findViewById(R.id.btnGoogleLogin)
        ageEditText = findViewById(R.id.etAge)

        setupGoogleSignIn()
        setupListeners()
    }

    private fun setupGoogleSignIn() {
        val gso = GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN)
            .requestIdToken(getString(R.string.default_web_client_id))
            .requestEmail()
            .build()
        googleSignInClient = GoogleSignIn.getClient(this, gso)
    }

    private val googleSignInLauncher =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
            val task = GoogleSignIn.getSignedInAccountFromIntent(result.data)
            try {
                val account = task.getResult(ApiException::class.java)!!
                firebaseAuthWithGoogle(account.idToken!!)
            } catch (e: ApiException) {
                Toast.makeText(this, "Google sign-in failed", Toast.LENGTH_SHORT).show()
            }
        }

    private fun setupListeners() {
        registerButton.setOnClickListener {
            val username = usernameEditText.text.toString().trim()
            val email = emailEditText.text.toString().trim()
            val password = passwordEditText.text.toString().trim()
            val age = ageEditText.text.toString().trim().toIntOrNull() ?: 0

            if (username.isEmpty() || email.isEmpty() || password.isEmpty()) {
                Toast.makeText(this, "Please enter all fields", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            if (!isValidPassword(password)) {
                passwordEditText.error =
                    "Password must be at least 6 characters, include uppercase, lowercase, number"
                return@setOnClickListener
            }

            lifecycleScope.launch {
                registerUser(username, email, password, age)
            }
        }

        backToLoginText.setOnClickListener {
            startActivity(Intent(this, Login::class.java))
            finish()
        }

        googleSignInButton.setOnClickListener { signInWithGoogle() }
    }

    private fun signInWithGoogle() {
        val intent = googleSignInClient.signInIntent
        googleSignInLauncher.launch(intent)
    }

    private fun firebaseAuthWithGoogle(idToken: String) {
        lifecycleScope.launch {
            try {
                val credential = GoogleAuthProvider.getCredential(idToken, null)
                val authResult = firebaseAuth.signInWithCredential(credential).await()
                val user = authResult.user!!
                val parts = (user.displayName ?: "").split(" ")
                val newUser = User(
                    username = user.displayName ?: "User",
                    name = parts.getOrNull(0) ?: "",
                    surname = parts.getOrNull(1) ?: "",
                    email = user.email ?: "",
                    uid = user.uid,
                    age = 0
                )
                withContext(Dispatchers.IO) {
                    FirebaseDatabase.getInstance().getReference("users")
                        .child(user.uid)
                        .setValue(newUser).await()
                }
                Toast.makeText(this@RegisterActivity, "Welcome ${user.displayName}", Toast.LENGTH_SHORT).show()
                startActivity(Intent(this@RegisterActivity, Login::class.java))
                finish()
            } catch (e: Exception) {
                Toast.makeText(this@RegisterActivity, "Google auth failed: ${e.message}", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private suspend fun registerUser(username: String, email: String, password: String, age: Int) {
        try {
            val authResult = withContext(Dispatchers.IO) {
                firebaseAuth.createUserWithEmailAndPassword(email, password).await()
            }
            val currentUser = authResult.user!!
            val newUser = User(
                username = username,
                name = firstNameEditText.text.toString(),
                surname = lastNameEditText.text.toString(),
                email = currentUser.email ?: "",
                uid = currentUser.uid,
                age = age
            )
            withContext(Dispatchers.IO) {
                FirebaseDatabase.getInstance().getReference("users")
                    .child(currentUser.uid)
                    .setValue(newUser).await()
            }
            Toast.makeText(this@RegisterActivity, "Registration successful", Toast.LENGTH_SHORT).show()
            startActivity(Intent(this@RegisterActivity, Login::class.java))
            finish()
        } catch (e: Exception) {
            Toast.makeText(this@RegisterActivity, "Registration failed: ${e.message}", Toast.LENGTH_SHORT).show()
        }
    }

    companion object {
        private fun isValidPassword(password: String): Boolean {
            val regex = Regex("^(?=.*[a-z])(?=.*[A-Z])(?=.*\\d).{6,}$")
            return regex.matches(password)
        }
    }
}
