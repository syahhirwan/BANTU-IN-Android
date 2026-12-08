package com.example.bantu_in

import android.os.Bundle
import android.widget.EditText
import android.widget.ImageButton
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import io.socket.client.IO
import io.socket.client.Socket
import org.json.JSONArray
import org.json.JSONObject
import okhttp3.*
import java.io.IOException

class ChatActivity : AppCompatActivity() {

    private lateinit var mSocket: Socket
    private lateinit var etMessage: EditText
    private lateinit var btnSend: ImageButton
    private lateinit var tvChatTitle: TextView
    private lateinit var rvChat: RecyclerView

    private val chatList = mutableListOf<ChatMessage>()
    private lateinit var chatAdapter: ChatAdapter

    private var orderId = ""
    private var myIdentifier = ""
    private var otherName = ""

    // 🔥 URL REPLIT BARU (Sama dengan di BantuInApi)
    private val REPLIT_URL = "https://b1132848-1d61-425e-8f4b-f839b4a650dd-00-3q6rdygrhm076.pike.replit.dev"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_chat)

        etMessage = findViewById(R.id.etMessage)
        btnSend = findViewById(R.id.btnSend)
        tvChatTitle = findViewById(R.id.tvChatTitle)
        rvChat = findViewById(R.id.rvChat)
        val btnBack = findViewById<ImageButton>(R.id.btnBack)

        orderId = intent.getStringExtra("ORDER_ID") ?: ""
        myIdentifier = intent.getStringExtra("MY_ID") ?: ""
        otherName = intent.getStringExtra("OTHER_NAME") ?: "Lawan Bicara"

        tvChatTitle.text = otherName

        chatAdapter = ChatAdapter(chatList)
        val layoutManager = LinearLayoutManager(this)
        layoutManager.stackFromEnd = true
        rvChat.layoutManager = layoutManager
        rvChat.adapter = chatAdapter

        rvChat.addOnLayoutChangeListener { _, _, _, _, bottom, _, _, _, oldBottom ->
            if (bottom < oldBottom) {
                rvChat.postDelayed({ if (chatList.isNotEmpty()) rvChat.smoothScrollToPosition(chatList.size - 1) }, 100)
            }
        }

        btnBack.setOnClickListener { finish() }
        setupSocketConnection()
        loadChatHistory() // 🔥 PANGGIL FUNGSI INI UNTUK MENARIK DATA LAMA

        btnSend.setOnClickListener { sendMessage() }
    }

    private fun loadChatHistory() {
        val client = OkHttpClient()
        // 🔥 MENGGUNAKAN URL REPLIT (Untuk mengambil chat lama lewat REST API)
        val request = Request.Builder()
            .url("$REPLIT_URL/api/chat/$orderId")
            .build()

        client.newCall(request).enqueue(object : Callback {
            override fun onFailure(call: Call, e: IOException) {}
            override fun onResponse(call: Call, response: Response) {
                val jsonString = response.body?.string() ?: "[]"
                val jsonArray = JSONArray(jsonString)

                runOnUiThread {
                    chatList.clear()
                    for (i in 0 until jsonArray.length()) {
                        val obj = jsonArray.getJSONObject(i)
                        val sender = obj.getString("senderId")
                        val msg = obj.getString("message")
                        chatList.add(ChatMessage(sender, msg, sender == myIdentifier))
                    }
                    chatAdapter.notifyDataSetChanged()
                    rvChat.scrollToPosition(chatList.size - 1)
                }
            }
        })
    }

    private fun setupSocketConnection() {
        try {
            // 🔥 MENGGUNAKAN URL REPLIT (Untuk real-time Socket.IO, TANPA garis miring di akhir)
            mSocket = IO.socket(REPLIT_URL)
            mSocket.connect()
            mSocket.on(Socket.EVENT_CONNECT) { mSocket.emit("join_order_room", orderId) }
            mSocket.on("receive_message") { args ->
                val data = args[0] as JSONObject
                val msg = data.getString("message")
                runOnUiThread {
                    chatList.add(ChatMessage(otherName, msg, false))
                    chatAdapter.notifyItemInserted(chatList.size - 1)
                    rvChat.scrollToPosition(chatList.size - 1)
                }
            }
        } catch (e: Exception) { e.printStackTrace() }
    }

    private fun sendMessage() {
        val text = etMessage.text.toString().trim()
        if (text.isEmpty()) return

        val messageData = JSONObject()
        messageData.put("orderId", orderId)
        messageData.put("senderId", myIdentifier)
        messageData.put("message", text)

        mSocket.emit("send_message", messageData)
        chatList.add(ChatMessage(myIdentifier, text, true))
        chatAdapter.notifyItemInserted(chatList.size - 1)
        rvChat.scrollToPosition(chatList.size - 1)
        etMessage.text.clear()
    }

    override fun onDestroy() {
        super.onDestroy()
        mSocket.disconnect()
        mSocket.off("receive_message")
    }
}