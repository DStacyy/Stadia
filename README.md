# Stadia

> *Stadia* (dari bahasa Yunani kuno untuk satuan panjang lintasan perjalanan) — pelacak olahraga **100% offline** untuk Android, dirancang ringan, hemat baterai, dan bebas kuota internet.

---

## Fitur Utama (`v1.3.0`)

- **3 Mode Olahraga Sejajar**:
  - **Bersepeda** (`km/j`) dengan *grace period* 12 detik di awal sesi.
  - **Berlari** (`pace /km`).
  - **Jalan Kaki** (`pace /km`) dengan pendekatan **Hybrid (GPS + Sensor Langkah)** yang menghitung jarak GPS sekaligus mencatat jumlah langkah (*Steps*).
- **Auto Switch & Lock Mode**:
  - Menggabungkan GPS (`LocationManager`) dan sensor gerak (`Accelerometer`) untuk jeda otomatis saat berhenti dan lanjut otomatis saat bergerak kembali.
  - **Filter Top Speed 3-Sampel**: Mencegah *spike* kecepatan palsu akibat *glitch* GPS sesaat.
  - **Lock Mode**: Memaksa *Auto Switch* aktif dan mengunci kontrol layar (buka kunci dengan **tekan & tahan 2 detik**).
- **Countdown & Suara Panduan Offline (`TextToSpeech`)**:
  - Pilihan hitungan mundur sebelum mulai (`0 / 3 / 5 / 10 detik`).
  - Suara panduan dwibahasa (**Indonesia / English**) untuk countdown, mulai, auto-pause, auto-resume, serta rekap setiap 1 km lengkap dengan *audio ducking* agar musik latar tidak terputus.
- **Kontrol Notifikasi & Layar Kunci**:
  - Menampilkan jarak, waktu bergerak, dan metrik saat ini di *Lock Screen* lengkap dengan tombol **Jeda/Lanjut** & **Akhiri** (otomatis disembunyikan saat *Lock Mode* aktif).
  - Pengingat otomatis jika sesi terjeda lebih dari 15 menit.
- **Ringkasan Sesi, Splits 1 KM & Fun Fact**:
  - *Hero Stats* (Jarak Tempuh, Waktu Bergerak vs Total, Rata-rata Speed/Pace, Kecepatan Maks).
  - Diagram batang horizontal per 1 km dengan penanda segmen tercepat.
  - **Fun Fact** perbandingan jarak dwibahasa (Gunung Everest, Jembatan Suramadu, Monas, Marathon, dll.).
- **Share & Simpan ke Galeri (`Pictures/Stadia`)**:
  - **Kartu Ringkasan Klasik** ber-ikon lengkap dengan splits & fun fact.
  - **Editor Overlay Foto**: Ambil dari **Galeri** atau **Kamera**, sesuaikan rasio asli foto, pilih **8 warna teks ala IG Story** + **4 gaya latar** (*Transparan*, *Kaca Gelap*, *Kaca Terang*, *Bingkai Tipis*), serta **geser bebas & pinch/spread** di seluruh kanvas foto.
- **Riwayat, Rekor Pribadi & Backup JSON**:
  - Ringkasan 7 hari terakhir dan **Rekor Pribadi** (*Personal Best*: Jarak Terjauh, Kecepatan Maks, 1 KM Tercepat).
  - **Ekspor & Impor `.json`** anti-duplikat agar riwayat aman saat pindah perangkat atau update aplikasi.
- **Route Polyline (Opsional, Full Offline)**:
  - Rekam lintasan perjalanan dengan filter anti-noise dan penyederhanaan **Douglas-Peucker**, digambar di atas kanvas grid kotak-kotak matematika pada **Ringkasan Sesi**, thumbnail mini **Riwayat**, serta toggle siluet rute di **Overlay Foto**.
- **In-App Update Checker (Opsional via GitHub Releases)**:
  - Mengecek pembaruan dari GitHub Releases lengkap dengan ringkasan *What's New*, klasifikasi update kecil vs besar (dengan pengingat *Ekspor JSON*), dan tombol *Update Now* (tanpa memaksa).
- **Dwibahasa & Tema Hijau Pastel**:
  - Pilihan bahasa **Indonesia / English** secara instan, plus tema **Terang / Gelap / Ikuti Sistem** dengan navigasi bawah 3 tab (*Olahraga*, *Riwayat*, *Pengaturan*).

---

## Tech Stack
- **Bahasa & UI**: Kotlin, Jetpack Compose, Material 3
- **Lokasi & Sensor**: `android.location.LocationManager` (murni tanpa Google Play Services), `SensorManager`, `ForegroundService`
- **Suara Offline**: `android.speech.tts.TextToSpeech` + `AudioFocusRequest`
- **Penyimpanan Lokal**: SQLite (`SQLiteOpenHelper`), `SharedPreferences`, `MediaStore`

---

## Instalasi & Tips Realme UI / ColorOS
1. Unduh file **`Stadia-vX.Y.Z.apk`** dari halaman **Releases** GitHub.
2. Setelah instalasi, berikan izin **Lokasi** dan **Notifikasi**.
3. Masuk ke tab **Pengaturan → Optimasi Baterai Realme UI → Buka Info Aplikasi**, lalu aktifkan **Izinkan aktivitas latar belakang** agar pelacakan GPS tetap stabil saat layar dimatikan di saku atau tas.
4. Gunakan **Pengaturan → Ekspor JSON** secara berkala untuk mencadangkan riwayatmu.

---

*Dikembangkan oleh **Dimas / Celeste***
