const express = require('express');
const mongoose = require('mongoose');
const cors = require('cors');

// 🔥 [TAMBAHAN UNTUK CHAT]: Import modul HTTP, Socket.IO, dan XSS
const http = require('http'); 
const { Server } = require('socket.io'); 
const xss = require('xss'); 

const app = express();

// 🔥 [TAMBAHAN UNTUK CHAT]: Bungkus Express ke dalam Server HTTP agar bisa dipakai Socket.IO
const server = http.createServer(app); 
const io = new Server(server, {
    cors: { origin: "*" } // Mengizinkan koneksi Socket dari aplikasi Android
});

app.use(express.json());
app.use(cors());

console.log("--- MEMULAI SISTEM BACKEND BANTU-IN ---");

// ==========================================
// 🔥 KONEKSI DATABASE (SUDAH DISESUAIKAN UNTUK CLOUD)
// ==========================================
// Jika di Cloud, akan pakai process.env.MONGO_URI. Jika di laptop, pakai mongodb lokal.
const MONGO_URI = process.env.MONGO_URI || "mongodb://127.0.0.1:27017/bantu_in";

mongoose.connect(MONGO_URI)
    .then(() => console.log("✅ DATABASE: Berhasil terhubung ke MongoDB"))
    .catch((err) => console.log("❌ DATABASE ERROR:", err.message));

// ==========================================
// 🔥 1. SKEMA DATABASE
// ==========================================
const UserSchema = new mongoose.Schema({
    name: { type: String, required: true },
    email: { type: String, required: true, unique: true },
    phone: { type: String, required: true },
    role: { type: String, required: true },
    isActive: { type: Boolean, default: false }, 
    location: {
        type: { type: String, default: 'Point' },
        coordinates: { type: [Number], required: true }
    },
    createdAt: { type: Date, default: Date.now }
});
UserSchema.index({ location: "2dsphere" });
const User = mongoose.model('User', UserSchema);

const OrderSchema = new mongoose.Schema({
    pelangganEmail: { type: String, required: true },
    mitraNama: { type: String, required: true },
    kategoriJasa: { type: String, required: true },
    hargaTawaran: { type: String, required: true },
    status: { type: String, default: 'PENDING' }, 
    alasanTolak: { type: String, default: "" },
    tanggal: { type: Date, default: Date.now }
});
const Order = mongoose.model('Order', OrderSchema);

const ChatSchema = new mongoose.Schema({
    orderId: { type: String, required: true },
    senderId: { type: String, required: true }, // Email/Nama pengirim
    message: { type: String, required: true },
    timestamp: { type: Date, default: Date.now }
});
ChatSchema.index({ orderId: 1 }); // Mempercepat pencarian chat berdasarkan ID Pesanan
const Chat = mongoose.model('Chat', ChatSchema);


// ==========================================
// 🔥 2. ENDPOINT USER & MITRA
// ==========================================
app.get('/api/users/check', async (req, res) => {
    try {
        const { input } = req.query;
        const userExists = await User.findOne({ $or: [{ email: input }, { phone: input }, { name: input }] });
        if (userExists) return res.status(400).json({ status: "error", message: "Akun terdaftar" });
        res.status(200).json({ status: "success", message: "Akun tersedia" });
    } catch (error) { res.status(500).json({ status: "error", message: error.message }); }
});

app.post('/api/users/login', async (req, res) => {
    try {
        const { input, password } = req.body; 
        const user = await User.findOne({ $or: [{ email: input }, { phone: input }] });
        if (!user) return res.status(404).json({ status: "error", message: "User tidak ditemukan" });
        res.status(200).json({ status: "success", message: "Login Berhasil", role: user.role, name: user.name });
    } catch (error) { res.status(500).json({ status: "error", message: error.message }); }
});

app.get('/api/users/profile', async (req, res) => {
    try {
        const { identifier } = req.query;
        const user = await User.findOne({ $or: [{ email: identifier }, { phone: identifier }] });
        if (!user) return res.status(404).json({ message: "User tidak ditemukan" });
        res.status(200).json({ name: user.name, email: user.email, role: user.role });
    } catch (error) { res.status(500).json({ message: error.message }); }
});

