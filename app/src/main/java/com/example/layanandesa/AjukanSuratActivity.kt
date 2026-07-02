package com.example.layanandesa

import android.app.AlertDialog
import android.app.DatePickerDialog
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Bundle
import android.util.Base64
import android.widget.*
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.database.FirebaseDatabase
import java.io.ByteArrayOutputStream
import java.util.Calendar

class AjukanSuratActivity : AppCompatActivity() {

    private lateinit var etTanggalLahir: EditText
    private lateinit var btnBack: ImageButton
    private lateinit var btnUploadKtp: Button
    private lateinit var btnSubmit: Button
    private lateinit var spinner: Spinner

    private lateinit var imgPreviewKtp: ImageView
    private lateinit var txtDeskripsi: TextView

    private lateinit var etAlasan: EditText

    private var ktpBase64: String = ""

    private val deskripsiSurat = mapOf(
        "Surat Keterangan Domisili" to
                "Digunakan sebagai bukti domisili warga.",

        "Surat Keterangan Usaha" to
                "Digunakan untuk keperluan legalitas usaha.",

        "Surat Keterangan Tidak Mampu" to
                "Digunakan untuk bantuan sosial atau pendidikan.",

        "Surat Pengantar SKCK" to
                "Digunakan sebagai syarat pembuatan SKCK.",

        "Surat Keterangan Kelahiran" to
                "Digunakan sebagai pengantar pembuatan akta kelahiran."
    )

