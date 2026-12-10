# Release Notes — ALTOPRO 1.0.30 (31)

## Ringkasan

Hasil video sekarang diarahkan dengan timeline 10 detik yang membagi dialog, aksi, dan ekspresi ke jendela waktu. Prompt video dibuat terstruktur, dibatasi panjangnya, dan hasil render diperiksa durasi/resolusinya. Jika hasil tidak valid, aplikasi mencoba ulang dengan prompt ringkas.

## Perubahan

- **Timeline 10 detik:** dialog dibagi berdasarkan panjang kalimat, dengan lead-in 0,4 detik dan tail 0,4 detik. Setiap baris mendapat jendela waktu, ekspresi, body language, dan potongan aksi.
- **Prompt video terstruktur:** prompt memuat shot, scene, kamera, aksi, performance, timeline dialog, continuity lock, gaya sinematik, dan hard rules.
- **Batas panjang prompt:** prompt dipadatkan otomatis agar model fokus pada aksi, dialog, dan ekspresi.
- **Retry prompt ringkas:** bila render gagal atau hasil tidak valid, aplikasi mengulang dengan prompt yang lebih pendek sebelum pindah provider.
- **Validasi video:** durasi dan resolusi diperiksa; video di bawah 2 detik atau tanpa metadata valid ditolak.
- **Tampilan timeline:** kartu scene menampilkan jendela waktu dialog dan aksi.
- **Metadata video:** durasi dan resolusi ditampilkan setelah render.
- **Ekspresi per dialog:** `expression` dan `bodyLanguage` tetap wajib dan masuk ke timeline.
- **Versi:** 1.0.30 / 31.

## Verifikasi build

- `assembleRelease`: sukses.
- `bundleRelease`: sukses.
- APK: `versionCode 31`, `versionName 1.0.30`, targetSdk 36.
- APK signature: v2 valid.
- AAB: signed dan berisi `base/assets/index.html`.

## Catatan

- Timeline adalah arahan waktu untuk model video, bukan jaminan lip-sync frame-per-frame.
- Audio/TTS, SFX, ambience, dan musik belum termasuk dalam build ini.
