# QRIS Suara — Panduan

Aplikasi Android yang **membacakan pembayaran QRIS yang masuk**, contohnya:
*"ting… Pembayaran QRIS diterima, sebesar dua puluh lima ribu rupiah"*.

## Cara kerjanya (penting dipahami)
Gambar QRIS itu statis, jadi aplikasi tidak bisa "tahu" ada pembayaran hanya dari gambarnya.
Aplikasi ini **membaca notifikasi dari aplikasi penyedia QRIS kamu** (DANA Bisnis, GoBiz/GoPay Merchant,
ShopeePay Partner, BRImo, Livin', BCA, dll.) yang terpasang **di HP yang sama**, mengambil nominal
"Rp…", lalu mengucapkannya dengan suara Google berbahasa Indonesia.

Jadi syaratnya:
1. Aplikasi merchant/bank QRIS kamu terpasang & login di HP ini.
2. Notifikasi aplikasi tersebut **menyala** (cek di Setelan → Notifikasi).

## Fitur
- 🔊 Suara otomatis setiap ada uang masuk (+ bunyi "ting", volume otomatis maksimal)
- 🖼️ Tampilkan gambar QRIS kamu sendiri (pilih dari galeri)
- 📱 **Layar Kasir**: QRIS layar penuh, layar tidak mati, muncul tanda hijau "✓ Pembayaran diterima Rp…"
- 📋 Riwayat + total pemasukan hari ini
- ✏️ Kalimat suara bisa diubah
- 🛡️ Mengabaikan promo, cashback, OTP, uang keluar, dan chat WhatsApp/Telegram

---

## Langkah 1 — Jadikan APK (gratis, tanpa install apa pun, lewat GitHub)
1. Buat akun di https://github.com (gratis).
2. Klik **+** (kanan atas) → **New repository** → nama: `qris-suara` → **Create repository**.
3. Di halaman repository baru, klik **"uploading an existing file"**.
4. Ekstrak ZIP proyek ini, lalu **seret semua isi folder `QrisSuara`** (termasuk folder `.github`, `app`, `gradle`)
   ke halaman tersebut → klik **Commit changes**.
   > Catatan: folder `.github` kadang tersembunyi di Windows. Aktifkan *View → Hidden items* di File Explorer.
   > Kalau tetap tidak ikut terupload, buat file manual: **Add file → Create new file**, nama
   > `.github/workflows/build-apk.yml`, lalu tempel isi file tersebut.
5. Buka tab **Actions** → tunggu proses "Build APK" selesai (±3–5 menit, tanda ✅ hijau).
6. Klik proses tersebut → di bagian bawah **Artifacts** → unduh **QRIS-Suara-APK** (file ZIP berisi `app-debug.apk`).

**Alternatif:** buka folder proyek di **Android Studio** → tunggu sinkron → menu **Build → Build APK(s)**.

## Langkah 2 — Pasang di HP
1. Kirim `app-debug.apk` ke HP (WhatsApp ke diri sendiri / kabel / Google Drive).
2. Buka file-nya → izinkan **"Instal aplikasi tidak dikenal"** → **Instal**.
   (Kalau Play Protect memberi peringatan, pilih *Tetap instal* — ini karena aplikasinya buatan sendiri, bukan dari Play Store.)

## Langkah 3 — Atur di aplikasi
1. **Izin baca notifikasi** → tekan tombol merah → aktifkan **QRIS Suara**.
   - Android 13 ke atas: kalau muncul *"Setelan dibatasi"*, buka **Setelan → Aplikasi → QRIS Suara →
     titik tiga ⋮ (kanan atas) → Izinkan setelan terbatas**, lalu ulangi.
2. **Matikan penghemat baterai** untuk QRIS Suara (pilih *Tidak dibatasi / Jangan optimalkan*).
   Di HP Xiaomi/Oppo/Vivo/Realme juga aktifkan **Mulai otomatis (Autostart)** untuk aplikasi ini.
3. **Pilih gambar QRIS** dari galeri dan isi nama toko.
4. Tekan **🔊 Tes Suara**. Kalau suaranya bukan bahasa Indonesia, tekan *Pengaturan Suara Google* →
   pilih mesin **Google** → unduh bahasa **Indonesia**.
5. **Tes sungguhan**: minta teman bayar Rp1.000 ke QRIS kamu. Kalau notifikasi aplikasi merchant muncul,
   QRIS Suara akan langsung bersuara.

## Kalau tidak bersuara
- Pastikan notifikasi dari aplikasi merchant/bank **benar-benar muncul** di HP ini.
- Pastikan status di aplikasi: **✅ Aktif**.
- Volume media HP tidak nol, mode *Jangan Ganggu* mati.
- Coba matikan lalu nyalakan lagi izin notifikasi QRIS Suara.
- Kalau notifikasi aplikasi kamu punya kalimat unik yang tidak terbaca, kirim contoh teks notifikasinya
  (boleh disamarkan) supaya polanya ditambahkan.

## Suara juga di HP kedua (mis. Vivo)
Aplikasi bank cuma bisa login di HP utama, jadi HP utama yang **meneruskan** info pembayaran ke HP kedua
lewat layanan gratis **ntfy.sh** (tanpa daftar akun).

**Di HP utama (yang login bank, mis. Realme 8):**
1. Buka QRIS Suara → kartu **5. Suara juga di HP kedua**.
2. Centang **"HP ini HP UTAMA: kirim setiap pembayaran ke HP kedua"**.
3. Tekan **Salin Nama Topik**, lalu kirim nama topik itu ke HP kedua (misalnya lewat WhatsApp ke diri sendiri).

**Di HP kedua (mis. Vivo Y21):**
1. Instal aplikasi **ntfy** dari Play Store → tekan **+** → isi nama topik yang sama → **Subscribe**.
2. Instal **QRIS Suara** juga, beri izin baca notifikasi seperti biasa.
   **Jangan** centang "HP ini HP UTAMA" di HP kedua.
3. Matikan penghemat baterai & aktifkan Autostart untuk **ntfy** dan **QRIS Suara**.
4. Di HP utama tekan **📤 Tes Kirim ke HP Kedua** → HP kedua harus bunyi "seribu rupiah".

Kedua HP perlu internet (data/WiFi). Biasanya suara di HP kedua muncul 1–3 detik setelah HP utama.

## Privasi
Semua diproses **di HP kamu**, dan aplikasi tidak pernah meminta PIN/password.
Internet hanya dipakai kalau fitur **HP kedua** dinyalakan: yang dikirim cuma kalimat
"Pembayaran QRIS diterima Rp…" + nama toko ke ntfy.sh. Siapa pun yang tahu nama topiknya bisa ikut membaca,
jadi pakai nama topik acak bawaan aplikasi dan jangan dibagikan.
