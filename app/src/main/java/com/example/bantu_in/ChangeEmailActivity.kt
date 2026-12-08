package com.example.bantu_in

import android.content.SharedPreferences
import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response
import android.content.Intent

class ChangeEmailActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_change_email)

        val etCurrentEmail = findViewById<EditText>(R.id.etCurrentEmail)
        val etNewEmail = findViewById<EditText>(R.id.etNewEmail)
        val btnVerifyEmail = findViewById<Button>(R.id.btnVerifyEmail)

        val sharedPref = getSharedPreferences("UserSession", MODE_PRIVATE)
        val savedEmail = sharedPref.getString("user_email", "") ?: ""

        // Logika perbaikan:
        if (savedEmail.contains("@")) {
            etCurrentEmail.setText(savedEmail)
        } else {
            etCurrentEmail.setText("Email tidak tersedia")
        }

        // Kunci agar tidak bisa diedit manual
        etCurrentEmail.isEnabled = false

        // Aksi Ganti Email
        btnVerifyEmail.setOnClickListener {
            val emailBaru = etNewEmail.text.toString().trim().lowercase()

            if (emailBaru.isEmpty() || !emailBaru.contains("@")) {
                Toast.makeText(this, "Format email baru tidak valid!", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            // Mematikan tombol sementara loading
            btnVerifyEmail.isEnabled = false
            btnVerifyEmail.text = "Loading..."

            // 🚀 MENGIRIM REQUEST KE SERVER REPLIT
            val request = UpdateEmailRequest(oldEmail = savedEmail, newEmail = emailBaru)
            val api = BantuInApi.create()

            api.updateEmail(request).enqueue(object : Callback<ApiResponse> {
                override fun onResponse(call: Call<ApiResponse>, response: Response<ApiResponse>) {
                    btnVerifyEmail.isEnabled = true
                    btnVerifyEmail.text = "Verifikasi"

                    if (response.isSuccessful) {
                        Toast.makeText(this@ChangeEmailActivity, "Email diubah! Silakan login ulang.", Toast.LENGTH_LONG).show()

                        // 🔥 1. Hapus SEMUA sesi pengguna (Logout)
                        sharedPref.edit().clear().apply()

                        // 🔥 2. Lempar ke halaman Login & hancurkan riwayat halaman sebelumnya
                        val intent = Intent(this@ChangeEmailActivity, LoginActivity::class.java)
                        // FLAG ini mencegah user menekan tombol 'Back' ke halaman sebelumnya
                        intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                        startActivity(intent)
                        finish() // Tutup halaman ini

                    } else {
                        Toast.makeText(this@ChangeEmailActivity, "Gagal: Email sudah terdaftar", Toast.LENGTH_SHORT).show()
                    }
                }

                override fun onFailure(call: Call<ApiResponse>, t: Throwable) {
                    btnVerifyEmail.isEnabled = true
                    btnVerifyEmail.text = "Verifikasi"
                    Toast.makeText(this@ChangeEmailActivity, "Koneksi ke server gagal", Toast.LENGTH_SHORT).show()
                }
            })
        }
    }
}