app.get('/api/workers/nearby', async (req, res) => {
    try {
        const { latitude, longitude, radiusInKm, role } = req.query;
        const lat = parseFloat(latitude); const lng = parseFloat(longitude);
        const radiusInMeters = (parseFloat(radiusInKm) || 10000) * 1000; 

        const daftarTukang = await User.find({
            role: role, isActive: true, 
            location: { $near: { $geometry: { type: "Point", coordinates: [lng, lat] }, $maxDistance: radiusInMeters } }
        });
        res.status(200).json(daftarTukang);
    } catch (error) { res.status(500).json({ message: "Gagal pencarian: " + error.message }); }
});

app.post(['/api/register', '/api/users/register'], async (req, res) => {
    try {
        const { name, email, phone, role, latitude, longitude } = req.body;
        const userExist = await User.findOne({ $or: [{ email }, { phone }] });
        if (userExist) return res.status(400).json({ status: "error", message: "Akun sudah ada!" });

        const newUser = new User({
            name, email, phone, role,
            location: { type: 'Point', coordinates: [parseFloat(longitude), parseFloat(latitude)] }
        });
        await newUser.save();
        res.status(201).json({ status: "success", message: "Pendaftaran berhasil!" });
    } catch (error) { res.status(500).json({ status: "error", message: error.message }); }
});

app.delete('/api/users/delete', async (req, res) => {
    try {
        const { identifier } = req.query;
        const deletedUser = await User.findOneAndDelete({ $or: [{ email: identifier }, { phone: identifier }] });
        if (!deletedUser) return res.status(404).json({ status: "error", message: "Akun tidak ditemukan" });
        res.status(200).json({ status: "success", message: "Akun dihapus" });
    } catch (error) { res.status(500).json({ status: "error", message: error.message }); }
});

app.put('/api/workers/status', async (req, res) => {
    try {
        const { identifier, isOnline, latitude, longitude } = req.body;
        const updatedWorker = await User.findOneAndUpdate(
            { $or: [{ email: identifier }, { phone: identifier }] },
            { isActive: isOnline, location: { type: 'Point', coordinates: [parseFloat(longitude), parseFloat(latitude)] } },
            { new: true } 
        );
        if (!updatedWorker) return res.status(404).json({ status: "error", message: "Mitra tidak ditemukan" });
        res.status(200).json({ status: "success", message: "Status diperbarui" });
    } catch (error) { res.status(500).json({ status: "error", message: error.message }); }
});

// 🔥 [ENDPOINT BARU]: Mengganti Email User
app.put('/api/users/update-email', async (req, res) => {
    try {
        const { oldEmail, newEmail } = req.body;

        // Pastikan email baru belum terdaftar
        const emailExist = await User.findOne({ email: newEmail });
        if (emailExist) {
            return res.status(400).json({ status: "error", message: "Email baru sudah terdaftar, gunakan yang lain!" });
        }

        // Cari berdasarkan email lama dan update ke email baru
        const updatedUser = await User.findOneAndUpdate(
            { email: oldEmail },
            { email: newEmail },
            { new: true }
        );

        if (!updatedUser) {
            return res.status(404).json({ status: "error", message: "Akun dengan email lama tidak ditemukan" });
        }

        res.status(200).json({ status: "success", message: "Email berhasil diperbarui" });
    } catch (error) {
        res.status(500).json({ status: "error", message: error.message });
    }
});


// ==========================================
// 🔥 3. ENDPOINT SISTEM PESANAN (ORDER)
// ==========================================
app.post('/api/orders', async (req, res) => {
    try {
        const { pelangganEmail, mitraNama, kategoriJasa, hargaTawaran } = req.body;
        const pesananBaru = new Order({ pelangganEmail, mitraNama, kategoriJasa, hargaTawaran });
        await pesananBaru.save();
        res.status(201).json({ status: "success", message: "Pesanan terkirim ke server!" });
    } catch (error) { res.status(500).json({ status: "error", message: error.message }); }
});

