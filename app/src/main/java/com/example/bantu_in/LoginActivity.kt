package com.example.bantu_in

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.location.LocationManager
import android.os.Bundle
import android.view.View
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response
import java.util.regex.Pattern

class LoginActivity : AppCompatActivity() {

    private lateinit var layoutLoginContainer: LinearLayout
    private lateinit var layoutRegisterContainer: LinearLayout
    private lateinit var layoutOtpLoginField: LinearLayout

    private lateinit var tvLoginTitle: TextView
    private lateinit var etLoginInput: EditText
    private lateinit var etLoginPassword: EditText
    private lateinit var etOtpLoginCode: EditText
    private lateinit var tvToggleLoginMethod: TextView
    private lateinit var tvForgotPassword: TextView
    private lateinit var btnSubmitLogin: Button
    private lateinit var tvToRegister: TextView

    private lateinit var etRegNama: EditText
    private lateinit var etRegPhone: EditText
    private lateinit var etRegEmail: EditText
    private lateinit var etRegPassword: EditText
    private lateinit var etOtpPhoneCode: EditText
    private lateinit var etOtpEmailCode: EditText
    private lateinit var spinnerRegRole: Spinner
    private lateinit var btnVerifyPhone: Button
    private lateinit var btnVerifyEmail: Button
    private lateinit var btnSubmitRegister: Button
    private lateinit var tvToLogin: TextView

    private var isLoginWithOtp = true
    private var isOtpLoginSent = false

    private var generatedLoginOtp = ""
    private var generatedPhoneOtp = ""
    private var generatedEmailOtp = ""

    private val rolesArray = arrayOf("Pelanggan (User)", "Pijat", "Cleaning Service", "Listrik", "Sol Sepatu")

