package com.example.bantu_in

import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response

class AccountActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_account)

        // Bind ID XML
        val btnGantiEmail: Button = findViewById(R.id.btnGantiEmail)
        val btnGantiPassword: Button = findViewById(R.id.btnGantiPin)
        val btnRiwayatMasuk: Button = findViewById(R.id.btnRiwayatMasuk)
        val btnMetodePembayaran: Button = findViewById(R.id.btnMetodePembayaran)
        val btnAktivitas: Button = findViewById(R.id.btnAktivitas)
        val btnHapusAkun: Button = findViewById(R.id.btnHapusAkun)
        val btnLogOut: Button = findViewById(R.id.btnLogOut)

        // Navigasi
        btnGantiEmail.setOnClickListener { startActivity(Intent(this, ChangeEmailActivity::class.java)) }
        btnGantiPassword.setOnClickListener { startActivity(Intent(this, ChangePasswordActivity::class.java)) }
        btnRiwayatMasuk.setOnClickListener { startActivity(Intent(this, LoginHistoryActivity::class.java)) }
        btnMetodePembayaran.setOnClickListener { startActivity(Intent(this, PaymentMethodActivity::class.java)) }
        btnAktivitas.setOnClickListener { startActivity(Intent(this, ActivityHistoryActivity::class.java)) }

        btnHapusAkun.setOnClickListener {
            showDeleteConfirmationDialog()
        }

        btnLogOut.setOnClickListener { keluarKeGerbangLogin() }
    }

    private fun showDeleteConfirmationDialog() {
        android.app.AlertDialog.Builder(this)
            .setTitle("Hapus Akun Permanen")
            .setMessage("Tindakan ini tidak dapat dibatalkan. Semua data profil, riwayat pesanan, dan pengaturan Anda akan dihapus selamanya dari sistem BANTU-IN.\n\nApakah Anda yakin ingin melanjutkan?")
            .setPositiveButton("Ya, Hapus Permanen") { _, _ ->
                executeDeleteAccount()
            }
            .setNegativeButton("Batal", null)
            .show()
    }

    private fun executeDeleteAccount() {
        val sharedPref = getSharedPreferences("UserSession", MODE_PRIVATE)
        val identifier = sharedPref.getString("user_identifier", "") ?: ""

        if (identifier.isEmpty()) {
            Toast.makeText(this, "Sesi tidak valid", Toast.LENGTH_SHORT).show()
            return
        }

        // Tampilkan indikator loading
        Toast.makeText(this, "Memproses penghapusan...", Toast.LENGTH_SHORT).show()

        BantuInApi.create().deleteUserAccount(identifier).enqueue(object : Callback<ApiResponse> {
            override fun onResponse(call: Call<ApiResponse>, response: Response<ApiResponse>) {
                if (response.isSuccessful) {
                    Toast.makeText(this@AccountActivity, "Akun Berhasil Dihapus Permanen", Toast.LENGTH_LONG).show()
                    // Logout dan bersihkan sesi memori lokal
                    keluarKeGerbangLogin()
                } else {
                    Toast.makeText(this@AccountActivity, "Gagal menghapus akun. Coba lagi.", Toast.LENGTH_SHORT).show()
                }
            }

            override fun onFailure(call: Call<ApiResponse>, t: Throwable) {
                // Skenario Offline / Jaringan Buruk
                Toast.makeText(this@AccountActivity, "Tidak ada koneksi internet. Penghapusan gagal.", Toast.LENGTH_LONG).show()
            }
        })
    }

    override fun onResume() {
        super.onResume()
        loadProfileData()
    }

    // 🔥 KITA HANYA PAKAI SATU FUNGSI INI SAJA
    private fun loadProfileData() {
        val sharedPref = getSharedPreferences("UserSession", MODE_PRIVATE)
        val identifier = sharedPref.getString("user_identifier", "") ?: ""

        // 1. CEK IDENTIFIER
        if (identifier.isEmpty()) {
            Toast.makeText(this, "Sesi kosong! Silakan Logout dan Login ulang.", Toast.LENGTH_LONG).show()
            findViewById<TextView>(R.id.tvUserName).text = "Data Kosong"
            findViewById<TextView>(R.id.tvUserEmail).text = "Silakan login ulang"
            return
        }

        // Panggil API Backend
        BantuInApi.create().getUserProfile(identifier).enqueue(object : Callback<UserProfile> {
            override fun onResponse(call: Call<UserProfile>, response: Response<UserProfile>) {
                if (response.isSuccessful && response.body() != null) {
                    // 2. SUKSES MENGAMBIL DATA
                    val user = response.body()!!
                    findViewById<TextView>(R.id.tvUserName).text = user.name
                    findViewById<TextView>(R.id.tvUserEmail).text = user.email
                } else {
                    // 3. SERVER MERESPON TAPI GAGAL
                    Toast.makeText(this@AccountActivity, "Server Error Code: ${response.code()}", Toast.LENGTH_LONG).show()
                    findViewById<TextView>(R.id.tvUserName).text = "Gagal Memuat"
                    findViewById<TextView>(R.id.tvUserEmail).text = "Cek terminal Backend"
                }
            }

            override fun onFailure(call: Call<UserProfile>, t: Throwable) {
                Toast.makeText(this@AccountActivity, "Koneksi Gagal: ${t.message}", Toast.LENGTH_LONG).show()
                findViewById<TextView>(R.id.tvUserName).text = "Koneksi Terputus"
            }
        })
    }

    private fun keluarKeGerbangLogin() {
        // Bersihkan sesi saat log out
        val sharedPref = getSharedPreferences("UserSession", MODE_PRIVATE)
        sharedPref.edit().clear().apply()

        val intent = Intent(this, LoginActivity::class.java)
        startActivity(intent)
        finishAffinity()
    }
}