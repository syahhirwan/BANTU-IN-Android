package com.example.bantu_in

import android.app.AlertDialog
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.ListView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response

class ActivityHistoryActivity : AppCompatActivity() {

    private lateinit var listView: ListView
    private lateinit var tvEmpty: TextView
    private lateinit var adapter: ArrayAdapter<String>

    private var rawOrderList = mutableListOf<OrderResponse>()
    private var displayList = mutableListOf<String>()

    // 🔥 PERBAIKAN 2: emailUser ditaruh di sini agar bisa dipakai semua fungsi
    private var emailUser: String = ""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_history)

        // Ambil email user dari memori HP
        val sharedPref = getSharedPreferences("UserSession", Context.MODE_PRIVATE)
        emailUser = sharedPref.getString("user_email", "") ?: ""

        listView = findViewById(R.id.lvHistory)
        tvEmpty = findViewById(R.id.tvEmptyHistory)
        adapter = ArrayAdapter(this, android.R.layout.simple_list_item_1, displayList)
        listView.adapter = adapter

        tarikDataRiwayatDariServer()

        listView.onItemClickListener = AdapterView.OnItemClickListener { _, _, position, _ ->
            val pesananTerpilih = rawOrderList[position]

            if (pesananTerpilih.status == "PENDING") {
                showCancelConfirmationDialog(pesananTerpilih._id)
            } else if (pesananTerpilih.status == "ACCEPTED") {
                // Tampilkan Opsi Chat
                AlertDialog.Builder(this)
                    .setTitle("Mitra Sedang Menuju Lokasi")
                    .setMessage("Mitra sudah menerima pesanan Anda.")
                    .setPositiveButton("CHAT MITRA") { _, _ ->
                        val intent = Intent(this, ChatActivity::class.java)
                        intent.putExtra("ORDER_ID", pesananTerpilih._id)
                        intent.putExtra("MY_ID", emailUser)
                        intent.putExtra("OTHER_NAME", pesananTerpilih.mitraNama)
                        startActivity(intent)
                    }
                    .setNegativeButton("TUTUP", null)
                    .show()
            } else {
                Toast.makeText(this, "Pesanan ini sudah selesai/batal.", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun tarikDataRiwayatDariServer() {
        BantuInApi.create().getRiwayatUser(emailUser).enqueue(object : Callback<List<OrderResponse>> {
            override fun onResponse(call: Call<List<OrderResponse>>, response: Response<List<OrderResponse>>) {
                if (response.isSuccessful && response.body() != null) {
                    rawOrderList.clear()
                    displayList.clear()
                    rawOrderList.addAll(response.body()!!)

                    if (rawOrderList.isEmpty()) {
                        tvEmpty.visibility = View.VISIBLE
                        listView.visibility = View.GONE
                    } else {
                        tvEmpty.visibility = View.GONE
                        listView.visibility = View.VISIBLE

                        for (order in rawOrderList) {
                            val statusTeks = when(order.status) {
                                "PENDING" -> "⏳ Menunggu Konfirmasi Mitra"
                                "ACCEPTED" -> "🏃 Mitra otw ke rumah atau Mitra siap membantu"
                                "COMPLETED" -> "✅ Mitra sudah selesai bantuin"
                                "REJECTED" -> "❌ Mitra menolak karena: ${order.alasanTolak ?: "alasan lain"}"
                                "CANCELLED" -> "❌ Dibatalkan oleh Anda"
                                else -> order.status
                            }
                            displayList.add("🛠️ ${order.kategoriJasa} (${order.mitraNama})\n💰 Rp${order.hargaTawaran}\n$statusTeks")
                        }
                        adapter.notifyDataSetChanged()
                    }
                }
            }
            override fun onFailure(call: Call<List<OrderResponse>>, t: Throwable) {
                Toast.makeText(this@ActivityHistoryActivity, "Gagal mengambil riwayat", Toast.LENGTH_SHORT).show()
            }
        })
    }

    private fun showCancelConfirmationDialog(orderId: String) {
        AlertDialog.Builder(this)
            .setTitle("Batalkan Pesanan?")
            .setMessage("Anda yakin ingin membatalkan pesanan ini?")
            .setPositiveButton("Ya, Batalkan") { _, _ ->
                ubahStatusPesanan(orderId, "CANCELLED")
            }
            .setNegativeButton("Kembali", null)
            .show()
    }

    private fun ubahStatusPesanan(orderId: String, statusBaru: String) {
        val request = OrderStatusRequest(orderId, statusBaru)
        BantuInApi.create().updateOrderStatus(request).enqueue(object : Callback<ApiResponse> {
            override fun onResponse(call: Call<ApiResponse>, response: Response<ApiResponse>) {
                if (response.isSuccessful) {
                    Toast.makeText(this@ActivityHistoryActivity, "Berhasil dibatalkan!", Toast.LENGTH_SHORT).show()
                    tarikDataRiwayatDariServer() // Refresh data layar
                }
            }
            override fun onFailure(call: Call<ApiResponse>, t: Throwable) {}
        })
    }
}