# Boost Game (CXenCowner • Game Space) - tema Liquid Glass ala ROG

## Fitur
- **Beranda (Game-Space)**: logo vektor CXenCowner, ikon roket, "GAME SPACE", Monitor Sesi, Boost RAM, daftar game, tombol **+ TAMBAH GAME** (pilih dari aplikasi di layar utama HP).
- **Sheet dari bawah** saat membuka game (ala ROG): toggle Monitor / Crosshair / Panel, tombol MULAI SESI (boost RAM lalu buka game).
- **Monitor Sesi** (batang kaca + gagang merah plus-segitiga, bisa digeser): CPU, GPU, RAM, baterai, suhu baterai, FPS, jam. Tiap item bisa disembunyikan.
- **Panel Game**: lingkaran melayang, ketuk untuk membuka persegi panjang berisi BOOST FPS, ANTI LAG, NO GLITCH, RESPONSIVE dengan tombol AKTIFKAN.
- **Geser dari tepi atas ke bawah**: drawer muncul dari kiri (pintasan) dan kanan (4 fitur panel).
- **Crosshair**: 7 gaya, ukuran, ketebalan, celah, warna, transparansi, posisi X/Y, titik tengah, outline, pratinjau langsung.
- **Anti Iklan & DNS**: AdGuard / Google / Cloudflare / Quad9 / NextDNS lewat DNS pribadi.
- **Setelan**: Free Fire (DPI, resolusi, sensitivitas Smooth/Drag/Filter Headshot), Mobile Legends (Boost Signal, RW, ID + Server + Connect, ID Room + Auto, 29 rank), VPN (semua negara).

## Build APK
1. **Android Studio**: Open folder ini > Build > Build APK(s).
2. **GitHub Actions**: upload ke GitHub, jalankan workflow "Build APK", unduh dari Artifacts.

## Yang perlu diketahui (batasan Android)
- **DNS / Anti Iklan**: perlu izin sekali lewat ADB:
  `adb shell pm grant com.cxencowner.boostgame android.permission.WRITE_SECURE_SETTINGS`
  Tanpa itu aplikasi menyalin nama host dan membuka pengaturan.
- **DPI / resolusi**: aplikasi hanya menyalin perintah ADB (`wm density`, `wm size`).
- **Sensitivitas headshot**: nilai referensi yang kamu samakan manual di dalam game; aplikasi tidak memodifikasi game.
- **ML Connect / Auto / Rank**: menyimpan profil, menyalin ID/Room, dan membuka game. Tidak login otomatis dan tidak mengubah rank akun.
- **VPN**: memilih negara lalu membuka pengaturan VPN sistem. Server VPN harus dari penyedia/profil milik kamu.
- **GPU**: banyak HP memblokir; tampil N/A. **FPS**: laju refresh layar, bukan FPS game lain.
- Anti Lag memakai Wi-Fi low-latency lock; No Glitch/Responsive memakai wake lock dan pembersihan RAM berkala.
