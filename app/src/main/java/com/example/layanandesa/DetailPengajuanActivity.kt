package com.example.layanandesa

import android.content.Context
import android.graphics.BitmapFactory
import android.os.Bundle
import android.util.Base64
import android.view.View
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import com.example.layanandesa.R
import com.google.firebase.database.*
import kotlinx.coroutines.*
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class DetailPengajuanActivity : AppCompatActivity() {

    private lateinit var btnBack              : ImageButton
    private lateinit var txtStatusHeader      : TextView
    private lateinit var txtJenisSurat        : TextView
    private lateinit var txtStatus            : TextView
    private lateinit var txtNama              : TextView
    private lateinit var txtNik               : TextView
    private lateinit var txtTanggalLahir      : TextView
    private lateinit var txtTanggalPengajuan  : TextView
    private lateinit var txtAlasan            : TextView
    private lateinit var imgKtp               : ImageView
    private lateinit var progressKtp          : ProgressBar
    private lateinit var layoutTombolAksi     : LinearLayout
    private lateinit var layoutTombolDitolak  : LinearLayout
    private lateinit var layoutTombolSelesai  : LinearLayout
    private lateinit var btnBatal             : Button
    private lateinit var btnAjukanPerbaikanDitolak : Button
    private lateinit var btnSelesai           : Button
    private lateinit var btnAjukanPerbaikanSelesai : Button

    private val activityScope = CoroutineScope(Dispatchers.Main + SupervisorJob())

    // ─────────────────────────────────────────
    //  onCreate
    // ─────────────────────────────────────────

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_detail_pengajuan)

        bindViews()
        loadTeksFromIntent()
        fetchFotoKtpFromFirebase()
        setupTombolAksi()

        btnBack.setOnClickListener { finish() }
    }

    // ─────────────────────────────────────────
    //  Bind Views
    // ─────────────────────────────────────────

    private fun bindViews() {
        btnBack                    = findViewById(R.id.btnBack)
        txtStatusHeader            = findViewById(R.id.txtStatusHeader)
        txtJenisSurat              = findViewById(R.id.txtJenisSurat)
        txtStatus                  = findViewById(R.id.txtStatus)
        txtNama                    = findViewById(R.id.txtNama)
        txtNik                     = findViewById(R.id.txtNik)
        txtTanggalLahir            = findViewById(R.id.txtTanggalLahir)
        txtTanggalPengajuan        = findViewById(R.id.txtTanggalPengajuan)
        txtAlasan                  = findViewById(R.id.txtAlasan)
        imgKtp                     = findViewById(R.id.imgKtp)
        progressKtp                = findViewById(R.id.progressKtp)
        layoutTombolAksi           = findViewById(R.id.layoutTombolAksi)
        layoutTombolDitolak        = findViewById(R.id.layoutTombolDitolak)
        layoutTombolSelesai        = findViewById(R.id.layoutTombolSelesai)
        btnBatal                   = findViewById(R.id.btnBatal)
        btnAjukanPerbaikanDitolak  = findViewById(R.id.btnAjukanPerbaikanDitolak)
        btnSelesai                 = findViewById(R.id.btnSelesai)
        btnAjukanPerbaikanSelesai  = findViewById(R.id.btnAjukanPerbaikanSelesai)
    }

    // ─────────────────────────────────────────
    //  Load data teks dari Intent
    // ─────────────────────────────────────────

    private fun loadTeksFromIntent() {
        val jenisSurat   = intent.getStringExtra("jenisSurat")   ?: "-"
        val status       = intent.getStringExtra("status")       ?: "-"
        val nama         = intent.getStringExtra("nama")         ?: "-"
        val nik          = intent.getStringExtra("nik")          ?: "-"
        val tanggalLahir = intent.getStringExtra("tanggalLahir") ?: "-"
        val alasan       = intent.getStringExtra("alasan")       ?: "-"

        // FIXED: Ambil data tanggal sebagai Long (bukan String) agar tidak crash
        val tanggalPengajuanLong = intent.getLongExtra("tanggalPengajuan", 0L)

        // Format milidetik/Long menjadi teks tanggal yang mudah dibaca (Contoh: 27 Jun 2026 14:30)
        val formatTanggal = if (tanggalPengajuanLong != 0L) {
            try {
                val sdf = SimpleDateFormat("dd MMM yyyy, HH:mm", Locale("id", "ID"))
                sdf.format(Date(tanggalPengajuanLong))
            } catch (e: Exception) {
                "-"
            }
        } else {
            "-"
        }

        txtJenisSurat.text       = jenisSurat
        txtStatus.text           = status
        txtNama.text             = nama
        txtNik.text              = nik
        txtTanggalLahir.text     = tanggalLahir
        txtTanggalPengajuan.text = formatTanggal
        txtAlasan.text           = alasan
        txtStatusHeader.text     = status

        // Warna badge status
        val (badgeDrawable, statusColor) = when (status) {
            "Menunggu Verifikasi" -> Pair(R.drawable.bg_status_menunggu, 0xFFFF9800.toInt())
            "Diproses"            -> Pair(R.drawable.bg_status_diproses, 0xFF2196F3.toInt())
            "Ditolak"             -> Pair(R.drawable.bg_status_ditolak,  0xFFF44336.toInt())
            "Selesai"             -> Pair(R.drawable.bg_status_selesai,  0xFF4CAF50.toInt())
            else                  -> Pair(R.drawable.bg_status_menunggu, 0xFFFF9800.toInt())
        }
        txtStatusHeader.background = ContextCompat.getDrawable(this, badgeDrawable)
        txtStatus.setTextColor(statusColor)
    }

    // ─────────────────────────────────────────
    //  Fetch foto KTP dari Firebase
    // ─────────────────────────────────────────

    private fun fetchFotoKtpFromFirebase() {
        val nikAkun   = intent.getStringExtra("nikAkun")   ?: return
        val kodeAjuan = intent.getStringExtra("kodeAjuan") ?: return

        progressKtp.visibility = View.VISIBLE
        imgKtp.visibility      = View.GONE

        FirebaseDatabase.getInstance()
            .getReference("pengajuanSurat")
            .child(nikAkun)
            .child(kodeAjuan)
            // FIXED: Disesuaikan dengan struktur databasemu yang menggunakan kunci "fotoKTP" (huruf besar)
            .child("fotoKTP")
            .get()
            .addOnSuccessListener { snapshot ->
                val base64 = snapshot.getValue(String::class.java)
                if (base64.isNullOrBlank()) {
                    progressKtp.visibility = View.GONE
                    return@addOnSuccessListener
                }

                activityScope.launch {
                    val bitmap = withContext(Dispatchers.IO) {
                        try {
                            val clean = base64.substringAfter(",", base64)
                            val raw   = Base64.decode(clean, Base64.DEFAULT)
                            val opts  = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                            BitmapFactory.decodeByteArray(raw, 0, raw.size, opts)
                            opts.inSampleSize       = calculateInSampleSize(opts, 800, 500)
                            opts.inJustDecodeBounds = false
                            BitmapFactory.decodeByteArray(raw, 0, raw.size, opts)
                        } catch (e: Exception) { null }
                    }

                    progressKtp.visibility = View.GONE
                    if (bitmap != null) {
                        imgKtp.setImageBitmap(bitmap)
                        imgKtp.visibility = View.VISIBLE
                    }
                }
            }
            .addOnFailureListener {
                progressKtp.visibility = View.GONE
            }
    }

    // ─────────────────────────────────────────
    //  Setup Tombol Aksi
    // ─────────────────────────────────────────

    private fun setupTombolAksi() {
        val status    = intent.getStringExtra("status") ?: ""
        val nikAkun   = intent.getStringExtra("nikAkun") ?: ""
        val kodeAjuan = intent.getStringExtra("kodeAjuan") ?: ""
        val jenisSurat = intent.getStringExtra("jenisSurat") ?: ""

        // Sembunyikan semua dulu
        layoutTombolDitolak.visibility = View.GONE
        layoutTombolSelesai.visibility = View.GONE
        layoutTombolAksi.visibility    = View.GONE

        when (status) {
            "Ditolak" -> {
                layoutTombolAksi.visibility    = View.VISIBLE
                layoutTombolDitolak.visibility = View.VISIBLE
            }
            "Selesai" -> {
                layoutTombolAksi.visibility    = View.VISIBLE
                layoutTombolSelesai.visibility = View.VISIBLE
            }
        }

        // Batal
        btnBatal.setOnClickListener {
            android.app.AlertDialog.Builder(this)
                .setTitle("Batalkan Pengajuan")
                .setMessage("Yakin ingin membatalkan pengajuan ini?")
                .setPositiveButton("Ya") { _, _ ->
                    FirebaseDatabase.getInstance()
                        .getReference("pengajuanSurat")
                        .child(nikAkun)
                        .child(kodeAjuan)
                        .removeValue()
                        .addOnSuccessListener {
                            Toast.makeText(this, "Pengajuan dibatalkan", Toast.LENGTH_SHORT).show()
                            finish()
                        }
                }
                .setNegativeButton("Tidak", null)
                .show()
        }

        // Selesai
        btnSelesai.setOnClickListener {
            android.app.AlertDialog.Builder(this)
                .setTitle("Tandai Selesai")
                .setMessage("Pengajuan akan dipindahkan ke Riwayat.")
                .setPositiveButton("Selesai") { _, _ ->
                    getSharedPreferences("arsip_pengajuan", Context.MODE_PRIVATE)
                        .edit()
                        .putBoolean("arsip_$kodeAjuan", true)
                        .apply()
                    Toast.makeText(this, "Dipindahkan ke Riwayat", Toast.LENGTH_SHORT).show()
                    finish()
                }
                .setNegativeButton("Batal", null)
                .show()
        }

        // Jalur Navigasi ke PerbaikanDataActivity
        val goToPerbaikan = {
            val intent = android.content.Intent(this, PerbaikanDataActivity::class.java).apply {
                putExtra("kodeAjuan",  kodeAjuan)
                putExtra("nikAkun",    nikAkun)
                putExtra("jenisSurat", jenisSurat)
            }
            startActivity(intent)
        }
        btnAjukanPerbaikanDitolak.setOnClickListener { goToPerbaikan() }
        btnAjukanPerbaikanSelesai.setOnClickListener { goToPerbaikan() }
    }

    // ─────────────────────────────────────────
    //  Helper: inSampleSize untuk decode ringan
    // ─────────────────────────────────────────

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
        activityScope.cancel()
    }
}