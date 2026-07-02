package com.example.layanandesa

import android.os.Bundle
import com.example.layanandesa.Model.Akun
import android.text.InputType
import android.view.View
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.database.*

class RegisterActivity : AppCompatActivity() {

    private lateinit var etNik: EditText
    private lateinit var etPassword: EditText
    private lateinit var etConfirmPassword: EditText
    private lateinit var etPhone: EditText
    private lateinit var etEmail: EditText

    private lateinit var btnCheckNik: Button
    private lateinit var btnRegister: Button

    private lateinit var tvNikInfo: TextView
    private lateinit var txtTogglePrivacy: TextView
    private lateinit var txtPrivacy: TextView

    private lateinit var cbAgreement: CheckBox

    private lateinit var btnShowPassword: ImageButton
    private lateinit var btnShowConfirmPassword: ImageButton

    private lateinit var db: FirebaseDatabase

    private var namaPenduduk = ""
    private var nikValid = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_register)

        db = FirebaseDatabase.getInstance()

        etNik = findViewById(R.id.etNik)
        etPassword = findViewById(R.id.etPassword)
        etConfirmPassword = findViewById(R.id.etConfirmPassword)
        etPhone = findViewById(R.id.etPhone)
        etEmail = findViewById(R.id.etEmail)

        btnCheckNik = findViewById(R.id.btnCheckNik)
        btnRegister = findViewById(R.id.btnRegister)

        tvNikInfo = findViewById(R.id.tvNikInfo)

        txtTogglePrivacy = findViewById(R.id.txtTogglePrivacy)
        txtPrivacy = findViewById(R.id.txtPrivacy)

        cbAgreement = findViewById(R.id.cbAgreement)

        btnShowPassword = findViewById(R.id.btnShowPassword)
        btnShowConfirmPassword = findViewById(R.id.btnShowConfirmPassword)

        txtTogglePrivacy.setOnClickListener {

            if (txtPrivacy.visibility == View.GONE) {
                txtPrivacy.visibility = View.VISIBLE
                txtTogglePrivacy.text =
                    "▼ Kebijakan Privasi & Syarat Penggunaan"
            } else {
                txtPrivacy.visibility = View.GONE
                txtTogglePrivacy.text =
                    "▶ Kebijakan Privasi & Syarat Penggunaan"
            }
        }

        cbAgreement.setOnCheckedChangeListener { _, isChecked ->
            btnRegister.isEnabled = isChecked
        }

        btnShowPassword.setOnClickListener {
            togglePassword(etPassword)
        }

        btnShowConfirmPassword.setOnClickListener {
            togglePassword(etConfirmPassword)
        }

        btnCheckNik.setOnClickListener {
            cekNik()
        }

        btnRegister.setOnClickListener {
            registerAkun()
        }
    }

    private fun togglePassword(editText: EditText) {

        if (editText.inputType ==
            (InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD)
        ) {

            editText.inputType =
                InputType.TYPE_CLASS_TEXT or
                        InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD

        } else {

            editText.inputType =
                InputType.TYPE_CLASS_TEXT or
                        InputType.TYPE_TEXT_VARIATION_PASSWORD
        }

        editText.setSelection(editText.text.length)
    }

    private fun cekNik() {

        val nik = etNik.text.toString().trim()

        if (nik.isEmpty()) {
            Toast.makeText(this, "Masukkan NIK", Toast.LENGTH_SHORT).show()
            return
        }

        db.getReference("penduduk")
            .child(nik)
            .addListenerForSingleValueEvent(object : ValueEventListener {

                override fun onDataChange(snapshot: DataSnapshot) {

                    if (snapshot.exists()) {

                        namaPenduduk =
                            snapshot.child("nama").getValue(String::class.java)
                                ?: ""

                        nikValid = true

                        tvNikInfo.text =
                            "✓ NIK ditemukan\nNama: $namaPenduduk"

                    } else {

                        nikValid = false

                        tvNikInfo.text =
                            "✗ NIK tidak ditemukan"
                    }
                }

                override fun onCancelled(error: DatabaseError) {

                    Toast.makeText(
                        this@RegisterActivity,
                        error.message,
                        Toast.LENGTH_SHORT
                    ).show()
                }
            })
    }

    private fun registerAkun() {

        if (!nikValid) {
            Toast.makeText(
                this,
                "Cek NIK terlebih dahulu",
                Toast.LENGTH_SHORT
            ).show()
            return
        }

        val nik = etNik.text.toString().trim()
        val password = etPassword.text.toString().trim()
        val confirm = etConfirmPassword.text.toString().trim()
        val phone = etPhone.text.toString().trim()
        val email = etEmail.text.toString().trim()

        if (password != confirm) {

            Toast.makeText(
                this,
                "Password tidak sama",
                Toast.LENGTH_SHORT
            ).show()

            return
        }

        val akun = Akun(
            nik = nik,
            nama = namaPenduduk,
            password = password,
            email = email,
            phone = phone
        )

        db.getReference("akun")
            .child(nik)
            .get()
            .addOnSuccessListener { snapshot ->

                if (snapshot.exists()) {

                    Toast.makeText(
                        this,
                        "Akun sudah terdaftar",
                        Toast.LENGTH_SHORT
                    ).show()

                    return@addOnSuccessListener
                }

                val akun = Akun(
                    nik = nik,
                    nama = namaPenduduk,
                    password = password,
                    email = email,
                    phone = phone
                )

                db.getReference("akun")
                    .child(nik)
                    .setValue(akun)
                    .addOnSuccessListener {

                        Toast.makeText(
                            this,
                            "Registrasi berhasil",
                            Toast.LENGTH_SHORT
                        ).show()

                        finish()
                    }
                    .addOnFailureListener {

                        Toast.makeText(
                            this,
                            "Registrasi gagal",
                            Toast.LENGTH_SHORT
                        ).show()
                    }
            }
            .addOnFailureListener {

                Toast.makeText(
                    this,
                    "Gagal memeriksa akun",
                    Toast.LENGTH_SHORT
                ).show()
            }
    }
}