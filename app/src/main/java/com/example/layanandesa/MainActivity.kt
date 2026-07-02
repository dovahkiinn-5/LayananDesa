package com.example.layanandesa

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import com.example.layanandesa.Fragment.HomeFragment
import com.example.layanandesa.Fragment.InformasiFragment
import com.example.layanandesa.Fragment.ProfilFragment
import com.example.layanandesa.Fragment.RiwayatFragment
import com.example.layanandesa.databinding.ActivityMainBinding

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        replaceFragment(HomeFragment())

        binding.bottomNav.setOnItemSelectedListener {

            when (it.itemId) {

                R.id.nav_home -> {
                    replaceFragment(HomeFragment())
                    true
                }

                R.id.nav_riwayat -> {
                    replaceFragment(RiwayatFragment())
                    true
                }

                R.id.nav_info -> {
                    replaceFragment(InformasiFragment())
                    true
                }

                R.id.nav_profil -> {
                    replaceFragment(ProfilFragment())
                    true
                }

                else -> false
            }
        }
    }

    private fun replaceFragment(fragment: androidx.fragment.app.Fragment) {
        supportFragmentManager.beginTransaction()
            .replace(R.id.fragmentContainer, fragment)
            .commit()
    }
}