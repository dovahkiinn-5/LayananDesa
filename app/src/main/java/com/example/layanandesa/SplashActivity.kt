package com.example.layanandesa

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class SplashActivity : AppCompatActivity() {

    private val permissionLauncher =

        registerForActivityResult(

            ActivityResultContracts.RequestMultiplePermissions()

        ) {

            lanjutkanApp()
        }

    override fun onCreate(
        savedInstanceState: Bundle?
    ) {

        super.onCreate(
            savedInstanceState
        )

        setContentView(
            R.layout.activity_splash
        )

        mintaIzin()
    }

    private fun mintaIzin() {

        val permissions =
            mutableListOf<String>()

        /* Kamera */

        if (

            ContextCompat.checkSelfPermission(

                this,

                Manifest.permission.CAMERA

            )

            != PackageManager.PERMISSION_GRANTED

        ) {

            permissions.add(

                Manifest.permission.CAMERA
            )
        }

        /* Android 12 kebawah */

        if (

            Build.VERSION.SDK_INT <=
            Build.VERSION_CODES.S

        ) {

            if (

                ContextCompat.checkSelfPermission(

                    this,

                    Manifest.permission.READ_EXTERNAL_STORAGE

                )

                != PackageManager.PERMISSION_GRANTED

            ) {

                permissions.add(

                    Manifest.permission.READ_EXTERNAL_STORAGE
                )
            }
        }

        if (

            permissions.isNotEmpty()

        ) {

            permissionLauncher.launch(

                permissions.toTypedArray()
            )

        }

        else {

            lanjutkanApp()
        }
    }

    private fun lanjutkanApp() {

        lifecycleScope.launch {

            delay(2500)

            val pref =

                getSharedPreferences(

                    "user_session",

                    MODE_PRIVATE
                )

            val rememberMe =

                pref.getBoolean(

                    "remember_me",

                    false
                )

            val nik =

                pref.getString(

                    "nik",

                    null
                )

            if (

                rememberMe &&
                nik != null

            ) {

                startActivity(

                    Intent(

                        this@SplashActivity,

                        MainActivity::class.java
                    )
                )

            }

            else {

                startActivity(

                    Intent(

                        this@SplashActivity,

                        LoginActivity::class.java
                    )
                )
            }

            finish()
        }
    }
}