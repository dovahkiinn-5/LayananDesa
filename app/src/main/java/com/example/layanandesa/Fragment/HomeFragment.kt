package com.example.layanandesa.Fragment

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.FrameLayout
import androidx.fragment.app.Fragment
import com.example.layanandesa.AjukanSuratActivity
import com.example.layanandesa.PerbaikanDataActivity
import com.example.layanandesa.R
import com.example.layanandesa.StatusPengajuanActivity
import com.example.layanandesa.StrukturDesaActivity

class HomeFragment : Fragment(R.layout.fragment_home) {

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val menuBuat = view.findViewById<FrameLayout>(R.id.menu_buat)
        val menuStatus = view.findViewById<FrameLayout>(R.id.menu_status)
        val menuPerbaiki = view.findViewById<FrameLayout>(R.id.menu_perbaiki)
        val menuStruktur = view.findViewById<FrameLayout>(R.id.menu_struktur)

        menuBuat.setOnClickListener {
            startActivity(
                Intent(requireContext(), AjukanSuratActivity::class.java)
            )
        }

        menuStatus.setOnClickListener {
            startActivity(
                Intent(requireContext(), StatusPengajuanActivity::class.java)
            )
        }

        menuPerbaiki.setOnClickListener {
            startActivity(
                Intent(requireContext(), PerbaikanDataActivity::class.java)
            )
        }

        menuStruktur.setOnClickListener {
            startActivity(
                Intent(requireContext(), StrukturDesaActivity::class.java)
            )
        }
    }
}