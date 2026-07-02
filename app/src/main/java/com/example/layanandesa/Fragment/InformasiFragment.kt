package com.example.layanandesa.Fragment

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.*
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.layanandesa.Adapter.InformasiAdapter
import com.example.layanandesa.DetailInformasiActivity
import com.example.layanandesa.Model.Informasi
import com.example.layanandesa.R
import com.google.android.material.tabs.TabLayout
import com.google.firebase.database.*

class InformasiFragment : Fragment() {

    private lateinit var tabKategori       : TabLayout
    private lateinit var recyclerInformasi : RecyclerView
    private lateinit var progressBar       : ProgressBar
    private lateinit var layoutEmpty       : View
    private lateinit var txtEmpty          : TextView

    private lateinit var adapter           : InformasiAdapter
    private val masterList                 = mutableListOf<Pair<String, Informasi>>()
    private val displayList                = mutableListOf<Pair<String, Informasi>>()

    private val kategoriList               = listOf("Pengumuman", "Agenda", "Berita")
    private var kategoriAktif              = "Pengumuman"

    private lateinit var dbRef             : DatabaseReference
    private lateinit var firebaseListener  : ValueEventListener

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? = inflater.inflate(R.layout.fragment_informasi, container, false)

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        bindViews(view)
        setupRecyclerView()
        setupTab()
        setupFirebase()
    }

    private fun bindViews(view: View) {
        tabKategori       = view.findViewById(R.id.tabKategori)
        recyclerInformasi = view.findViewById(R.id.recyclerInformasi)
        progressBar       = view.findViewById(R.id.progressBar)
        layoutEmpty       = view.findViewById(R.id.layoutEmpty)
        txtEmpty          = view.findViewById(R.id.txtEmpty)
    }

    private fun setupRecyclerView() {
        adapter = InformasiAdapter(
            listInformasi = displayList,
            onClick = { pushKey, informasi ->
                // Kirim pushKey + data teks saja via Intent
                // Gambar TIDAK dikirim lewat Intent (hindari TransactionTooLargeException)
                // Detail activity akan fetch gambar langsung dari Firebase pakai pushKey
                val intent = Intent(requireContext(), DetailInformasiActivity::class.java).apply {
                    putExtra("pushKey",  pushKey)
                    putExtra("judul",    informasi.judul)
                    putExtra("isi",      informasi.isi)
                    putExtra("kategori", informasi.kategori)
                    putExtra("tanggal",  informasi.tanggal)
                    // gambar TIDAK dikirim di sini
                }
                startActivity(intent)
            }
        )
        recyclerInformasi.layoutManager = LinearLayoutManager(requireContext())
        recyclerInformasi.adapter       = adapter
    }

    private fun setupTab() {
        tabKategori.addOnTabSelectedListener(object : TabLayout.OnTabSelectedListener {
            override fun onTabSelected(tab: TabLayout.Tab?) {
                kategoriAktif = kategoriList.getOrElse(tab?.position ?: 0) { "Pengumuman" }
                applyFilter()
            }
            override fun onTabUnselected(tab: TabLayout.Tab?) {}
            override fun onTabReselected(tab: TabLayout.Tab?) {}
        })
    }

    private fun setupFirebase() {
        dbRef = FirebaseDatabase.getInstance().getReference("informasi")
        showLoading(true)

        firebaseListener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                masterList.clear()
                for (child in snapshot.children) {
                    val pushKey   = child.key ?: continue
                    val informasi = child.getValue(Informasi::class.java) ?: continue
                    masterList.add(Pair(pushKey, informasi))
                }
                masterList.sortByDescending { it.second.tanggal }
                showLoading(false)
                applyFilter()
            }

            override fun onCancelled(error: DatabaseError) {
                showLoading(false)
                Toast.makeText(requireContext(), "Gagal memuat informasi", Toast.LENGTH_SHORT).show()
            }
        }

        dbRef.addValueEventListener(firebaseListener)
    }

    private fun applyFilter() {
        val result = masterList
            .filter { it.second.kategori == kategoriAktif }
            .toMutableList()

        adapter.updateData(result)

        txtEmpty.text                = "Belum ada $kategoriAktif"
        layoutEmpty.visibility       = if (result.isEmpty()) View.VISIBLE else View.GONE
        recyclerInformasi.visibility = if (result.isEmpty()) View.GONE    else View.VISIBLE
    }

    private fun showLoading(isLoading: Boolean) {
        progressBar.visibility       = if (isLoading) View.VISIBLE else View.GONE
        recyclerInformasi.visibility = if (isLoading) View.GONE    else View.VISIBLE
        if (isLoading) layoutEmpty.visibility = View.GONE
    }

    override fun onDestroyView() {
        super.onDestroyView()
        if (::dbRef.isInitialized && ::firebaseListener.isInitialized) {
            dbRef.removeEventListener(firebaseListener)
        }
    }
}