app.get('/api/orders/mitra', async (req, res) => {
    try {
        const { namaMitra } = req.query;
        const daftarPesanan = await Order.find({ 
            mitraNama: namaMitra, 
            status: { $in: ['PENDING', 'ACCEPTED'] } 
        }).sort({ tanggal: -1 });
        res.status(200).json(daftarPesanan);
    } catch (error) { res.status(500).json({ status: "error", message: error.message }); }
});

app.put('/api/orders/status', async (req, res) => {
    try {
        const { orderId, status, alasanTolak } = req.body;
        
        const updateData = { status: status };
        if (alasanTolak) {
            updateData.alasanTolak = alasanTolak;
        }

        const updatedOrder = await Order.findByIdAndUpdate(orderId, updateData, { new: true });
        if (!updatedOrder) return res.status(404).json({ status: "error", message: "Pesanan tidak ditemukan" });
        
        console.log(`🔄 [ORDER] ID ${orderId} -> ${status} | Alasan: ${alasanTolak || "-"}`);
        res.status(200).json({ status: "success", message: `Pesanan ${status}` });
    } catch (error) { res.status(500).json({ status: "error", message: error.message }); }
});

app.get('/api/orders/user', async (req, res) => {
    try {
        const { email } = req.query;
        const riwayat = await Order.find({ pelangganEmail: email }).sort({ tanggal: -1 });
        res.status(200).json(riwayat);
    } catch (error) { res.status(500).json({ status: "error", message: error.message }); }
});


// ==========================================
// 🔥 4. SISTEM CHATTING REAL-TIME (SOCKET.IO)
// ==========================================

// Endpoint REST untuk mengambil riwayat chat sebelumnya
app.get('/api/chat/:orderId', async (req, res) => {
    try {
        const chats = await Chat.find({ orderId: req.params.orderId }).sort({ timestamp: 1 });
        res.status(200).json(chats);
    } catch (error) {
        res.status(500).json({ error: error.message });
    }
});

// Logika WebSocket (Real-Time)
io.on('connection', (socket) => {
    console.log(`🟢 Perangkat terhubung ke Chat Socket: ${socket.id}`);

    // Klien bergabung ke ruang chat khusus pesanan (berdasarkan orderId)
    socket.on('join_order_room', (orderId) => {
        socket.join(orderId);
        console.log(`🤝 Klien bergabung ke room chat pesanan: ${orderId}`);
    });

    // Menerima pesan dari satu pihak, menyimpannya, lalu mengirim ke pihak lain
    socket.on('send_message', async (data) => {
        try {
            // Sanitasi keamanan agar tidak terkena injeksi kode berbahaya
            const safeMessage = xss(data.message);

            // Simpan ke database
            const chatBaru = new Chat({
                orderId: data.orderId,
                senderId: data.senderId,
                message: safeMessage
            });
            await chatBaru.save();

            // Pancarkan (broadcast) ke orang yang ada di ruangan yang sama (kecuali pengirim)
            socket.to(data.orderId).emit('receive_message', {
                senderId: data.senderId,
                message: safeMessage,
                timestamp: chatBaru.timestamp
            });
        } catch (error) {
            console.error("❌ Gagal memproses chat:", error);
        }
    });

    socket.on('disconnect', () => {
        console.log(`🔴 Perangkat terputus dari Chat Socket: ${socket.id}`);
    });
});

// ==========================================
// 🔥 KONFIGURASI PORT (SUDAH DISESUAIKAN UNTUK CLOUD)
// ==========================================
const PORT = process.env.PORT || 3000;

// 🔥 [PENTING]: Gunakan server.listen (bukan app.listen) agar Socket.IO bisa berjalan
server.listen(PORT, () => { 
    console.log(`🚀 BANTU-IN SERVER AKTIF DI PORT: ${PORT}`); 
});