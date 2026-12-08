package com.example.bantu_in

import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.Toast
import androidx.activity.result.ActivityResultLauncher
import androidx.appcompat.app.AppCompatActivity
import com.journeyapps.barcodescanner.ScanContract
import com.journeyapps.barcodescanner.ScanIntentResult
import com.journeyapps.barcodescanner.ScanOptions

class PaymentMethodActivity : AppCompatActivity() {

    // 1. Deklarasi Peluncur Kamera Scanner QR
    private val barcodeLauncher: ActivityResultLauncher<ScanOptions> = registerForActivityResult(
        ScanContract()
    ) { result: ScanIntentResult ->
        if (result.contents == null) {
            // Jika user menekan tombol back / membatalkan scan kamera
            Toast.makeText(this, "Scan QRIS dibatalkan", Toast.LENGTH_SHORT).show()
        } else {
            // Jika berhasil memindai QRIS
            val dataQris = result.contents
            Toast.makeText(this, "QRIS Berhasil di-scan!", Toast.LENGTH_SHORT).show()

            // 2. Arahkan ke halaman Pembayaran membawa data QRIS
            val intent = Intent(this, PaymentConfirmationActivity::class.java).apply {
                putExtra("DATA_QRIS", dataQris)
            }
            startActivity(intent)
            finish()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_payment_method)

        val btnBWallet = findViewById<Button>(R.id.btnBWallet)
        val btnQris = findViewById<Button>(R.id.btnQris)
        // btnDana dihapus dari kodingan

        btnBWallet.setOnClickListener {
            Toast.makeText(this, "BWallet dipilih sebagai metode utama", Toast.LENGTH_SHORT).show()
            finish()
        }

        btnQris.setOnClickListener {
            // 3. Konfigurasi Tampilan Kamera Scanner
            val options = ScanOptions().apply {
                setPrompt("Arahkan kamera ke Kode QRIS Mitra")
                setBeepEnabled(true)
                setOrientationLocked(true) // Tetap true agar tidak berputar saat HP dimiringkan

                // 🔥 TAMBAHKAN BARIS INI:
                setCaptureActivity(CustomScannerActivity::class.java)

                setBarcodeImageEnabled(true)
            }
            // 4. Buka Kamera
            barcodeLauncher.launch(options)
        }
    }
}