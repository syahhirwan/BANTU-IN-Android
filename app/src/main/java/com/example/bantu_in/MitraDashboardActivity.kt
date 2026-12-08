package com.example.bantu_in

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.ListView
import android.widget.Switch
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationServices
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response

class MitraDashboardActivity : AppCompatActivity() {

    private lateinit var switchStatus: Switch
    private lateinit var fusedLocationClient: FusedLocationProviderClient
    private lateinit var adapterPesanan: ArrayAdapter<String>

    private val rawOrderList = mutableListOf<OrderResponse>() // Data Asli Server
    private val displayList = mutableListOf<String>()         // Data Teks untuk Layar

    private var identifier: String = ""
    private var namaMitraSesi: String = ""

    private val handlerRadar = Handler(Looper.getMainLooper())
    private val runnableRadar = object : Runnable {
        override fun run() {
            if (switchStatus.isChecked) {
                tarikPesananDariServer()
            }
            handlerRadar.postDelayed(this, 10000)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_mitra_dashboard)

        val tvNamaMitra = findViewById<TextView>(R.id.tvNamaMitra)
        val tvRoleMitra = findViewById<TextView>(R.id.tvRoleMitra)
        val lvPesananMasuk = findViewById<ListView>(R.id.lvPesananMasuk)
        val btnLogoutMitra = findViewById<Button>(R.id.btnLogoutMitra)
        switchStatus = findViewById(R.id.switchStatus)

        fusedLocationClient = LocationServices.getFusedLocationProviderClient(this)

        val sharedPref = getSharedPreferences("UserSession", Context.MODE_PRIVATE)
        identifier = sharedPref.getString("user_identifier", "") ?: ""
        namaMitraSesi = sharedPref.getString("user_name", "Mitra") ?: "Mitra"
        val role = sharedPref.getString("user_role", "Jasa")

        tvNamaMitra.text = "Halo, $namaMitraSesi!"
        tvRoleMitra.text = "Kategori: $role"

        adapterPesanan = ArrayAdapter(this, android.R.layout.simple_list_item_1, displayList)
        lvPesananMasuk.adapter = adapterPesanan

        switchStatus.setOnCheckedChangeListener { buttonView, isChecked ->
            if (buttonView.isPressed) {
                if (isChecked) {
                    switchStatus.text = "Mengaktifkan lokasi..."
                    ambilLokasiDanKirimKeServer(true)
                    handlerRadar.post(runnableRadar)
                } else {
                    switchStatus.text = "Menutup sesi..."
                    ambilLokasiDanKirimKeServer(false)
                    handlerRadar.removeCallbacks(runnableRadar)
                    rawOrderList.clear()
                    displayList.clear()
                    adapterPesanan.notifyDataSetChanged()
                }
            }
        }

        lvPesananMasuk.setOnItemClickListener { _, _, position, _ ->
            tampilkanDialogAksiPesanan(position)
        }

        btnLogoutMitra.setOnClickListener {
            ambilLokasiDanKirimKeServer(false)
            handlerRadar.removeCallbacks(runnableRadar)
            sharedPref.edit().clear().apply()
            startActivity(Intent(this, LoginActivity::class.java))
            finishAffinity()
        }
    }

    private fun tarikPesananDariServer() {
        BantuInApi.create().getPesananMasuk(namaMitraSesi).enqueue(object : Callback<List<OrderResponse>> {
            override fun onResponse(call: Call<List<OrderResponse>>, response: Response<List<OrderResponse>>) {
                if (response.isSuccessful && response.body() != null) {
                    val pesananServer = response.body()!!

                    rawOrderList.clear()
                    displayList.clear()

                    if (pesananServer.isNotEmpty()) {
                        for (order in pesananServer) {
                            rawOrderList.add(order)
                            val statusInfo = if(order.status == "ACCEPTED") "🏃 [SEDANG BERJALAN]" else "🆕 [PESANAN BARU]"
                            val teks = "$statusInfo\n🧑 ${order.pelangganEmail}\n💰 Tawaran: Rp ${order.hargaTawaran}"
                            displayList.add(teks)
                        }
                    }
                    adapterPesanan.notifyDataSetChanged()
                }
            }
            override fun onFailure(call: Call<List<OrderResponse>>, t: Throwable) {}
        })
    }

