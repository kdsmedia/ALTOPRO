# Release Notes — ALTOPRO 1.1.0 (34)

## Ringkasan

Rilis ini menambahkan Admin Panel untuk akun Google admin, lengkap dengan Mode Pengguna, statistik cloud, daftar pengguna/proyek, detail scene, aksi hapus, dan log admin. Pipeline video tetap memakai frame referensi wajib, first-frame lock, gerakan kamera dari tipe shot, timeline 10 detik, prompt terstruktur, dan quality check lokal.

## Admin Panel

- Login Google dengan **`appsidhanie@gmail.com`** otomatis membuka Admin Panel.
- Admin dapat beralih ke **Mode Pengguna** untuk tetap menghasilkan naskah,
  gambar, dan video seperti pengguna biasa.
- Panel menampilkan statistik pengguna, proyek, scene, aktivitas tujuh hari,
  daftar pengguna, semua proyek cloud, detail scene, dan log admin.
- Admin dapat menghapus proyek cloud atau data Firestore pengguna. Akun Google
  pengguna tidak dihapus.
- Akses data ditegakkan oleh `firestore.rules`, bukan hanya pengecekan email di
  JavaScript. Terapkan aturan dengan `firebase deploy --only firestore:rules`.

## Perubahan

- **Frame referensi otomatis:** jika video dirender tanpa gambar scene, aplikasi membuat gambar scene lebih dulu agar wajah, kostum, properti, dan ekspresi punya acuan visual.
- **First-frame lock:** prompt mewajibkan frame pembuka sama dengan gambar referensi, lalu animasi bergerak tanpa reframing atau relighting.
- **Gerakan kamera:** push-in, dolly, tracking, atau tilt diturunkan dari tipe shot; prompt melarang whip pan, zoom pumping, dan crash zoom.
- **Timeline 10 detik:** dialog dibagi berdasarkan panjang kalimat, dengan lead-in 0,4 detik dan tail 0,4 detik. Setiap baris mendapat jendela waktu, ekspresi, body language, dan potongan aksi.
- **Prompt video terstruktur:** prompt memuat shot, scene, first-frame lock, kamera, gerakan kamera, aksi, performance, timeline dialog, continuity lock, gaya sinematik, dan hard rules.
- **Batas panjang prompt:** prompt dipadatkan otomatis agar model fokus pada aksi, dialog, dan ekspresi.
- **Retry prompt ringkas:** bila render gagal atau hasil tidak valid, aplikasi mengulang dengan prompt yang lebih pendek sebelum pindah provider.
- **Quality check video:** lima frame sampel dianalisis untuk mendeteksi video gelap, beku, dan cut. Video yang gagal QC ditolak.
- **Metadata video:** durasi, resolusi, status QC, dan jumlah cut ditampilkan setelah render.
- **Tampilan timeline:** kartu scene menampilkan jendela waktu dialog dan aksi.
- **Ekspresi per dialog:** `expression` dan `bodyLanguage` tetap wajib dan masuk ke timeline.
- **Versi:** 1.1.0 / 34.

## Verifikasi build

- `assembleRelease`: sukses.
- `bundleRelease`: sukses.
- APK: `versionCode 34`, `versionName 1.1.0`, targetSdk 36.
- APK signature: v2 valid.
- AAB: signed dan berisi `base/assets/index.html`.

## Catatan

- Timeline adalah arahan waktu untuk model video, bukan jaminan lip-sync frame-per-frame.
- Quality check mendeteksi masalah visual umum, bukan kesesuaian semantik penuh dengan naskah.
- Audio/TTS, SFX, ambience, dan musik belum termasuk dalam build ini.
