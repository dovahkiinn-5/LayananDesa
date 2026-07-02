package com.example.layanandesa.Model

/**
 * Model data informasi desa (Pengumuman / Agenda / Berita).
 *
 * Struktur Firebase:
 * informasi > {pushKey} > field-field di bawah
 *
 * gambar disimpan sebagai Base64 String, bisa kosong "".
 */
data class Informasi(
    val judul    : String = "",
    val isi      : String = "",
    val gambar   : String = "",   // Base64, kosong jika tidak ada gambar
    val kategori : String = "",   // "Pengumuman" / "Agenda" / "Berita"
    val tanggal  : String = ""    // format: "dd MMMM yyyy"
)
