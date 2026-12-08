package com.example.bantu_in

import android.content.Intent
import android.content.SharedPreferences
import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response

class ChangePasswordActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_change_password)

        val etOldPassword = findViewById<EditText>(R.id.etOldPassword)
        val etNewPassword = findViewById<EditText>(R.id.etNewPassword)
        val btnSimpanPassword = findViewById<Button>(R.id.btnSimpanPassword)

        // Mengambil email dari sesi saat ini untuk dikirim ke server
        val sharedPref = getSharedPreferences("UserSession", MODE_PRIVATE)
        val userEmail = sharedPref.getString("user_email", "") ?: ""

        btnSimpanPassword.setOnClickListener {
            val oldPass = etOldPassword.text.toString().trim()
            val newPass = etNewPassword.text.toString().trim()

            if (oldPass.isEmpty() || newPass.isEmpty()) {
                Toast.makeText(this, "Semua kolom wajib diisi!", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            if (userEmail.isEmpty()) {
                Toast.makeText(this, "Sesi tidak valid, silakan login ulang terlebih dahulu.", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            // Mematikan tombol sementara loading
            btnSimpanPassword.isEnabled = false
            btnSimpanPassword.text = "Loading..."

            // 🚀 MENGIRIM REQUEST KE SERVER REPLIT
            val request = UpdatePasswordRequest(email = userEmail, oldPassword = oldPass, newPassword = newPass)
            val api = BantuInApi.create()

            api.updatePassword(request).enqueue(object : Callback<ApiResponse> {
                override fun onResponse(call: Call<ApiResponse>, response: Response<ApiResponse>) {
                    btnSimpanPassword.isEnabled = true
                    btnSimpanPassword.text = "Simpan Password"

                    if (response.isSuccessful) {
                        Toast.makeText(this@ChangePasswordActivity, "Password diubah! Silakan login ulang.", Toast.LENGTH_LONG).show()

                        // 🔥 1. SAPU BERSIH SESI PENGGUNA (LOGOUT)
                        sharedPref.edit().clear().apply()

                        // 🔥 2. LEMPAR KE HALAMAN LOGIN & HANCURKAN RIWAYAT HALAMAN
                        val intent = Intent(this@ChangePasswordActivity, LoginActivity::class.java)
                        intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                        startActivity(intent)
                        finish()

                    } else {
                        Toast.makeText(this@ChangePasswordActivity, "Gagal: Kata sandi lama salah!", Toast.LENGTH_SHORT).show()
                    }
                }

                override fun onFailure(call: Call<ApiResponse>, t: Throwable) {
                    btnSimpanPassword.isEnabled = true
                    btnSimpanPassword.text = "Simpan Password"
                    Toast.makeText(this@ChangePasswordActivity, "Koneksi ke server gagal", Toast.LENGTH_SHORT).show()
                }
            })
        }
    }
}