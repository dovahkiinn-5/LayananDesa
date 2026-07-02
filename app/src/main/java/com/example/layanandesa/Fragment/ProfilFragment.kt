package com.example.layanandesa.Fragment

import android.app.AlertDialog
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.os.Bundle
import android.util.Base64
import android.util.Log
import android.view.View
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.fragment.app.Fragment
import com.example.layanandesa.LoginActivity
import com.example.layanandesa.R
import com.google.firebase.database.FirebaseDatabase
import java.io.ByteArrayOutputStream

class ProfilFragment : Fragment(R.layout.fragment_profile) {

    private var nikUser: String? = null
    private var imgProfile: ImageView? = null

    private val pickImageLauncher =
        registerForActivityResult(
            ActivityResultContracts.GetContent()
        ) { uri ->

            if (uri == null) return@registerForActivityResult

            try {

                val inputStream =
                    requireContext().contentResolver
                        .openInputStream(uri)

                val bitmap =
                    BitmapFactory.decodeStream(inputStream)

                inputStream?.close()

                if (bitmap == null) {
                    Toast.makeText(
                        requireContext(),
                        "Gagal membaca gambar",
                        Toast.LENGTH_SHORT
                    ).show()
                    return@registerForActivityResult
                }

                val outputStream =
                    ByteArrayOutputStream()

                bitmap.compress(
                    Bitmap.CompressFormat.JPEG,
                    70,
                    outputStream
                )

                val imageBytes =
                    outputStream.toByteArray()

                val base64 =
                    Base64.encodeToString(
                        imageBytes,
                        Base64.DEFAULT
                    )

                uploadFotoProfil(
                    nikUser ?: return@registerForActivityResult,
                    base64
                )

            } catch (e: Exception) {

                Log.e(
                    "PROFIL",
                    "Error pilih foto",
                    e
                )

                Toast.makeText(
                    requireContext(),
                    "Gagal memilih foto",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }

    override fun onViewCreated(
        view: View,
        savedInstanceState: Bundle?
    ) {
        super.onViewCreated(
            view,
            savedInstanceState
        )

        val txtNama =
            view.findViewById<TextView>(R.id.txtNama)

        val txtNik =
            view.findViewById<TextView>(R.id.txtNik)

        val txtTtl =
            view.findViewById<TextView>(R.id.txtTtl)

        val txtGender =
            view.findViewById<TextView>(R.id.txtGender)

        val txtAgama =
            view.findViewById<TextView>(R.id.txtAgama)

        val txtStatus =
            view.findViewById<TextView>(R.id.txtStatus)

        val txtPekerjaan =
            view.findViewById<TextView>(R.id.txtPekerjaan)

        val txtAlamat =
            view.findViewById<TextView>(R.id.txtAlamat)

        imgProfile =
            view.findViewById(R.id.imgProfile)

        val btnChangePhoto =
            view.findViewById<ImageButton>(R.id.btnChangePhoto)

        val btnLogout =
            view.findViewById<ImageButton>(R.id.btnLogout)

        val pref =
            requireActivity()
                .getSharedPreferences(
                    "user_session",
                    Context.MODE_PRIVATE
                )

        val nik =
            pref.getString("nik", null)

        nikUser = nik

        if (nik.isNullOrEmpty()) {

            txtNama.text =
                "Session Tidak Ditemukan"

            return
        }

        loadDataPenduduk(
            nik,
            txtNama,
            txtNik,
            txtTtl,
            txtGender,
            txtAgama,
            txtStatus,
            txtPekerjaan,
            txtAlamat
        )

        loadFotoProfil(
            nik,
            imgProfile!!
        )

        btnChangePhoto.setOnClickListener {

            pickImageLauncher.launch(
                "image/*"
            )
        }

        btnLogout.setOnClickListener {

            showLogoutDialog(pref)
        }
    }

    private fun loadDataPenduduk(
        nik: String,
        txtNama: TextView,
        txtNik: TextView,
        txtTtl: TextView,
        txtGender: TextView,
        txtAgama: TextView,
        txtStatus: TextView,
        txtPekerjaan: TextView,
        txtAlamat: TextView
    ) {

        FirebaseDatabase.getInstance()
            .getReference("penduduk")
            .child(nik)
            .get()

            .addOnSuccessListener { snapshot ->

                txtNama.text =
                    snapshot.child("nama")
                        .getValue(String::class.java)
                        ?: "-"

                txtNik.text =
                    snapshot.child("nik")
                        .getValue(String::class.java)
                        ?: nik

                txtTtl.text =
                    snapshot.child("ttl")
                        .getValue(String::class.java)
                        ?: "-"

                txtGender.text =
                    snapshot.child("gender")
                        .getValue(String::class.java)
                        ?: "-"

                txtAgama.text =
                    snapshot.child("agama")
                        .getValue(String::class.java)
                        ?: "-"

                txtStatus.text =
                    snapshot.child("status")
                        .getValue(String::class.java)
                        ?: "-"

                txtPekerjaan.text =
                    snapshot.child("pekerjaan")
                        .getValue(String::class.java)
                        ?: "-"

                txtAlamat.text =
                    snapshot.child("alamat")
                        .getValue(String::class.java)
                        ?: "-"
            }

            .addOnFailureListener {

                Log.e(
                    "PROFIL",
                    "Gagal load data penduduk",
                    it
                )
            }
    }

    private fun loadFotoProfil(
        nik: String,
        imageView: ImageView
    ) {

        FirebaseDatabase.getInstance()
            .getReference("akun")
            .child(nik)
            .child("fotoProfil")
            .get()

            .addOnSuccessListener { snapshot ->

                val base64 =
                    snapshot.getValue(String::class.java)

                if (base64.isNullOrBlank())
                    return@addOnSuccessListener

                try {

                    val bytes =
                        Base64.decode(
                            base64,
                            Base64.DEFAULT
                        )

                    val bitmap =
                        BitmapFactory.decodeByteArray(
                            bytes,
                            0,
                            bytes.size
                        )

                    if (bitmap != null) {

                        imageView.setImageBitmap(
                            bitmap
                        )
                    }

                } catch (e: Exception) {

                    Log.e(
                        "PROFIL",
                        "Base64 decode error",
                        e
                    )
                }
            }

            .addOnFailureListener {

                Log.e(
                    "PROFIL",
                    "Gagal load foto profil",
                    it
                )
            }
    }

    private fun uploadFotoProfil(
        nik: String,
        base64: String
    ) {

        FirebaseDatabase.getInstance()
            .getReference("akun")
            .child(nik)
            .child("fotoProfil")
            .setValue(base64)

            .addOnSuccessListener {

                Toast.makeText(
                    requireContext(),
                    "Foto profil berhasil diperbarui",
                    Toast.LENGTH_SHORT
                ).show()

                imgProfile?.let {
                    loadFotoProfil(
                        nik,
                        it
                    )
                }
            }

            .addOnFailureListener {

                Toast.makeText(
                    requireContext(),
                    "Gagal upload foto",
                    Toast.LENGTH_SHORT
                ).show()

                Log.e(
                    "PROFIL",
                    "Upload foto gagal",
                    it
                )
            }
    }

    private fun showLogoutDialog(
        pref: android.content.SharedPreferences
    ) {

        AlertDialog.Builder(
            requireContext()
        )
            .setTitle("Logout")
            .setMessage(
                "Apakah Anda yakin ingin keluar?"
            )

            .setPositiveButton(
                "Ya"
            ) { _, _ ->

                pref.edit()
                    .clear()
                    .apply()

                startActivity(
                    Intent(
                        requireContext(),
                        LoginActivity::class.java
                    )
                )

                requireActivity().finish()
            }

            .setNegativeButton(
                "Batal",
                null
            )

            .show()
    }
}