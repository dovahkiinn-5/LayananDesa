package com.example.layanandesa.Adapter

import android.graphics.BitmapFactory
import android.util.Base64
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.RecyclerView
import com.example.layanandesa.Model.Informasi
import com.example.layanandesa.R
import kotlinx.coroutines.*

/**
 * Adapter untuk list informasi desa (client — read only).
 *
 * Pair<String, Informasi>:
 *   - String   = pushKey Firebase
 *   - Informasi = data informasi
 *
 * Gambar di-decode di background thread (coroutine) agar tidak
 * memblokir main thread → tidak lag, tidak force close.
 */
class InformasiAdapter(
    private var listInformasi : MutableList<Pair<String, Informasi>>,
    private val onClick : (pushKey: String, informasi: Informasi) -> Unit
) : RecyclerView.Adapter<InformasiAdapter.ViewHolder>() {

    // Scope coroutine per-ViewHolder, dibatalkan saat view di-recycle
    private val jobMap = mutableMapOf<Int, Job>()

    inner class ViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val imgInformasi : ImageView = itemView.findViewById(R.id.imgInformasi)
        val txtKategori  : TextView  = itemView.findViewById(R.id.txtKategori)
        val txtTanggal   : TextView  = itemView.findViewById(R.id.txtTanggal)
        val txtJudul     : TextView  = itemView.findViewById(R.id.txtJudul)
        val txtIsi       : TextView  = itemView.findViewById(R.id.txtIsi)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_informasi, parent, false)
        return ViewHolder(view)
    }

    override fun getItemCount(): Int = listInformasi.size

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val (pushKey, informasi) = listInformasi[position]
        val ctx = holder.itemView.context

        holder.txtJudul.text    = informasi.judul
        holder.txtIsi.text      = informasi.isi
        holder.txtTanggal.text  = informasi.tanggal
        holder.txtKategori.text = informasi.kategori

        // Badge warna kategori
        val badgeDrawable = when (informasi.kategori) {
            "Pengumuman" -> R.drawable.bg_status_menunggu
            "Agenda"     -> R.drawable.bg_status_diproses
            "Berita"     -> R.drawable.bg_status_selesai
            else         -> R.drawable.bg_status_menunggu
        }
        holder.txtKategori.background = ContextCompat.getDrawable(ctx, badgeDrawable)

        // Batalkan job lama untuk posisi ini (jika view di-recycle)
        jobMap[position]?.cancel()

        if (informasi.gambar.isNotBlank()) {
            holder.imgInformasi.visibility = View.VISIBLE
            holder.imgInformasi.setImageBitmap(null) // reset dulu

            // Decode Base64 di background, set bitmap di main thread
            val job = CoroutineScope(Dispatchers.Main).launch {
                val bitmap = withContext(Dispatchers.IO) {
                    try {
                        val clean = informasi.gambar.substringAfter(",", informasi.gambar)
                        // Compress saat decode: hitung inSampleSize agar tidak OOM
                        val raw   = Base64.decode(clean, Base64.DEFAULT)
                        val opts  = android.graphics.BitmapFactory.Options().apply {
                            inJustDecodeBounds = true
                        }
                        BitmapFactory.decodeByteArray(raw, 0, raw.size, opts)
                        opts.inSampleSize      = calculateInSampleSize(opts, 400, 200)
                        opts.inJustDecodeBounds = false
                        BitmapFactory.decodeByteArray(raw, 0, raw.size, opts)
                    } catch (e: Exception) {
                        null
                    }
                }
                // Pastikan view belum di-recycle ke posisi lain
                if (holder.bindingAdapterPosition == position) {
                    if (bitmap != null) holder.imgInformasi.setImageBitmap(bitmap)
                    else holder.imgInformasi.visibility = View.GONE
                }
            }
            jobMap[position] = job

        } else {
            holder.imgInformasi.visibility = View.GONE
        }

        holder.itemView.setOnClickListener { onClick(pushKey, informasi) }
    }

    override fun onViewRecycled(holder: ViewHolder) {
        super.onViewRecycled(holder)
        // Batalkan decode yang sedang berjalan saat view di-recycle
        jobMap[holder.bindingAdapterPosition]?.cancel()
    }

    // Hitung inSampleSize agar bitmap tidak di-load full resolution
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

    fun updateData(newList: List<Pair<String, Informasi>>) {
        listInformasi.clear()
        listInformasi.addAll(newList)
        notifyDataSetChanged()
    }
}