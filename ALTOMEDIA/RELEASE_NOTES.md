# Release Notes — ALTOPRO 1.0.31 (32)

## Ringkasan

Pipeline video sekarang memakai frame referensi wajib, timeline 10 detik, prompt terstruktur, dan quality check lokal. Hasil yang gelap, beku, atau tidak valid ditolak dan dirender ulang dengan prompt ringkas.

## Perubahan

- **Frame referensi otomatis:** jika video dirender tanpa gambar scene, aplikasi membuat gambar scene lebih dulu agar wajah, kostum, properti, dan ekspresi punya acuan visual.
- **Timeline 10 detik:** dialog dibagi berdasarkan panjang kalimat, dengan lead-in 0,4 detik dan tail 0,4 detik. Setiap baris mendapat jendela waktu, ekspresi, body language, dan potongan aksi.
- **Prompt video terstruktur:** prompt memuat shot, scene, kamera, aksi, performance, timeline dialog, continuity lock, gaya sinematik, dan hard rules.
- **Batas panjang prompt:** prompt dipadatkan otomatis agar model fokus pada aksi, dialog, dan ekspresi.
- **Retry prompt ringkas:** bila render gagal atau hasil tidak valid, aplikasi mengulang dengan prompt yang lebih pendek sebelum pindah provider.
- **Quality check video:** lima frame sampel dianalisis untuk mendeteksi video gelap, beku, dan potensi cut. Video yang gagal QC ditolak.
- **Metadata video:** durasi, resolusi, status QC, dan jumlah cut ditampilkan setelah render.
- **Tampilan timeline:** kartu scene menampilkan jendela waktu dialog dan aksi.
- **Ekspresi per dialog:** `expression` dan `bodyLanguage` tetap wajib dan masuk ke timeline.
- **Versi:** 1.0.31 / 32.

## Verifikasi build

- `assembleRelease`: sukses.
- `bundleRelease`: sukses.
- APK: `versionCode 32`, `versionName 1.0.31`, targetSdk 36.
- APK signature: v2 valid.
- AAB: signed dan berisi `base/assets/index.html`.

## Catatan

- Timeline adalah arahan waktu untuk model video, bukan jaminan lip-sync frame-per-frame.
- Quality check mendeteksi masalah visual umum, bukan kesesuaian semantik penuh dengan naskah.
- Audio/TTS, SFX, ambience, dan musik belum termasuk dalam build ini.