    private fun tampilkanDialogAksiPesanan(position: Int) {
        val pesanan = rawOrderList[position]

        if (pesanan.status == "PENDING") {
            // Jika pesanan baru
            AlertDialog.Builder(this)
                .setTitle("Pesanan Masuk")
                .setMessage("Terima pesanan dari ${pesanan.pelangganEmail}?")
                .setPositiveButton("TERIMA") { _, _ -> updateStatusPesanan(pesanan._id, "ACCEPTED") }
                .setNegativeButton("TOLAK") { _, _ ->
                    // Panggil dialog alasan tolak
                    tampilkanDialogAlasanTolak(pesanan._id)
                }
                .show()
        } else if (pesanan.status == "ACCEPTED") {
            // 🔥 LOGIKA BARU: Tambahkan opsi Chat untuk Mitra
            AlertDialog.Builder(this)
                .setTitle("Tugas Sedang Berjalan")
                .setMessage("Pilih tindakan untuk pesanan ini:")
                .setPositiveButton("SUDAH SELESAI") { _, _ -> updateStatusPesanan(pesanan._id, "COMPLETED") }
                .setNeutralButton("CHAT PELANGGAN") { _, _ ->
                    val intent = Intent(this, ChatActivity::class.java)
                    intent.putExtra("ORDER_ID", pesanan._id)
                    intent.putExtra("MY_ID", pesanan.mitraNama) // Nama Mitra sbg pengirim
                    intent.putExtra("OTHER_NAME", pesanan.pelangganEmail)
                    startActivity(intent)
                }
                .setNegativeButton("TUTUP", null)
                .show()
        }
    }

    // 🔥 FITUR BARU: Dialog Pemilihan Alasan Tolak
    private fun tampilkanDialogAlasanTolak(orderId: String) {
        val alasanOptions = arrayOf("Harganya ga cocok", "Kejauhan", "Tulis alasan lain...")
        var selectedItem = 0

        AlertDialog.Builder(this)
            .setTitle("Kenapa Anda Menolak?")
            .setSingleChoiceItems(alasanOptions, 0) { _, which ->
                selectedItem = which
            }
            .setPositiveButton("KIRIM") { _, _ ->
                if (selectedItem == 2) { // Jika pilih "Tulis alasan lain..."
                    val input = android.widget.EditText(this)
                    input.hint = "Ketik alasan di sini..."
                    input.setPadding(40, 40, 40, 40)

                    AlertDialog.Builder(this)
                        .setTitle("Alasan Lainnya")
                        .setView(input)
                        .setPositiveButton("KIRIM") { _, _ ->
                            val alasanManual = input.text.toString().ifEmpty { "Alasan tidak disebutkan" }
                            updateStatusPesanan(orderId, "REJECTED", alasanManual)
                        }
                        .setNegativeButton("BATAL", null)
                        .show()
                } else {
                    // Jika pilih harga/kejauhan
                    updateStatusPesanan(orderId, "REJECTED", alasanOptions[selectedItem])
                }
            }
            .setNegativeButton("Batal", null)
            .show()
    }

    // 🔥 PERBAIKAN: Fungsi ini sekarang siap menerima 'alasan'
    private fun updateStatusPesanan(orderId: String, statusBaru: String, alasan: String? = null) {
        val request = OrderStatusRequest(orderId, statusBaru, alasan) // Alasan diselipkan ke request
        BantuInApi.create().updateOrderStatus(request).enqueue(object : Callback<ApiResponse> {
            override fun onResponse(call: Call<ApiResponse>, response: Response<ApiResponse>) {
                if (response.isSuccessful) {
                    Toast.makeText(this@MitraDashboardActivity, "Status diperbarui!", Toast.LENGTH_SHORT).show()
                    tarikPesananDariServer() // Refresh data layar seketika
                }
            }
            override fun onFailure(call: Call<ApiResponse>, t: Throwable) {}
        })
    }

    // Fungsi GPS Lokasi
    private fun ambilLokasiDanKirimKeServer(isOnline: Boolean) {
        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED) return
        fusedLocationClient.lastLocation.addOnSuccessListener { location ->
            if (location != null) kirimStatusApi(isOnline, location.latitude, location.longitude)
        }
    }

    private fun kirimStatusApi(isOnline: Boolean, lat: Double, lng: Double) {
        val request = StatusUpdateRequest(identifier, isOnline, lat, lng)
        BantuInApi.create().updateWorkerStatus(request).enqueue(object : Callback<ApiResponse> {
            override fun onResponse(call: Call<ApiResponse>, response: Response<ApiResponse>) {
                if (response.isSuccessful) switchStatus.text = if(isOnline) "Status: ONLINE (Menerima Pesanan)" else "Status: OFFLINE"
            }
            override fun onFailure(call: Call<ApiResponse>, t: Throwable) {}
        })
    }

    override fun onDestroy() {
        super.onDestroy()
        handlerRadar.removeCallbacks(runnableRadar)
    }
}