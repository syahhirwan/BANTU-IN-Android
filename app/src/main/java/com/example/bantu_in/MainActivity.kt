package com.example.bantu_in

import android.app.AlertDialog
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Bundle
import android.util.Log
import android.view.Gravity
import android.view.View
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import androidx.cardview.widget.CardView
import org.osmdroid.config.Configuration
import org.osmdroid.tileprovider.tilesource.OnlineTileSourceBase
import org.osmdroid.util.GeoPoint
import org.osmdroid.util.MapTileIndex
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.Marker
import org.osmdroid.views.overlay.Polyline
import org.osmdroid.views.overlay.mylocation.GpsMyLocationProvider
import org.osmdroid.views.overlay.mylocation.MyLocationNewOverlay
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response
import java.io.File
import java.io.IOException
import java.util.Locale

class MainActivity : AppCompatActivity(), LocationListener {

    private lateinit var map: MapView
    private lateinit var locationManager: LocationManager
    private lateinit var myLocationOverlay: MyLocationNewOverlay
    private lateinit var spinnerJasa: Spinner

    // VARIABEL FITUR PESANAN AKTIF
    private lateinit var cvActiveOrder: CardView
    private lateinit var tvActiveStatus: TextView
    private lateinit var tvActiveMitraName: TextView
    private lateinit var btnChatMitraUtama: Button
    private var emailUser: String = ""

    private var currentGeoPoint: GeoPoint? = null
    private val LOCATION_PERMISSION_REQ_CODE = 1001

    // BASIC KEY DARI DASHBOARD HEIGIT
    private val ORS_API_KEY = "eyJvcmciOiI1YjNjZTM1OTc4NTExMTAwMDFjZjYyNDgiLCJpZCI6ImU5MzNjMTdiOGI5NTQzNmQ4Y2ZmZDI0NGVmZmVjYjI0IiwiaCI6Im11cm11cjY0In0="

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        // 1. Tarik email dari sesi login (SharedPreferences)
        val sharedPref = getSharedPreferences("UserSession", Context.MODE_PRIVATE)
        emailUser = sharedPref.getString("user_email", "") ?: ""

        // 2. Hubungkan CardView Pesanan Aktif ke Layout XML
        cvActiveOrder = findViewById(R.id.cvActiveOrder)
        tvActiveStatus = findViewById(R.id.tvActiveStatus)
        tvActiveMitraName = findViewById(R.id.tvActiveMitraName)
        btnChatMitraUtama = findViewById(R.id.btnChatMitraUtama)

        // 3. Konfigurasi Peta (OSMDroid + Esri World Street Map)
        val ctx: Context = applicationContext
        val osmConfig = Configuration.getInstance()
        osmConfig.load(ctx, ctx.getSharedPreferences("osmdroid_esri_prefs", Context.MODE_PRIVATE))
        osmConfig.userAgentValue = "BantuInApp/1.0"
        val osmCacheDir = File(ctx.cacheDir, "osmdroid_esri_cache")
        osmConfig.osmdroidBasePath = osmCacheDir
        osmConfig.osmdroidTileCache = File(osmCacheDir, "tiles")

        val esriStreetMap = object : OnlineTileSourceBase(
            "EsriWorldStreetMap",
            0,
            19,
            256,
            "",
            arrayOf("https://server.arcgisonline.com/ArcGIS/rest/services/World_Street_Map/MapServer/tile/")
        ) {
            override fun getTileURLString(pMapTileIndex: Long): String {
                return baseUrl +
                        MapTileIndex.getZoom(pMapTileIndex) + "/" +
                        MapTileIndex.getY(pMapTileIndex) + "/" +
                        MapTileIndex.getX(pMapTileIndex)
            }
        }

        // TEMPELKAN MAP DAN TOMBOL PENCARIAN KE DALAM CONSTRAINT LAYOUT XML
        val rootLayout = findViewById<androidx.constraintlayout.widget.ConstraintLayout>(R.id.rootConstraintLayout)

        val mapContainer = FrameLayout(this)
        mapContainer.layoutParams = androidx.constraintlayout.widget.ConstraintLayout.LayoutParams(
            androidx.constraintlayout.widget.ConstraintLayout.LayoutParams.MATCH_PARENT,
            androidx.constraintlayout.widget.ConstraintLayout.LayoutParams.MATCH_PARENT
        )

