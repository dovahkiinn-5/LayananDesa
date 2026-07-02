package com.example.layanandesa.Service

import android.app.*
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.layanandesa.R
import com.example.layanandesa.StatusPengajuanActivity
import com.google.firebase.database.*

class StatusListenerService : Service() {

    companion object {
        const val CHANNEL_ID          = "status_pengajuan_channel"
        const val CHANNEL_NAME        = "Status Pengajuan Surat"
        const val NOTIF_FOREGROUND_ID = 1001
        const val PREF_STATUS_PREFIX  = "status_"
    }

    private var dbRef                  : DatabaseReference? = null
    private var statusListener         : ValueEventListener? = null
    private var nikAkun                : String = ""

    override fun onBind(intent: Intent?): IBinder? = null

    // ─────────────────────────────────────────
    //  onCreate — startForeground wajib dipanggil di sini
    // ─────────────────────────────────────────

    override fun onCreate() {
        super.onCreate()
        buatNotificationChannel()

        // FIXED: Tambahkan penanganan try-catch saat startForeground untuk mengantisipasi error permission Android 14+
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                startForeground(
                    NOTIF_FOREGROUND_ID,
                    buatNotifForeground(),
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC
                )
            } else {
                startForeground(NOTIF_FOREGROUND_ID, buatNotifForeground())
            }
        } catch (e: Exception) {
            e.printStackTrace()
            // Fallback jika permission crash di Android 14, jalankan sebagai normal foreground tanpa type khusus
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                startForeground(NOTIF_FOREGROUND_ID, buatNotifForeground())
            }
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val pref = getSharedPreferences("user_session", Context.MODE_PRIVATE)
        nikAkun  = pref.getString("nik", "") ?: ""

        if (nikAkun.isEmpty()) {
            stopSelf()
            return START_NOT_STICKY
        }

        mulaiListenFirebase()
        return START_STICKY
    }

    override fun onDestroy() {
        super.onDestroy()
        // FIXED: Pembersihan listener database yang lebih aman untuk mencegah memory leak atau crash
        try {
            statusListener?.let { listener ->
                dbRef?.removeEventListener(listener)
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    // ─────────────────────────────────────────
    //  Firebase Listener
    // ─────────────────────────────────────────

    private fun mulaiListenFirebase() {
        // Lepas listener lama terlebih dahulu jika service ter-restart agar tidak dobel listener
        try {
            statusListener?.let { dbRef?.removeEventListener(it) }
        } catch (e: Exception) {}

        val databaseReference = FirebaseDatabase.getInstance()
            .getReference("pengajuanSurat")
            .child(nikAkun)

        dbRef = databaseReference

        statusListener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val pref = getSharedPreferences("status_cache", Context.MODE_PRIVATE)

                for (child in snapshot.children) {
                    val kodeAjuan  = child.key ?: continue
                    val statusBaru = child.child("status").getValue(String::class.java) ?: continue
                    val jenisSurat = child.child("jenisSurat").getValue(String::class.java) ?: "Surat"

                    val prefKey    = "$PREF_STATUS_PREFIX$kodeAjuan"
                    val statusLama = pref.getString(prefKey, null)

                    // Jika status lama ada di cache dan berbeda dengan status baru dari database, picu notifikasi
                    if (statusLama != null && statusLama != statusBaru) {
                        tampilkanNotifikasi(kodeAjuan, jenisSurat, statusBaru)
                    }

                    pref.edit().putString(prefKey, statusBaru).apply()
                }
            }

            override fun onCancelled(error: DatabaseError) {
                Log.e("StatusService", "Firebase Terbatal: ${error.message}")
            }
        }

        dbRef?.addValueEventListener(statusListener!!)
    }

    // ─────────────────────────────────────────
    //  Tampilkan Notifikasi
    // ─────────────────────────────────────────

    private fun tampilkanNotifikasi(kodeAjuan: String, jenisSurat: String, statusBaru: String) {
        val (judul, isi) = when (statusBaru) {
            "Diproses" -> Pair(
                "Pengajuan Sedang Diproses",
                "Pengajuan $jenisSurat kamu sedang diproses oleh petugas."
            )
            "Ditolak"  -> Pair(
                "Pengajuan Ditolak",
                "Pengajuan $jenisSurat kamu ditolak. Tap untuk lihat detail."
            )
            "Selesai"  -> Pair(
                "Pengajuan Selesai!",
                "Pengajuan $jenisSurat kamu telah selesai diproses."
            )
            else       -> Pair(
                "Status Pengajuan Diperbarui",
                "Status pengajuan $jenisSurat berubah menjadi $statusBaru."
            )
        }

        val intent = Intent(this, StatusPengajuanActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra("kodeAjuan", kodeAjuan)
        }

        // FIXED: Menambahkan bendera FLAG_MUTABLE secara eksplisit demi kepatuhan Android 12+
        val pendingIntent = PendingIntent.getActivity(
            this,
            kodeAjuan.hashCode(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val smallIcon = android.R.drawable.ic_popup_reminder

        val notif = NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(smallIcon)
            .setContentTitle(judul)
            .setContentText(isi)
            .setStyle(NotificationCompat.BigTextStyle().bigText(isi))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        val notifManager = NotificationManagerCompat.from(this)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(
                    this,
                    android.Manifest.permission.POST_NOTIFICATIONS
                ) == PackageManager.PERMISSION_GRANTED
            ) {
                try {
                    notifManager.notify(kodeAjuan.hashCode(), notif)
                } catch (e: SecurityException) {
                    e.printStackTrace()
                }
            }
        } else {
            notifManager.notify(kodeAjuan.hashCode(), notif)
        }
    }

    // ─────────────────────────────────────────
    //  Notification Channel
    // ─────────────────────────────────────────

    private fun buatNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                CHANNEL_NAME,
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Notifikasi perubahan status pengajuan surat"
                enableLights(true)
                enableVibration(true)
            }
            val manager = getSystemService(NotificationManager::class.java)
            manager?.createNotificationChannel(channel)
        }
    }

    private fun buatNotifForeground(): Notification {
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_popup_reminder)
            .setContentTitle("Layanan Desa")
            .setContentText("Memantau status pengajuan...")
            .setPriority(NotificationCompat.PRIORITY_MIN)
            .setSilent(true)
            .build()
    }
}