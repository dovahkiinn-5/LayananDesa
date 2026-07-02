package com.example.layanandesa

import android.graphics.BitmapFactory
import android.os.Bundle
import android.util.Base64
import android.view.View
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.ProgressBar
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import com.example.layanandesa.R
import com.google.firebase.database.*
import kotlinx.coroutines.*

class DetailInformasiActivity : AppCompatActivity() {

    private lateinit var btnBack           : ImageButton
    private lateinit var txtHeaderKategori : TextView
    private lateinit var imgInformasi      : ImageView
    private lateinit var txtKategori       : TextView
    private lateinit var txtTanggal        : TextView
    private lateinit var txtJudul          : TextView
    private lateinit var txtIsi            : TextView
    private lateinit var progressBar       : ProgressBar

    // Coroutine scope untuk decode gambar, dibatalkan saat activity destroy
    private val activityScope = CoroutineScope(Dispatchers.Main + SupervisorJob())

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_detail_informasi)

        bindViews()
        loadTeksFromIntent()   // teks langsung tampil dari intent (cepat)
        fetchGambarFromFirebase() // gambar fetch terpisah dari Firebase (tidak bikin force close)

        btnBack.setOnClickListener { finish() }
    }

    private fun bindViews() {
        btnBack           = findViewById(R.id.btnBack)
        txtHeaderKategori = findViewById(R.id.txtHeaderKategori)
        imgInformasi      = findViewById(R.id.imgInformasi)
        txtKategori       = findViewById(R.id.txtKategori)
        txtTanggal        = findViewById(R.id.txtTanggal)
        txtJudul          = findViewById(R.id.txtJudul)
        txtIsi            = findViewById(R.id.txtIsi)
        progressBar       = findViewById(R.id.progressBar)
    }

    // ─────────────────────────────────────────
    //  Step 1: tampilkan data teks langsung dari Intent (instan, tidak berat)
    // ─────────────────────────────────────────

    private fun loadTeksFromIntent() {
        val judul    = intent.getStringExtra("judul")    ?: ""
        val isi      = intent.getStringExtra("isi")      ?: ""
        val kategori = intent.getStringExtra("kategori") ?: ""
        val tanggal  = intent.getStringExtra("tanggal")  ?: ""

        txtHeaderKategori.text = kategori
        txtJudul.text          = judul
        txtIsi.text            = isi
        txtTanggal.text        = tanggal
        txtKategori.text       = kategori

        val badgeDrawable = when (kategori) {
            "Pengumuman" -> R.drawable.bg_status_menunggu
            "Agenda"     -> R.drawable.bg_status_diproses
            "Berita"     -> R.drawable.bg_status_selesai
            else         -> R.drawable.bg_status_menunggu
        }
        txtKategori.background = ContextCompat.getDrawable(this, badgeDrawable)

        // Gambar belum ada, sembunyikan dulu
        imgInformasi.visibility = View.GONE
    }

    // ─────────────────────────────────────────
    //  Step 2: fetch gambar dari Firebase pakai pushKey
    //  → decode di background coroutine agar tidak freeze UI
    // ─────────────────────────────────────────

    private fun fetchGambarFromFirebase() {
        val pushKey = intent.getStringExtra("pushKey") ?: return

        FirebaseDatabase.getInstance()
            .getReference("informasi")
            .child(pushKey)
            .child("gambar")
            .get()
            .addOnSuccessListener { snapshot ->
                val base64 = snapshot.getValue(String::class.java) ?: return@addOnSuccessListener
                if (base64.isBlank()) return@addOnSuccessListener

                // Decode di background thread, set di main thread
                activityScope.launch {
                    val bitmap = withContext(Dispatchers.IO) {
                        try {
                            val clean = base64.substringAfter(",", base64)
                            val raw   = Base64.decode(clean, Base64.DEFAULT)

                            // Hitung inSampleSize dulu agar tidak OOM
                            val opts = BitmapFactory.Options().apply {
                                inJustDecodeBounds = true
                            }
                            BitmapFactory.decodeByteArray(raw, 0, raw.size, opts)
                            opts.inSampleSize       = calculateInSampleSize(opts, 800, 400)
                            opts.inJustDecodeBounds = false
                            BitmapFactory.decodeByteArray(raw, 0, raw.size, opts)
                        } catch (e: Exception) {
                            null
                        }
                    }

                    if (bitmap != null) {
                        imgInformasi.setImageBitmap(bitmap)
                        imgInformasi.visibility = View.VISIBLE
                    }
                }
            }
        // Jika fetch gagal (offline/tidak ada gambar), biarkan imgInformasi tetap GONE
    }

    private fun calculateInSampleSize(
        options: BitmapFactory.Options,
        reqWidth: Int,
        reqHeight: Int
    ): Int {
        val (height, width) = options.outHeight to options.outWidth
        var inSampleSize = 1
        if (height > reqHeight || width > reqWidth) {
            val halfHeight = height / 2
            val halfWidth  = width  / 2
            while (halfHeight / inSampleSize >= reqHeight &&
                halfWidth  / inSampleSize >= reqWidth) {
                inSampleSize *= 2
            }
        }
        return inSampleSize
    }

    override fun onDestroy() {
        super.onDestroy()
        activityScope.cancel() // batalkan semua coroutine saat activity tutup
    }
}