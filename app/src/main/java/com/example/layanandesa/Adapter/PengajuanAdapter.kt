package com.example.layanandesa.Adapter

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.RecyclerView
import com.example.layanandesa.Model.PengajuanSurat
import com.example.layanandesa.R
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Adapter untuk list pengajuan surat client.
 *
 * @param onLihatDetail        Callback klik card / "Lihat Detail →"
 * @param onBatal              Callback tombol Batal (status Ditolak)
 * @param onAjukanPerbaikan    Callback tombol Ajukan Perbaikan (Ditolak / Selesai)
 * @param onSelesai            Callback tombol Selesai (status Selesai)
 */
class PengajuanAdapter(
    private val listPengajuan     : MutableList<PengajuanSurat>,
    private val onLihatDetail     : (PengajuanSurat) -> Unit = {},
    private val onBatal           : (PengajuanSurat) -> Unit = {},
    private val onAjukanPerbaikan : (PengajuanSurat) -> Unit = {},
    private val onSelesai         : (PengajuanSurat) -> Unit = {}
) : RecyclerView.Adapter<PengajuanAdapter.ViewHolder>() {

    inner class ViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val viewStatusStrip           : View         = itemView.findViewById(R.id.viewStatusStrip)
        val txtJenisSurat             : TextView     = itemView.findViewById(R.id.txtJenisSurat)
        val txtStatus                 : TextView     = itemView.findViewById(R.id.txtStatus)
        val txtTanggal                : TextView     = itemView.findViewById(R.id.txtTanggal)
        val txtAlasan                 : TextView     = itemView.findViewById(R.id.txtAlasan)
        val txtLihatDetail            : TextView     = itemView.findViewById(R.id.txtLihatDetail)
        val layoutTombolDitolak       : LinearLayout = itemView.findViewById(R.id.layoutTombolDitolak)
        val layoutTombolSelesai       : LinearLayout = itemView.findViewById(R.id.layoutTombolSelesai)
        val btnBatal                  : Button       = itemView.findViewById(R.id.btnBatal)
        val btnAjukanPerbaikanDitolak : Button       = itemView.findViewById(R.id.btnAjukanPerbaikanDitolak)
        val btnSelesai                : Button       = itemView.findViewById(R.id.btnSelesai)
        val btnAjukanPerbaikanSelesai : Button       = itemView.findViewById(R.id.btnAjukanPerbaikanSelesai)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_pengajuan, parent, false)
        return ViewHolder(view)
    }

    override fun getItemCount(): Int = listPengajuan.size

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val item = listPengajuan[position]
        val ctx  = holder.itemView.context

        // ── FIXED: Konversi Long milidetik menjadi String Tanggal Terformat ──
        val formatTanggal = if (item.tanggalPengajuan != 0L) {
            try {
                val sdf = SimpleDateFormat("dd MMM yyyy, HH:mm", Locale("id", "ID"))
                sdf.format(Date(item.tanggalPengajuan))
            } catch (e: Exception) {
                "-"
            }
        } else {
            "-"
        }

        holder.txtJenisSurat.text = item.jenisSurat
        holder.txtStatus.text     = item.status
        holder.txtTanggal.text    = formatTanggal // Sekarang menerima tipe String aman dari error mismatch
        holder.txtAlasan.text     = item.alasan

        // ── Warna strip + badge sesuai status ──
        val (stripColor, badgeDrawable) = when (item.status) {
            "Menunggu Verifikasi" -> Pair(0xFFFF9800.toInt(), R.drawable.bg_status_menunggu)
            "Diproses"            -> Pair(0xFF2196F3.toInt(), R.drawable.bg_status_diproses)
            "Ditolak"             -> Pair(0xFFF44336.toInt(), R.drawable.bg_status_ditolak)
            "Selesai"             -> Pair(0xFF4CAF50.toInt(), R.drawable.bg_status_selesai)
            else                  -> Pair(0xFFFF9800.toInt(), R.drawable.bg_status_menunggu)
        }
        holder.viewStatusStrip.setBackgroundColor(stripColor)
        holder.txtStatus.background = ContextCompat.getDrawable(ctx, badgeDrawable)
        holder.txtStatus.setTextColor(0xFFFFFFFF.toInt())

        // ── Tombol kondisional ──
        holder.layoutTombolDitolak.visibility = View.GONE
        holder.layoutTombolSelesai.visibility = View.GONE

        when (item.status) {
            "Ditolak" -> holder.layoutTombolDitolak.visibility = View.VISIBLE
            "Selesai" -> holder.layoutTombolSelesai.visibility = View.VISIBLE
        }

        // ── Callback ──
        holder.itemView.setOnClickListener                  { onLihatDetail(item)     }
        holder.txtLihatDetail.setOnClickListener            { onLihatDetail(item)     }
        holder.btnBatal.setOnClickListener                  { onBatal(item)           }
        holder.btnAjukanPerbaikanDitolak.setOnClickListener { onAjukanPerbaikan(item) }
        holder.btnSelesai.setOnClickListener                { onSelesai(item)         }
        holder.btnAjukanPerbaikanSelesai.setOnClickListener { onAjukanPerbaikan(item) }
    }
}