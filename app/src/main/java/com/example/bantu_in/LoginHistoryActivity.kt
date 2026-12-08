package com.example.bantu_in

import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity

class LoginHistoryActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_login_history)

        // 🔥 WAJIB ADA: Mencari ID tombol dari file XML
        val btnKeluarkan = findViewById<Button>(R.id.btnKeluarkan)
        val layoutDevice2 = findViewById<LinearLayout>(R.id.layoutDevice2)

        btnKeluarkan.setOnClickListener {
            // Menghilangkan layout perangkat ke-2 saat tombol diklik
            layoutDevice2.visibility = View.GONE
            Toast.makeText(this, "Berhasil mengeluarkan perangkat Windows!", Toast.LENGTH_SHORT).show()
        }
    }
}