        map = MapView(this).apply {
            setTileSource(esriStreetMap)
            setMultiTouchControls(true)
            minZoomLevel = 4.0
            maxZoomLevel = 19.0
            isTilesScaledToDpi = true
            layoutParams = FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
            )
        }
        map.controller.setZoom(16.0)

        myLocationOverlay = MyLocationNewOverlay(GpsMyLocationProvider(this), map).apply {
            enableMyLocation()
            enableFollowLocation()
        }
        map.overlays.add(myLocationOverlay)
        mapContainer.addView(map)

        val btnAkun = Button(this).apply {
            text = "👤"
            textSize = 24f
            typeface = Typeface.DEFAULT_BOLD
            setBackgroundColor(Color.WHITE)
            setTextColor(Color.BLACK)
            setPadding(0, 0, 0, 0)
            layoutParams = FrameLayout.LayoutParams(140, 140).apply {
                gravity = Gravity.TOP or Gravity.END
                setMargins(0, 300, 50, 0)
            }
        }
        mapContainer.addView(btnAkun)

        val buttonContainer = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(50, 40, 50, 50)
            setBackgroundColor(Color.parseColor("#F5F5F5"))
            layoutParams = FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                gravity = Gravity.BOTTOM
            }
        }

        val tvLabelPilih = TextView(this).apply {
            text = "Pilih Layanan yang Dibutuhkan:"
            textSize = 14f
            setTypeface(null, Typeface.BOLD)
            setTextColor(Color.parseColor("#333333"))
            setPadding(0, 0, 0, 15)
        }

        spinnerJasa = Spinner(this).apply {
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 130).apply {
                setMargins(0, 0, 0, 30)
            }
            setBackgroundColor(Color.WHITE)
        }

        val arrayJasa = arrayOf("Pijat", "Cleaning Service", "Listrik", "Sol Sepatu")
        val adapter = ArrayAdapter(this, android.R.layout.simple_spinner_item, arrayJasa)
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        spinnerJasa.adapter = adapter

        val btnCari = Button(this).apply {
            text = "CARI MITRA TERDEKAT"
            textSize = 16f
            typeface = Typeface.DEFAULT_BOLD
            setBackgroundColor(Color.parseColor("#4CAF50"))
            setTextColor(Color.WHITE)
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 150)
        }

        buttonContainer.addView(tvLabelPilih)
        buttonContainer.addView(spinnerJasa)
        buttonContainer.addView(btnCari)
        mapContainer.addView(buttonContainer)

        rootLayout.addView(mapContainer, 0)

        // Inisialisasi GPS
        locationManager = getSystemService(Context.LOCATION_SERVICE) as LocationManager
        checkLocationPermissions()

        btnCari.setOnClickListener {
            val jasaDipilih = spinnerJasa.selectedItem.toString()
            findNearbyWorkers(jasaDipilih)
        }

        btnAkun.setOnClickListener {
            val intent = Intent(this, AccountActivity::class.java)
            startActivity(intent)
        }
    }

    private fun cekPesananAktif() {
        if (emailUser.isEmpty()) return

        BantuInApi.create().getRiwayatUser(emailUser).enqueue(object : Callback<List<OrderResponse>> {
            override fun onResponse(call: Call<List<OrderResponse>>, response: Response<List<OrderResponse>>) {
                if (response.isSuccessful && response.body() != null) {
                    val daftarPesanan = response.body()!!
                    val pesananBerjalan = daftarPesanan.firstOrNull { it.status == "PENDING" || it.status == "ACCEPTED" }

                    if (pesananBerjalan != null) {
                        cvActiveOrder.visibility = View.VISIBLE
                        tvActiveMitraName.text = "Mitra: ${pesananBerjalan.mitraNama} (${pesananBerjalan.kategoriJasa})"

                        if (pesananBerjalan.status == "PENDING") {
                            tvActiveStatus.text = "Mencari Mitra... ⏳"
                            btnChatMitraUtama.visibility = View.GONE
                        } else if (pesananBerjalan.status == "ACCEPTED") {
                            tvActiveStatus.text = "Mitra sedang menuju lokasi 🏃"
                            btnChatMitraUtama.visibility = View.VISIBLE

                            btnChatMitraUtama.setOnClickListener {
                                val intent = Intent(this@MainActivity, ChatActivity::class.java)
                                intent.putExtra("ORDER_ID", pesananBerjalan._id)
                                intent.putExtra("MY_ID", emailUser)
                                intent.putExtra("OTHER_NAME", pesananBerjalan.mitraNama)
                                startActivity(intent)
                            }
                        }
                    } else {
                        cvActiveOrder.visibility = View.GONE
                    }
                }
            }

            override fun onFailure(call: Call<List<OrderResponse>>, t: Throwable) {}
        })
    }

    override fun onResume() {
        super.onResume()
        map.onResume()
        myLocationOverlay.enableMyLocation()
        myLocationOverlay.enableFollowLocation()
        cekPesananAktif()
    }

    override fun onPause() {
        super.onPause()
        map.onPause()
        myLocationOverlay.disableMyLocation()
        myLocationOverlay.disableFollowLocation()
        locationManager.removeUpdates(this)
    }

    private fun checkLocationPermissions() {
        if (checkSelfPermission(android.Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED) {
            startGPSUpdates()
        } else {
            requestPermissions(
                arrayOf(
                    android.Manifest.permission.ACCESS_FINE_LOCATION,
                    android.Manifest.permission.ACCESS_COARSE_LOCATION
                ),
                LOCATION_PERMISSION_REQ_CODE
            )
        }
    }

    private fun startGPSUpdates() {
        try {
            locationManager.requestLocationUpdates(LocationManager.GPS_PROVIDER, 2000L, 1f, this)
            locationManager.requestLocationUpdates(LocationManager.NETWORK_PROVIDER, 2000L, 1f, this)
            val lastGps = locationManager.getLastKnownLocation(LocationManager.GPS_PROVIDER)
            val lastNet = locationManager.getLastKnownLocation(LocationManager.NETWORK_PROVIDER)
            val loc = lastGps ?: lastNet
            if (loc != null) onLocationChanged(loc)
        } catch (e: SecurityException) {
            e.printStackTrace()
        }
    }

    override fun onLocationChanged(location: Location) {
        val newPoint = GeoPoint(location.latitude, location.longitude)
        currentGeoPoint = newPoint
        map.controller.animateTo(newPoint)
    }

    private fun findNearbyWorkers(kategoriJasa: String) {
        val api = BantuInApi.create()
        val loc = currentGeoPoint ?: GeoPoint(3.595196, 98.672226)
        val radiusPencarianKm = 10.0

        api.getNearbyWorkers(loc.latitude, loc.longitude, radiusPencarianKm, kategoriJasa).enqueue(object : Callback<List<UserResponse>> {
            override fun onResponse(call: Call<List<UserResponse>>, response: Response<List<UserResponse>>) {
                if (response.isSuccessful) {
                    val daftarTukang = response.body() ?: emptyList()

                    val markersToRemove = map.overlays.filterIsInstance<Marker>()
                    val linesToRemove = map.overlays.filterIsInstance<Polyline>()
                    map.overlays.removeAll(markersToRemove)
                    map.overlays.removeAll(linesToRemove)

                    if (daftarTukang.isNotEmpty()) {
                        for (tukang in daftarTukang) {
                            val coord0 = tukang.location.coordinates[0]
                            val coord1 = tukang.location.coordinates[1]

                            var finalLat = coord1
                            var finalLng = coord0
                            if (coord0 < coord1 && coord0 < 20.0) {
                                finalLat = coord0
                                finalLng = coord1
                            }

                            val posisiTukang = GeoPoint(finalLat, finalLng)
                            gambarMarkerKePeta(tukang, posisiTukang)
                        }
                        map.controller.animateTo(loc)
                        Toast.makeText(this@MainActivity, "Menemukan ${daftarTukang.size} mitra.", Toast.LENGTH_LONG).show()
                    } else {
                        Toast.makeText(this@MainActivity, "Maaf, tidak ada mitra di sekitar Anda.", Toast.LENGTH_LONG).show()
                        map.invalidate()
                    }
                } else {
                    Toast.makeText(this@MainActivity, "Gagal memproses data", Toast.LENGTH_SHORT).show()
                }
            }

            override fun onFailure(call: Call<List<UserResponse>>, t: Throwable) {
                Toast.makeText(this@MainActivity, "Masalah Koneksi Server", Toast.LENGTH_SHORT).show()
            }
        })
    }

    private fun gambarMarkerKePeta(tukang: UserResponse, posisi: GeoPoint) {
        val marker = Marker(map).apply {
            this.position = posisi
            setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
            title = tukang.name
            snippet = "Ketuk lagi untuk hitung rute & profil..."

            icon = when (tukang.role) {
                "Pijat" -> resources.getDrawable(R.drawable.ic_pijat, null)
                "Cleaning Service" -> resources.getDrawable(R.drawable.ic_cs, null)
                "Listrik" -> resources.getDrawable(R.drawable.ic_listrik, null)
                "Sol Sepatu" -> resources.getDrawable(R.drawable.ic_sol, null)
                else -> resources.getDrawable(R.drawable.ic_cs, null)
            }

            setOnMarkerClickListener { m, _ ->
                val userLoc = currentGeoPoint ?: GeoPoint(3.595196, 98.672226)
                Toast.makeText(this@MainActivity, "Menghitung rute ke ${tukang.name}...", Toast.LENGTH_SHORT).show()
                drawRouteAndShowDialog(userLoc, m.position, tukang, m)
                true
            }
        }
        map.overlays.add(marker)
        map.invalidate()
    }

    private fun drawRouteAndShowDialog(start: GeoPoint, end: GeoPoint, tukang: UserResponse, marker: Marker) {
        val linesToRemove = map.overlays.filterIsInstance<Polyline>()
        map.overlays.removeAll(linesToRemove)

        val orsUrl = "https://api.heigit.org/openrouteservice/v2/directions/driving-car" +
                "?start=${start.longitude},${start.latitude}" +
                "&end=${end.longitude},${end.latitude}"

        val client = okhttp3.OkHttpClient()
        val request = okhttp3.Request.Builder()
            .url(orsUrl)
            .header("Authorization", ORS_API_KEY.trim())
            .header("Accept", "application/json, application/geo+json")
            .header("User-Agent", "BantuInDemo/1.0 (Android)")
            .build()

        client.newCall(request).enqueue(object : okhttp3.Callback {
            override fun onFailure(call: okhttp3.Call, e: IOException) {
                Log.e("ORS_ROUTE", "Network error: ${e.message}", e)
                runOnUiThread {
                    Toast.makeText(this@MainActivity, "Gagal terhubung ke server rute", Toast.LENGTH_SHORT).show()
                }
            }

            override fun onResponse(call: okhttp3.Call, response: okhttp3.Response) {
                val jsonString = response.body?.string()
                if (!response.isSuccessful || jsonString.isNullOrEmpty()) {
                    Log.e("ORS_ROUTE", "HTTP ${response.code}: $jsonString")
                    runOnUiThread {
                        Toast.makeText(this@MainActivity, "Gagal menghitung rute (Kode: ${response.code})", Toast.LENGTH_SHORT).show()
                    }
                    return
                }

                try {
                    val jsonObject = org.json.JSONObject(jsonString)
                    val features = jsonObject.getJSONArray("features")
                    if (features.length() > 0) {
                        val featureUtama = features.getJSONObject(0)
                        val summary = featureUtama.getJSONObject("properties").getJSONObject("summary")
                        val jarakMeter = summary.optDouble("distance", 0.0)
                        val durasiDetik = summary.optDouble("duration", 0.0)
                        val jarakKm = String.format(Locale.US, "%.2f", jarakMeter / 1000.0)
                        val waktuMenit = Math.round(durasiDetik / 60.0).toString()

                        val geometry = featureUtama.getJSONObject("geometry")
                        val coordinates = geometry.getJSONArray("coordinates")

                        val daftarTitikJalan = ArrayList<GeoPoint>()
                        for (i in 0 until coordinates.length()) {
                            val koordinatTunggal = coordinates.getJSONArray(i)
                            daftarTitikJalan.add(GeoPoint(koordinatTunggal.getDouble(1), koordinatTunggal.getDouble(0)))
                        }

                        runOnUiThread {
                            val garisRute = Polyline().apply {
                                setPoints(daftarTitikJalan)
                                outlinePaint.color = Color.parseColor("#2196F3")
                                outlinePaint.strokeWidth = 10f
                                outlinePaint.strokeCap = Paint.Cap.ROUND
                                outlinePaint.isAntiAlias = true
                            }
                            map.overlays.add(garisRute)

                            marker.snippet = "$jarakKm KM | $waktuMenit Menit"
                            marker.showInfoWindow()
                            map.invalidate()

                            showProfileDialog(tukang, jarakKm, waktuMenit)
                        }
                    } else {
                        runOnUiThread {
                            Toast.makeText(this@MainActivity, "Rute tidak ditemukan", Toast.LENGTH_SHORT).show()
                        }
                    }
                } catch (e: Exception) {
                    Log.e("ORS_ROUTE", "Parse error: ${e.message}", e)
                    runOnUiThread {
                        Toast.makeText(this@MainActivity, "Format data rute tidak valid", Toast.LENGTH_SHORT).show()
                    }
                }
            }
        })
    }

    private fun showProfileDialog(tukang: UserResponse, jarak: String, waktu: String) {
        AlertDialog.Builder(this)
            .setTitle("Info Mitra")
            .setMessage("Nama: ${tukang.name}\nJarak: $jarak KM\nWaktu: $waktu Menit")
            .setPositiveButton("Lihat Profil & Order") { _, _ ->
                val intent = Intent(this, WorkerProfileActivity::class.java).apply {
                    putExtra("WORKER_NAME", tukang.name)
                    putExtra("WORKER_ROLE", tukang.role)
                    putExtra("WORKER_DISTANCE", jarak)
                    putExtra("WORKER_TIME", waktu)
                }
                startActivity(intent)
            }
            .setNegativeButton("Tutup", null)
            .show()
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == LOCATION_PERMISSION_REQ_CODE && grantResults.isNotEmpty() && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
            startGPSUpdates()
        }
    }
}