    private val pickImageLauncher =
        registerForActivityResult(
            ActivityResultContracts.GetContent()
        ) { uri: Uri? ->

            if (uri != null) {

                try {

                    val inputStream =
                        contentResolver.openInputStream(uri)

                    val bitmap =
                        BitmapFactory.decodeStream(inputStream)

                    inputStream?.close()

                    if (bitmap != null) {

                        imgPreviewKtp.setImageBitmap(bitmap)

                        ktpBase64 = bitmapToBase64(bitmap)

                        Toast.makeText(
                            this,
                            "KTP berhasil dipilih",
                            Toast.LENGTH_SHORT
                        ).show()
                    }

                } catch (e: Exception) {

                    Toast.makeText(
                        this,
                        "Gagal membaca gambar",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
        }

    private val cameraLauncher =
        registerForActivityResult(
            ActivityResultContracts.TakePicturePreview()
        ) { bitmap: Bitmap? ->

            if (bitmap != null) {

                imgPreviewKtp.setImageBitmap(bitmap)

                ktpBase64 = bitmapToBase64(bitmap)

                Toast.makeText(
                    this,
                    "Foto KTP berhasil diambil",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_ajukan_surat)

        initView()
        setupSpinner()
        setupTanggalLahir()

        btnBack.setOnClickListener {
            finish()
        }

        btnUploadKtp.setOnClickListener {

            AlertDialog.Builder(this)
                .setTitle("Upload KTP")
                .setItems(
                    arrayOf(
                        "Ambil dari Kamera",
                        "Pilih dari Galeri"
                    )
                ) { _, which ->

                    when (which) {

                        0 -> {
                            cameraLauncher.launch(null)
                        }

                        1 -> {
                            pickImageLauncher.launch("image/*")
                        }
                    }
                }
                .show()
        }
        btnSubmit.setOnClickListener {
            validasiDanKirim()
        }
    }

    private fun initView() {
        btnBack = findViewById(R.id.btnBack)
        btnUploadKtp = findViewById(R.id.btnUploadKtp)
        btnSubmit = findViewById(R.id.btnSubmit)
        spinner = findViewById(R.id.spJenisSurat)
        txtDeskripsi = findViewById(R.id.txtDeskripsiSurat)
        etTanggalLahir = findViewById(R.id.etTanggalLahir)
        imgPreviewKtp =
            findViewById(R.id.imgPreviewKtp)
        etAlasan = findViewById(R.id.etAlasan)
    }

    private fun setupSpinner() {

        val suratList = deskripsiSurat.keys.toList()

        val adapter = ArrayAdapter(
            this,
            android.R.layout.simple_spinner_item,
            suratList
        )

        adapter.setDropDownViewResource(
            android.R.layout.simple_spinner_dropdown_item
        )

        spinner.adapter = adapter

        spinner.onItemSelectedListener =
            object : AdapterView.OnItemSelectedListener {

                override fun onItemSelected(
                    parent: AdapterView<*>?,
                    view: android.view.View?,
                    position: Int,
                    id: Long
                ) {
                    txtDeskripsi.text =
                        deskripsiSurat[suratList[position]]
                }

                override fun onNothingSelected(
                    parent: AdapterView<*>?
                ) {
                }
            }
    }

    private fun setupTanggalLahir() {

        etTanggalLahir.setOnClickListener {

            val calendar = Calendar.getInstance()

            DatePickerDialog(
                this,
                { _, year, month, day ->

                    etTanggalLahir.setText(
                        "$day/${month + 1}/$year"
                    )

                },
                calendar.get(Calendar.YEAR),
                calendar.get(Calendar.MONTH),
                calendar.get(Calendar.DAY_OF_MONTH)
            ).show()
        }
    }

    private fun validasiDanKirim() {

        val tanggalLahir =
            etTanggalLahir.text.toString().trim()
        val alasan =
            etAlasan.text.toString().trim()

        if (tanggalLahir.isEmpty()) {

            etTanggalLahir.error =
                "Tanggal lahir wajib diisi"

            return
        }
        if (alasan.isEmpty()) {

            etAlasan.error =
                "Alasan wajib diisi"

            return
        }

        if (ktpBase64.isEmpty()) {

            Toast.makeText(
                this,
                "Silakan upload foto KTP",
                Toast.LENGTH_SHORT
            ).show()

            return
        }

        AlertDialog.Builder(this)
            .setTitle("Konfirmasi")
            .setMessage(
                "Apakah Anda yakin data yang dimasukkan sudah benar?"
            )
            .setPositiveButton("Ya") { _, _ ->
                kirimPengajuan()
            }
            .setNegativeButton(
                "Periksa Lagi",
                null
            )
            .show()
    }

    private fun kirimPengajuan() {

        val pref =
            getSharedPreferences(
                "user_session",
                Context.MODE_PRIVATE
            )

        val nik =
            pref.getString(
                "nik",
                null
            )

        if (nik.isNullOrEmpty()) {

            Toast.makeText(
                this,
                "Session tidak ditemukan",
                Toast.LENGTH_SHORT
            ).show()

            return
        }

        val jenisSurat =
            spinner.selectedItem.toString()

        val tanggalLahir =
            etTanggalLahir.text.toString()

        val alasan =
            etAlasan.text.toString()

        FirebaseDatabase.getInstance()
            .getReference("penduduk")
            .child(nik)
            .get()
            .addOnSuccessListener { snapshot ->

                val nama =
                    snapshot.child("nama")
                        .getValue(String::class.java)
                        ?: "-"

                val data =
                    hashMapOf<String, Any>(
                        "nik" to nik,
                        "nama" to nama,
                        "jenisSurat" to jenisSurat,
                        "tanggalLahir" to tanggalLahir,
                        "alasan" to alasan,
                        "fotoKtp" to ktpBase64,
                        "status" to "Menunggu Verifikasi",
                        "tanggalPengajuan" to System.currentTimeMillis()
                    )

                FirebaseDatabase.getInstance()
                    .getReference("pengajuanSurat")
                    .child(nik)
                    .push()
                    .setValue(data)
                    .addOnSuccessListener {

                        Toast.makeText(
                            this,
                            "Pengajuan berhasil dikirim",
                            Toast.LENGTH_SHORT
                        ).show()

                        finish()
                    }
                    .addOnFailureListener {

                        Toast.makeText(
                            this,
                            "Gagal mengirim pengajuan",
                            Toast.LENGTH_SHORT
                        ).show()
                    }
            }
            .addOnFailureListener {

                Toast.makeText(
                    this,
                    "Data penduduk tidak ditemukan",
                    Toast.LENGTH_SHORT
                ).show()
            }

    }

    private fun bitmapToBase64(
        bitmap: Bitmap
    ): String {

        val stream =
            ByteArrayOutputStream()

        bitmap.compress(
            Bitmap.CompressFormat.JPEG,
            60,
            stream
        )

        val bytes =
            stream.toByteArray()

        return Base64.encodeToString(
            bytes,
            Base64.DEFAULT
        )
    }
}