    private lateinit var locationManager: LocationManager
    private var userLat: Double = 3.595196
    private var userLng: Double = 98.672226

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_login)

        // Bind ID XML
        layoutLoginContainer = findViewById(R.id.layoutLoginContainer)
        layoutRegisterContainer = findViewById(R.id.layoutRegisterContainer)
        layoutOtpLoginField = findViewById(R.id.layoutOtpLoginField)

        tvLoginTitle = findViewById(R.id.tvLoginTitle)
        etLoginInput = findViewById(R.id.etLoginInput)
        etLoginPassword = findViewById(R.id.etLoginPassword)
        etOtpLoginCode = findViewById(R.id.etOtpLoginCode)
        tvToggleLoginMethod = findViewById(R.id.tvToggleLoginMethod)
        tvForgotPassword = findViewById(R.id.tvForgotPassword)
        btnSubmitLogin = findViewById(R.id.btnSubmitLogin)
        tvToRegister = findViewById(R.id.tvToRegister)

        etRegNama = findViewById(R.id.etRegNama)
        etRegPhone = findViewById(R.id.etRegPhone)
        etRegEmail = findViewById(R.id.etRegEmail)
        etRegPassword = findViewById(R.id.etRegPassword)
        etOtpPhoneCode = findViewById(R.id.etOtpPhoneCode)
        etOtpEmailCode = findViewById(R.id.etOtpEmailCode)
        spinnerRegRole = findViewById(R.id.spinnerRegRole)
        btnVerifyPhone = findViewById(R.id.btnVerifyPhone)
        btnVerifyEmail = findViewById(R.id.btnVerifyEmail)
        btnSubmitRegister = findViewById(R.id.btnSubmitRegister)
        tvToLogin = findViewById(R.id.tvToLogin)

        val adapter = ArrayAdapter(this, android.R.layout.simple_spinner_item, rolesArray)
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        spinnerRegRole.adapter = adapter

        locationManager = getSystemService(Context.LOCATION_SERVICE) as LocationManager
        if (checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION), 1001)
        } else {
            updateUserLocation()
        }

        tvToRegister.setOnClickListener {
            layoutLoginContainer.visibility = View.GONE
            layoutRegisterContainer.visibility = View.VISIBLE
            updateUserLocation()
        }

        tvToLogin.setOnClickListener {
            layoutRegisterContainer.visibility = View.GONE
            layoutLoginContainer.visibility = View.VISIBLE
        }

        tvToggleLoginMethod.setOnClickListener {
            isLoginWithOtp = !isLoginWithOtp
            isOtpLoginSent = false
            layoutOtpLoginField.visibility = View.GONE
            etOtpLoginCode.setText("")

            if (isLoginWithOtp) {
                tvLoginTitle.text = "Masuk via Kode OTP (Utama)"
                etLoginPassword.visibility = View.GONE
                tvForgotPassword.visibility = View.GONE
                tvToggleLoginMethod.text = "Masuk pakai Password"
                btnSubmitLogin.text = "KIRIM KODE OTP"
            } else {
                tvLoginTitle.text = "Masuk via Kata Sandi (Opsi 2)"
                etLoginPassword.visibility = View.VISIBLE
                tvForgotPassword.visibility = View.VISIBLE
                tvToggleLoginMethod.text = "Masuk pakai kode OTP"
                btnSubmitLogin.text = "MASUK ANGGOTA"
            }
        }

        btnVerifyPhone.setOnClickListener {
            val phone = etRegPhone.text.toString().trim()
            if (phone.isEmpty()) {
                Toast.makeText(this, "Isi nomor HP!", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            BantuInApi.create().checkAccount(phone).enqueue(object : Callback<ApiResponse> {
                override fun onResponse(call: Call<ApiResponse>, response: Response<ApiResponse>) {
                    val statusCode = response.code()
                    if (statusCode >= 500) { // 🚨 CEK NGROK/SERVER MATI
                        Toast.makeText(this@LoginActivity, "Koneksi Server Terputus! Server merespon: $statusCode", Toast.LENGTH_LONG).show()
                    } else if (statusCode == 400) {
                        Toast.makeText(this@LoginActivity, "Nomor HP sudah terdaftar! Silakan login.", Toast.LENGTH_LONG).show()
                    } else {
                        generatedPhoneOtp = (100000..999999).random().toString()
                        etOtpPhoneCode.visibility = View.VISIBLE
                        Toast.makeText(this@LoginActivity, "👉 [SMS] OTP Pendaftaran: $generatedPhoneOtp", Toast.LENGTH_LONG).show()
                    }
                }
                override fun onFailure(call: Call<ApiResponse>, t: Throwable) {
                    Toast.makeText(this@LoginActivity, "Gagal terhubung. Pastikan internet & link Ngrok aktif!", Toast.LENGTH_LONG).show()
                }
            })
        }

        btnVerifyEmail.setOnClickListener {
            val email = etRegEmail.text.toString().trim()
            if (email.isEmpty()) {
                Toast.makeText(this, "Isi email!", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            BantuInApi.create().checkAccount(email).enqueue(object : Callback<ApiResponse> {
                override fun onResponse(call: Call<ApiResponse>, response: Response<ApiResponse>) {
                    val statusCode = response.code()
                    if (statusCode >= 500) { // 🚨 CEK NGROK/SERVER MATI
                        Toast.makeText(this@LoginActivity, "Koneksi Server Terputus! Server merespon: $statusCode", Toast.LENGTH_LONG).show()
                    } else if (statusCode == 400) {
                        Toast.makeText(this@LoginActivity, "Email sudah terdaftar! Silakan login.", Toast.LENGTH_LONG).show()
                    } else {
                        generatedEmailOtp = (100000..999999).random().toString()
                        etOtpEmailCode.visibility = View.VISIBLE
                        Toast.makeText(this@LoginActivity, "👉 [EMAIL] Kode Verifikasi: $generatedEmailOtp", Toast.LENGTH_LONG).show()
                    }
                }
                override fun onFailure(call: Call<ApiResponse>, t: Throwable) {
                    Toast.makeText(this@LoginActivity, "Gagal terhubung. Pastikan internet & link Ngrok aktif!", Toast.LENGTH_LONG).show()
                }
            })
        }

        btnSubmitLogin.setOnClickListener {
            val input = etLoginInput.text.toString().trim()
            if (input.isEmpty()) {
                Toast.makeText(this, "Kolom input kosong!", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            val api = BantuInApi.create()

            if (isLoginWithOtp) {
                if (!isOtpLoginSent) {
                    api.checkAccount(input).enqueue(object : Callback<ApiResponse> {
                        override fun onResponse(call: Call<ApiResponse>, response: Response<ApiResponse>) {
                            val statusCode = response.code()

                            // 🚨 FILTER 1: CEK NGROK/SERVER MATI (500, 502, 504)
                            if (statusCode >= 500) {
                                Toast.makeText(this@LoginActivity, "Koneksi Server Terputus! Server merespon: $statusCode", Toast.LENGTH_LONG).show()
                            }
                            // ✅ FILTER 2: KONDISI NORMAL - AKUN DITEMUKAN (400)
                            else if (statusCode == 400) {
                                generatedLoginOtp = (100000..999999).random().toString()
                                layoutOtpLoginField.visibility = View.VISIBLE
                                isOtpLoginSent = true
                                btnSubmitLogin.text = "KONFIRMASI MASUK"
                                Toast.makeText(this@LoginActivity, "👉 [SMS/EMAIL] OTP Masuk: $generatedLoginOtp", Toast.LENGTH_LONG).show()
                            }
                            // ❌ FILTER 3: KONDISI NORMAL - AKUN BELUM MENDAFTARS
                            else {
                                Toast.makeText(this@LoginActivity, "Akun tidak terdaftar! Silakan daftar dahulu.", Toast.LENGTH_LONG).show()
                            }
                        }
                        override fun onFailure(call: Call<ApiResponse>, t: Throwable) {
                            Toast.makeText(this@LoginActivity, "Gagal masuk. Pastikan koneksi internet aktif!", Toast.LENGTH_LONG).show()
                            t.printStackTrace()
                        }
                    })
                } else {
                    val inputOtp = etOtpLoginCode.text.toString().trim()
                    if (inputOtp == generatedLoginOtp) {
                        Toast.makeText(this, "Login OTP Sukses! Mengecek Role...", Toast.LENGTH_SHORT).show()
                        fetchProfileAndRoute(input)
                    } else {
                        Toast.makeText(this, "Kode OTP Masuk Salah!", Toast.LENGTH_SHORT).show()
                    }
                }
            } else {
                val password = etLoginPassword.text.toString().trim()
                if (password.isEmpty()) {
                    Toast.makeText(this, "Isi Password!", Toast.LENGTH_SHORT).show()
                    return@setOnClickListener
                }

                val loginData = LoginRequest(input = input, password = password, method = "PASSWORD")
                api.loginUser(loginData).enqueue(object : Callback<ApiResponse> {
                    override fun onResponse(call: Call<ApiResponse>, response: Response<ApiResponse>) {
                        val statusCode = response.code()

                        // 🚨 FILTER 1: CEK NGROK/SERVER MATI
                        if (statusCode >= 500) {
                            Toast.makeText(this@LoginActivity, "Koneksi Server Terputus! Server merespon: $statusCode", Toast.LENGTH_LONG).show()
                        }
                        // ✅ FILTER 2: LOGIN BERHASIL
                        else if (response.isSuccessful) {
                            Toast.makeText(this@LoginActivity, "Login Sandi Berhasil! Mengecek Role...", Toast.LENGTH_SHORT).show()
                            fetchProfileAndRoute(input)
                        }
                        // ❌ FILTER 3: PASSWORD ATAU AKUN SALAH
                        else {
                            Toast.makeText(this@LoginActivity, "Password Salah atau Akun Tidak Ada!", Toast.LENGTH_LONG).show()
                        }
                    }
                    override fun onFailure(call: Call<ApiResponse>, t: Throwable) {
                        Toast.makeText(this@LoginActivity, "Gagal masuk. Pastikan koneksi internet aktif!", Toast.LENGTH_LONG).show()
                        t.printStackTrace()
                    }
                })
            }
        }

        btnSubmitRegister.setOnClickListener {
            val nama = etRegNama.text.toString().trim()
            val phone = etRegPhone.text.toString().trim()
            val email = etRegEmail.text.toString().trim()
            val pass = etRegPassword.text.toString().trim()
            val roleDipilih = spinnerRegRole.selectedItem.toString()
            val inputPhoneOtp = etOtpPhoneCode.text.toString().trim()
            val inputEmailOtp = etOtpEmailCode.text.toString().trim()

            if (nama.isEmpty() || phone.isEmpty() || email.isEmpty() || pass.isEmpty() || inputPhoneOtp.isEmpty() || inputEmailOtp.isEmpty()) {
                Toast.makeText(this, "Harap isi semua data dan verifikasi OTP!", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            if (inputPhoneOtp != generatedPhoneOtp || inputEmailOtp != generatedEmailOtp) {
                Toast.makeText(this, "Kode OTP SMS atau Email tidak valid!", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            if (!validatePasswordStrength(pass)) {
                Toast.makeText(this, "Password minimal 8 karakter dengan Huruf, Angka & Simbol!", Toast.LENGTH_LONG).show()
                return@setOnClickListener
            }

            updateUserLocation()

            val userData = UserRequest(
                name = nama, email = email, phone = phone, role = roleDipilih,
                latitude = userLat, longitude = userLng
            )

            BantuInApi.create().registerUser(userData).enqueue(object : Callback<ApiResponse> {
                override fun onResponse(call: Call<ApiResponse>, response: Response<ApiResponse>) {
                    val statusCode = response.code()

                    if (statusCode >= 500) { // 🚨 CEK NGROK/SERVER MATI
                        Toast.makeText(this@LoginActivity, "Koneksi Server Terputus! Server merespon: $statusCode", Toast.LENGTH_LONG).show()
                    } else if (response.isSuccessful) {
                        Toast.makeText(this@LoginActivity, "Pendaftaran Berhasil!", Toast.LENGTH_LONG).show()
                        routeUser(email, roleDipilih, nama)
                    } else {
                        Toast.makeText(this@LoginActivity, "Gagal mendaftar, akun mungkin sudah ada.", Toast.LENGTH_SHORT).show()
                    }
                }
                override fun onFailure(call: Call<ApiResponse>, t: Throwable) {
                    Toast.makeText(this@LoginActivity, "Gagal mendaftar. Pastikan internet & link Ngrok aktif!", Toast.LENGTH_LONG).show()
                }
            })
        }
    }

    /**
     * Mengambil profil spesifik dari pengguna.
     * Menerapkan fallback yang aman jika server tidak merespon/mati saat memuat Role.
     */
    private fun fetchProfileAndRoute(identifier: String) {
        BantuInApi.create().getUserProfile(identifier).enqueue(object : Callback<UserProfile> {
            override fun onResponse(call: Call<UserProfile>, response: Response<UserProfile>) {
                val statusCode = response.code()

                if (statusCode >= 500) {
                    Toast.makeText(this@LoginActivity, "Server merespon $statusCode saat mengambil profil. Harap coba lagi.", Toast.LENGTH_LONG).show()
                } else if (response.isSuccessful && response.body() != null) {
                    val user = response.body()!!
                    routeUser(identifier, user.role, user.name)
                } else {
                    routeUser(identifier, "Pelanggan (User)", "Pengguna")
                }
            }
            override fun onFailure(call: Call<UserProfile>, t: Throwable) {
                Toast.makeText(this@LoginActivity, "Gagal mengambil data profil. Server mati atau jaringan lambat.", Toast.LENGTH_LONG).show()
            }
        })
    }

    private fun routeUser(identifier: String, role: String?, name: String?) {
        val finalRole = role ?: "Pelanggan (User)"
        val finalName = name ?: "Pengguna"

        val sharedPref = getSharedPreferences("UserSession", Context.MODE_PRIVATE)
        sharedPref.edit().putString("user_identifier", identifier)
            .putString("user_email", identifier)
            .putString("user_role", finalRole)
            .putString("user_name", finalName)
            .apply()

        if (finalRole == "Pelanggan (User)") {
            startActivity(Intent(this, MainActivity::class.java))
        } else {
            startActivity(Intent(this, MitraDashboardActivity::class.java))
        }
        finish()
    }

    private fun updateUserLocation() {
        try {
            val lastGps = locationManager.getLastKnownLocation(LocationManager.GPS_PROVIDER)
            val lastNet = locationManager.getLastKnownLocation(LocationManager.NETWORK_PROVIDER)
            val loc = lastGps ?: lastNet
            if (loc != null) {
                userLat = loc.latitude
                userLng = loc.longitude
            }
        } catch (e: SecurityException) { e.printStackTrace() }
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == 1001 && grantResults.isNotEmpty() && grantResults[0] == PackageManager.PERMISSION_GRANTED) updateUserLocation()
    }

    private fun validatePasswordStrength(password: String): Boolean {
        // Keamanan: Validasi bahwa input password memiliki standard Minimal 8 karakter, ada Angka, Huruf, dan Simbol Khusus
        return Pattern.compile("^(?=.*[0-9])(?=.*[a-zA-Z])(?=.*[@#$%^&+=!_\\-*])(?=\\S+$).{8,}$").matcher(password).matches()
    }
}