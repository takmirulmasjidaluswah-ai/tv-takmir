# TV Masjid Al-Uswah — Aplikasi Android TV

Aplikasi ini membuka halaman **TV Display** layar penuh, suara otomatis (tanpa perlu menyentuh layar),
dan tetap berjalan **tanpa internet** memakai salinan offline yang dibuat otomatis.

## 1. Membangun APK lewat GitHub (disarankan repo TERPISAH)
1. Buat repository baru, misalnya `tv-takmir` (jangan di repo aplikasi HP, agar pembaruan aplikasi HP tidak tertukar).
2. Unggah seluruh isi folder proyek ini (termasuk folder `.github`).
3. Settings → Secrets and variables → Actions → New repository secret:
   - `KEYSTORE_BASE64` dan `KEYSTORE_PASSWORD` — **sama persis** dengan yang dipakai aplikasi HP (berkas milik Anda sendiri).
4. Tab **Actions** → *Bangun APK TV* → Run workflow. Tunggu ±5 menit.
5. Tab **Releases** → unduh `TV-Masjid-Al-Uswah.apk`.
Setiap pembangunan berikutnya otomatis menimpa aplikasi lama (tidak perlu dihapus).

## 2. Memasang di Android TV
- Salin APK ke flashdisk lalu buka dengan aplikasi File Manager di TV, **atau**
- Pasang aplikasi *Downloader* di TV dan ketik alamat APK di Releases, **atau**
- `adb connect IP-TV` lalu `adb install -r TV-Masjid-Al-Uswah.apk`.
Aktifkan dulu *Pengaturan → Keamanan → Sumber tidak dikenal* untuk aplikasi yang dipakai.

## 3. Cara kerja offline
- Beberapa menit setelah TV tampil dan ada internet, aplikasi membuat **salinan offline** (jadwal 35 hari, pengaturan, audio), lalu memperbaruinya tiap 12 jam.
- Bila internet mati atau server tak terjangkau, salinan dibuka otomatis; aplikasi mencoba online lagi tiap 2 menit.
- Panel live Mekah (YouTube) tetap butuh internet; slide, jadwal, adzan, dan iqamah berjalan dari salinan.
- Setelah salinan habis (±35 hari), sambungkan TV ke internet sebentar.

## 4. Tombol remote
- **Menu / Pengaturan / Info**, atau **tahan tombol OK** ±1,5 detik: membuka menu (Muat ulang, Buat salinan offline, Ganti alamat, Info, Keluar).
- **Kembali** dua kali: keluar aplikasi.

## 5. Menyala otomatis
Aplikasi mencoba terbuka saat TV menyala. Di Android 10 ke atas sebagian TV mewajibkan izin
*Tampil di atas aplikasi lain* (Pengaturan → Aplikasi → TV Masjid → Izin khusus). Jika tetap tidak terbuka, jadikan aplikasi ini sebagai aplikasi awal di pengaturan TV bila tersedia.

## Catatan
Pengaturan Hijriah, lokasi, dan tema diambil dari server; ubah lewat Pengaturan TV di web seperti biasa.
