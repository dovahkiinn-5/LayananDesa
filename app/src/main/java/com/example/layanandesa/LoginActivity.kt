package com.example.layanandesa

import android.content.Intent
import android.os.Bundle
import android.view.inputmethod.EditorInfo
import android.widget.CheckBox
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import android.widget.Button
import com.google.firebase.database.*

class LoginActivity : AppCompatActivity() {

    private lateinit var etNik: EditText
    private lateinit var etPassword: EditText
    private lateinit var btnLogin: Button
    private lateinit var txtRegister: TextView
    private lateinit var txtForgot: TextView
    private lateinit var cbRememberMe: CheckBox

    private lateinit var akunRef: DatabaseReference

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_login)

        etNik = findViewById(R.id.etNik)
        etPassword = findViewById(R.id.etPassword)
        btnLogin = findViewById(R.id.btnLogin)
        txtRegister = findViewById(R.id.txtRegister)
        txtForgot = findViewById(R.id.txtForgot)
        cbRememberMe = findViewById(R.id.cbRememberMe)

        akunRef = FirebaseDatabase.getInstance()
            .getReference("akun")

        btnLogin.setOnClickListener {
            login()
        }

        etPassword.setOnEditorActionListener { _, actionId, _ ->

            if (actionId == EditorInfo.IME_ACTION_DONE ||
                actionId == EditorInfo.IME_ACTION_GO ||
                actionId == EditorInfo.IME_ACTION_SEND
            ) {
                login()
                true
            } else {
                false
            }
        }

        txtRegister.setOnClickListener {
            startActivity(
                Intent(this, RegisterActivity::class.java)
            )
        }

        txtForgot.setOnClickListener {

            AlertDialog.Builder(this)
                .setTitle("Informasi")
                .setMessage("Fitur ini belum diselesaikan.")
                .setPositiveButton("OK", null)
                .show()
        }
    }

    private fun login() {

        val nik = etNik.text.toString().trim()
        val password = etPassword.text.toString().trim()

        if (nik.isEmpty()) {
            etNik.error = "NIK wajib diisi"
            return
        }

        if (password.isEmpty()) {
            etPassword.error = "Password wajib diisi"
            return
        }

        akunRef.child(nik)
            .addListenerForSingleValueEvent(object : ValueEventListener {

                override fun onDataChange(snapshot: DataSnapshot) {

                    if (!snapshot.exists()) {

                        Toast.makeText(
                            this@LoginActivity,
                            "Akun tidak ditemukan",
                            Toast.LENGTH_SHORT
                        ).show()

                        return
                    }

                    val dbPassword =
                        snapshot.child("password")
                            .getValue(String::class.java)

                    if (password != dbPassword) {

                        Toast.makeText(
                            this@LoginActivity,
                            "Password salah",
                            Toast.LENGTH_SHORT
                        ).show()

                        return
                    }

                    val pref =
                        getSharedPreferences(
                            "user_session",
                            MODE_PRIVATE
                        )

                    pref.edit()
                        .putString("nik", nik)
                        .putBoolean(
                            "remember_me",
                            cbRememberMe.isChecked
                        )
                        .apply()

                    Toast.makeText(
                        this@LoginActivity,
                        "Login berhasil",
                        Toast.LENGTH_SHORT
                    ).show()

                    startActivity(
                        Intent(
                            this@LoginActivity,
                            MainActivity::class.java
                        )
                    )

                    finish()
                }

                override fun onCancelled(error: DatabaseError) {

                    Toast.makeText(
                        this@LoginActivity,
                        error.message,
                        Toast.LENGTH_SHORT
                    ).show()
                }
            })
    }
}