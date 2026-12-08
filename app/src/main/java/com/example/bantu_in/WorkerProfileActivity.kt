package com.example.bantu_in

import android.app.AlertDialog
import android.content.Context
import android.os.Bundle
import android.os.CountDownTimer
import android.view.LayoutInflater
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response

class WorkerProfileActivity : AppCompatActivity() {

    private var orderCountdownTimer: CountDownTimer? = null
    private var isOrderDispatched = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_worker_profile)

        val name = intent.getStringExtra("WORKER_NAME") ?: "Nama Tidak Diketahui"
        val role = intent.getStringExtra("WORKER_ROLE") ?: "Kategori Umum"
        val distance = intent.getStringExtra("WORKER_DISTANCE") ?: "0"
        val time = intent.getStringExtra("WORKER_TIME") ?: "0"

        val tvName = findViewById<TextView>(R.id.tvWorkerName)
        val tvRole = findViewById<TextView>(R.id.tvWorkerRole)
        val tvDistanceTime = findViewById<TextView>(R.id.tvWorkerDistanceTime)
        val etHargaTawar = findViewById<EditText>(R.id.etHargaTawar)
        val btnPesan = findViewById<Button>(R.id.btnOrder)

        tvName.text = name
        tvRole.text = role
        tvDistanceTime.text = "📍 $distance KM  |  ⏳ $time Menit"

        btnPesan.setOnClickListener {
            val hargaDitawar = etHargaTawar.text.toString()
            if (hargaDitawar.isEmpty()) {
                Toast.makeText(this, "Silakan masukkan penawaran harga Anda", Toast.LENGTH_SHORT).show()
            } else {
                prosesPesananDenganJeda(name, role, hargaDitawar)
            }
        }
    }

    private fun prosesPesananDenganJeda(namaMitra: String, role: String, hargaTawaran: String) {
        isOrderDispatched = false

        val dialogView = LayoutInflater.from(this).inflate(R.layout.dialog_order_waiting, null)
        val tvCountdown = dialogView.findViewById<TextView>(R.id.tvCountdown)
        val tvStatus = dialogView.findViewById<TextView>(R.id.tvStatusOrder)
        val btnBatal = dialogView.findViewById<Button>(R.id.btnBatalOrder)
        val btnUbahHarga = dialogView.findViewById<Button>(R.id.btnUbahHarga)

        tvStatus.text = "Meneruskan ke $namaMitra..."

        val waitingDialog = AlertDialog.Builder(this)
            .setView(dialogView)
            .setCancelable(false)
            .create()

        waitingDialog.show()

        // 🔥 TIMER SUDAH DIUBAH JADI 3 DETIK (3000 ms) UNTUK TESTING
        orderCountdownTimer = object : CountDownTimer(3000, 1000) {
            override fun onTick(millisUntilFinished: Long) {
                val detikTersisa = millisUntilFinished / 1000
                tvCountdown.text = "Mengirim pesanan dalam: $detikTersisa detik"
            }

            override fun onFinish() {
                isOrderDispatched = true
                waitingDialog.dismiss()
                kirimOrderKeBackend(namaMitra, role, hargaTawaran)
            }
        }.start()

        btnBatal.setOnClickListener {
            membatalkanTimer()
            waitingDialog.dismiss()
            Toast.makeText(this, "Pesanan dibatalkan", Toast.LENGTH_SHORT).show()
        }

        btnUbahHarga.setOnClickListener {
            membatalkanTimer()
            waitingDialog.dismiss()
            tampilkanDialogUbahHarga(namaMitra, role, hargaTawaran)
        }
    }

    private fun membatalkanTimer() {
        orderCountdownTimer?.cancel()
        orderCountdownTimer = null
    }

    private fun kirimOrderKeBackend(namaMitra: String, role: String, harga: String) {
        val sharedPref = getSharedPreferences("UserSession", Context.MODE_PRIVATE)
        val emailPelanggan = sharedPref.getString("user_email", "User Anonim") ?: ""

        val orderData = OrderRequest(
            pelangganEmail = emailPelanggan,
            mitraNama = namaMitra,
            kategoriJasa = role,
            hargaTawaran = harga
        )

        BantuInApi.create().buatPesanan(orderData).enqueue(object : Callback<ApiResponse> {
            override fun onResponse(call: Call<ApiResponse>, response: Response<ApiResponse>) {
                if (response.isSuccessful) {
                    Toast.makeText(this@WorkerProfileActivity, "Pesanan Jasa $role terkirim ke Mitra!", Toast.LENGTH_LONG).show()

                    val historyPref = getSharedPreferences("RiwayatPesanan", Context.MODE_PRIVATE)
                    val riwayatLama = historyPref.getString("data_pesanan", "") ?: ""
                    val pesananBaru = "🛠️ $role: $namaMitra\n💰 Tawaran: Rp$harga\n⏳ Status: Menunggu Konfirmasi"
                    val riwayatBaru = if (riwayatLama.isEmpty()) pesananBaru else "$pesananBaru;;$riwayatLama"
                    historyPref.edit().putString("data_pesanan", riwayatBaru).apply()

                    finish() // Kembali ke peta
                } else {
                    Toast.makeText(this@WorkerProfileActivity, "Gagal mengirim pesanan. Coba lagi.", Toast.LENGTH_SHORT).show()
                }
            }

            override fun onFailure(call: Call<ApiResponse>, t: Throwable) {
                Toast.makeText(this@WorkerProfileActivity, "Koneksi Error: ${t.message}", Toast.LENGTH_SHORT).show()
            }
        })
    }

    private fun tampilkanDialogUbahHarga(namaMitra: String, role: String, hargaLama: String) {
        val input = EditText(this)
        input.setText(hargaLama)
        input.inputType = android.text.InputType.TYPE_CLASS_NUMBER
        input.setPadding(40, 40, 40, 40)

        AlertDialog.Builder(this)
            .setTitle("Ubah Tawaran Harga")
            .setMessage("Masukkan tawaran harga baru:")
            .setView(input)
            .setPositiveButton("Lanjut Pesan") { _, _ ->
                val hargaBaru = input.text.toString()
                if (hargaBaru.isNotEmpty()) {
                    prosesPesananDenganJeda(namaMitra, role, hargaBaru)
                } else {
                    Toast.makeText(this, "Harga tidak valid!", Toast.LENGTH_SHORT).show()
                }
            }
            .setNegativeButton("Batal", null)
            .show()
    }

    override fun onDestroy() {
        super.onDestroy()
        membatalkanTimer()
    }
}


