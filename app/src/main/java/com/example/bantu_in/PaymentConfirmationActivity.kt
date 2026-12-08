package com.example.bantu_in

import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity

class PaymentConfirmationActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_payment_confirmation)

        val tvDataQris = findViewById<TextView>(R.id.tvDataQris)
        val btnSelesai = findViewById<Button>(R.id.btnSelesai) // Bind tombol selesai

        // Menangkap data hasil Scan kamera tadi
        val dataHasilScan = intent.getStringExtra("DATA_QRIS") ?: "QR tidak valid"

        tvDataQris.text = "Data Pembayaran Diterima:\n\n$dataHasilScan"

        // Fungsi ketika tombol selesai ditekan
        btnSelesai.setOnClickListener {
            // Kembali ke halaman Peta (MainActivity)
            val intent = Intent(this, MainActivity::class.java)
            // Bersihkan tumpukan halaman sebelumnya agar rapi
            intent.flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_NEW_TASK
            startActivity(intent)
            finish()
        }
    }
}