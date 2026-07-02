package com.example.layanandesa

import android.app.AlertDialog
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.view.View
import android.widget.ImageButton
import android.widget.ProgressBar
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.cardview.widget.CardView
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.layanandesa.Adapter.PengajuanAdapter
import com.example.layanandesa.Model.PengajuanSurat
import com.example.layanandesa.Service.StatusListenerService
import com.google.firebase.database.*

class StatusPengajuanActivity : AppCompatActivity() {

    private lateinit var btnBack      : ImageButton
    private lateinit var rvPengajuan  : RecyclerView
    private lateinit var cardEmpty    : CardView
    private lateinit var progressBar  : ProgressBar

    private val listPengajuan         = mutableListOf<PengajuanSurat>()
    private lateinit var adapter      : PengajuanAdapter

    private lateinit var dbRef        : DatabaseReference
    private lateinit var realtimeListener : ValueEventListener
    private var nikAkun               = ""

    // ─────────────────────────────────────────
    //  onCreate
    // ─────────────────────────────────────────

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_status_pengajuan)

        bindViews()
        ambilSession()
        setupAdapter()
        setupFirebaseRealtime()
        startStatusListenerService()

        btnBack.setOnClickListener { finish() }
    }

    // ─────────────────────────────────────────
    //  Bind Views
    // ─────────────────────────────────────────

    private fun bindViews() {
        btnBack      = findViewById(R.id.btnBack)
        rvPengajuan  = findViewById(R.id.rvPengajuan)
        cardEmpty    = findViewById(R.id.cardEmpty)
        progressBar  = findViewById(R.id.progressBar)

        rvPengajuan.layoutManager = LinearLayoutManager(this)
    }

    // ─────────────────────────────────────────
    //  Ambil NIK dari SharedPreferences session
    // ─────────────────────────────────────────

    private fun ambilSession() {
        val pref = getSharedPreferences("user_session", Context.MODE_PRIVATE)
        nikAkun  = pref.getString("nik", "") ?: ""

        if (nikAkun.isEmpty()) {
            Toast.makeText(this, "Session tidak ditemukan", Toast.LENGTH_SHORT).show()
            finish()
        }
    }

    // ─────────────────────────────────────────
    //  Setup Adapter
    // ─────────────────────────────────────────

    private fun setupAdapter() {
        adapter = PengajuanAdapter(
            listPengajuan   = listPengajuan,
            onLihatDetail   = { pengajuan -> bukaDetail(pengajuan) },
            onBatal         = { pengajuan -> konfirmasiBatal(pengajuan) },
            onAjukanPerbaikan = { pengajuan ->
                val intent = Intent(this, PerbaikanDataActivity::class.java).apply {
                    putExtra("kodeAjuan",    pengajuan.id)
                    putExtra("nikAkun",      nikAkun)
                    putExtra("jenisSurat",   pengajuan.jenisSurat)
                }
                startActivity(intent)
            },
            onSelesai = { pengajuan -> konfirmasiSelesai(pengajuan) }
        )
        rvPengajuan.adapter = adapter
    }

    // ─────────────────────────────────────────
    //  Firebase Realtime Listener
    //  FIXED: Menggunakan pemetaan manual yang aman dari error tipe data
    // ─────────────────────────────────────────

    private fun setupFirebaseRealtime() {
        dbRef = FirebaseDatabase.getInstance()
            .getReference("pengajuanSurat")
            .child(nikAkun)

        showLoading(true)

        realtimeListener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                listPengajuan.clear()

                for (data in snapshot.children) {
                    try {
                        // Solusi Defensif: Ambil data secara manual per field untuk menghindari crash tipe data
                        val id = data.key ?: continue
                        val nik = data.child("nik").getValue(String::class.java) ?: ""
                        val nama = data.child("nama").getValue(String::class.java) ?: ""
                        val jenisSurat = data.child("jenisSurat").getValue(String::class.java) ?: ""
                        val tanggalLahir = data.child("tanggalLahir").getValue(String::class.java) ?: ""
                        val alasan = data.child("alasan").getValue(String::class.java) ?: ""
                        val status = data.child("status").getValue(String::class.java) ?: ""
                        val fotoKtp = data.child("fotoKtp").getValue(String::class.java) ?: ""

                        // Handle aman untuk tanggalPengajuan (baik berupa Long maupun String di DB)
                        val tanggalPengajuanRaw = data.child("tanggalPengajuan").value
                        val tanggalPengajuan = when (tanggalPengajuanRaw) {
                            is Long -> tanggalPengajuanRaw
                            is String -> tanggalPengajuanRaw.toLongOrNull() ?: 0L
                            else -> 0L
                        }

                        val pengajuan = PengajuanSurat(
                            id = id,
                            nik = nik,
                            nama = nama,
                            jenisSurat = jenisSurat,
                            tanggalLahir = tanggalLahir,
                            alasan = alasan,
                            status = status,
                            fotoKtp = fotoKtp,
                            tanggalPengajuan = tanggalPengajuan
                        )

                        // Filter arsip lokal
                        val pref     = getSharedPreferences("arsip_pengajuan", Context.MODE_PRIVATE)
                        val diarsip  = pref.getBoolean("arsip_${pengajuan.id}", false)
                        if (!diarsip) {
                            listPengajuan.add(pengajuan)
                        }
                    } catch (e: Exception) {
                        // Jika ada satu data corrupt di database, item tersebut dilewati alih-alih membuat aplikasi crash
                        e.printStackTrace()
                    }
                }

                // Urutkan: terbaru dulu
                listPengajuan.sortByDescending { it.tanggalPengajuan }

                showLoading(false)
                updateUI()
                adapter.notifyDataSetChanged()
            }

            override fun onCancelled(error: DatabaseError) {
                showLoading(false)
                Toast.makeText(
                    this@StatusPengajuanActivity,
                    "Gagal memuat data: ${error.message}",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }

        dbRef.addValueEventListener(realtimeListener)
    }

    // ─────────────────────────────────────────
    //  Start Service (listener background)
    // ─────────────────────────────────────────

    private fun startStatusListenerService() {
        val serviceIntent = Intent(this, StatusListenerService::class.java)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            startForegroundService(serviceIntent)
        } else {
            startService(serviceIntent)
        }
    }

    // ─────────────────────────────────────────
    //  Buka Detail Pengajuan
    //  FIXED: putExtra untuk tanggalPengajuan disesuaikan dengan tipe Long
    // ─────────────────────────────────────────

    private fun bukaDetail(pengajuan: PengajuanSurat) {
        val intent = Intent(this, DetailPengajuanActivity::class.java).apply {
            putExtra("kodeAjuan",        pengajuan.id)
            putExtra("nikAkun",          nikAkun)
            putExtra("jenisSurat",       pengajuan.jenisSurat)
            putExtra("status",           pengajuan.status)
            putExtra("nama",             pengajuan.nama)
            putExtra("nik",              pengajuan.nik)
            putExtra("tanggalLahir",     pengajuan.tanggalLahir)
            putExtra("tanggalPengajuan", pengajuan.tanggalPengajuan) // Terkirim sebagai Long
            putExtra("alasan",           pengajuan.alasan)
        }
        startActivity(intent)
    }

    // ─────────────────────────────────────────
    //  Konfirmasi Batal → hapus dari Firebase
    // ─────────────────────────────────────────

    private fun konfirmasiBatal(pengajuan: PengajuanSurat) {
        AlertDialog.Builder(this)
            .setTitle("Batalkan Pengajuan")
            .setMessage("Yakin ingin membatalkan pengajuan \"${pengajuan.jenisSurat}\"?\nData akan dihapus permanen.")
            .setPositiveButton("Ya, Batalkan") { _, _ ->
                FirebaseDatabase.getInstance()
                    .getReference("pengajuanSurat")
                    .child(nikAkun)
                    .child(pengajuan.id)
                    .removeValue()
                    .addOnSuccessListener {
                        Toast.makeText(this, "Pengajuan dibatalkan", Toast.LENGTH_SHORT).show()
                    }
                    .addOnFailureListener {
                        Toast.makeText(this, "Gagal membatalkan", Toast.LENGTH_SHORT).show()
                    }
            }
            .setNegativeButton("Tidak", null)
            .show()
    }

    // ─────────────────────────────────────────
    //  Konfirmasi Selesai → arsipkan lokal
    // ─────────────────────────────────────────

    private fun konfirmasiSelesai(pengajuan: PengajuanSurat) {
        AlertDialog.Builder(this)
            .setTitle("Tandai Selesai")
            .setMessage("Tandai pengajuan \"${pengajuan.jenisSurat}\" sebagai selesai?\nPengajuan akan masuk ke Riwayat.")
            .setPositiveButton("Selesai") { _, _ ->
                getSharedPreferences("arsip_pengajuan", Context.MODE_PRIVATE)
                    .edit()
                    .putBoolean("arsip_${pengajuan.id}", true)
                    .apply()

                Toast.makeText(this, "Pengajuan dipindahkan ke Riwayat", Toast.LENGTH_SHORT).show()
            }
            .setNegativeButton("Batal", null)
            .show()
    }

    // ─────────────────────────────────────────
    //  Update UI (empty state / list)
    // ─────────────────────────────────────────

    private fun updateUI() {
        if (listPengajuan.isEmpty()) {
            rvPengajuan.visibility = View.GONE
            cardEmpty.visibility   = View.VISIBLE
        } else {
            rvPengajuan.visibility = View.VISIBLE
            cardEmpty.visibility   = View.GONE
        }
    }

    private fun showLoading(isLoading: Boolean) {
        progressBar.visibility = if (isLoading) View.VISIBLE else View.GONE
        if (isLoading) {
            rvPengajuan.visibility = View.GONE
            cardEmpty.visibility   = View.GONE
        }
    }

    // ─────────────────────────────────────────
    //  onDestroy — lepas listener
    // ─────────────────────────────────────────

    override fun onDestroy() {
        super.onDestroy()
        if (::dbRef.isInitialized && ::realtimeListener.isInitialized) {
            dbRef.removeEventListener(realtimeListener)
        }
    }
}