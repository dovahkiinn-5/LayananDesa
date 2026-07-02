package com.example.layanandesa.Model

data class PengajuanSurat(
    var id: String = "",
    val nik: String = "",
    val nama: String = "",
    val jenisSurat: String = "",
    val tanggalLahir: String = "",
    val alasan: String = "",
    val status: String = "",
    val fotoKtp: String = "",
    val tanggalPengajuan: Long = 0L // Harus LONG karena diisi System.currentTimeMillis()
)