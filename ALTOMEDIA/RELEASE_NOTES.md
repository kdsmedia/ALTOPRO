# Release Notes — ALTOPRO 1.0.29 (30)

## Ringkasan

Ekspresi dan gestur pemeran sekarang mengikuti aksi serta dialog setiap scene. Teks dialog yang sudah dihasilkan naskah dipakai langsung sebagai arahan performa, sehingga model gambar/video menerima siapa berbicara, emosi apa yang harus terlihat, dan bagaimana tubuh serta wajah bereaksi.

## Perubahan

- **Ekspresi per baris dialog:** setiap `dialogueLines` memiliki `expression` (mata, alis, mulut, rahang, napas) dan `bodyLanguage` (tangan, bahu, jarak, arah pandang, gestur).
- **Busur performa scene:** `performanceDirection` menjelaskan perubahan ekspresi selama 10 detik, termasuk siapa bereaksi terhadap siapa.
- **Schema naskah:** Gemini wajib mengisi `expression`, `bodyLanguage`, dan `performanceDirection`; field ini masuk ke schema batch dan audit revisi.
- **Audit naskah:** script editor AI memperbaiki ekspresi generik menjadi detail mikro dan memastikan ekspresi cocok dengan isi kalimat serta `actionDescription`.
- **Prompt gambar:** frame scene menerima arahan ekspresi dan bahasa tubuh agar momen yang dipilih sudah tepat.
- **Prompt video:** Gemini Omni dan Grok menerima dialog lengkap beserta ekspresi/gestur per baris, arahan busur emosi, dan larangan menampilkan subtitle.
- **Fallback lokal:** jika model lama belum mengisi ekspresi, aplikasi menurunkan ekspresi dari kata kunci dialog/aksi agar scene tetap punya arahan yang spesifik.
- **Tampilan scene:** panel **Ekspresi & Performa** menampilkan busur ekspresi dan detail per dialog.
- **Validasi:** scene ditolak bila `performanceDirection` kosong atau baris dialog tidak punya `expression`/`bodyLanguage`.
- **Versi:** 1.0.29 / 30.

## Verifikasi build

- `assembleRelease`: sukses.
- `bundleRelease`: sukses.
- APK: `versionCode 30`, `versionName 1.0.29`, targetSdk 36.
- APK signature: v2 valid.
- AAB: signed, berisi `base/manifest`, `base/dex`, dan `base/assets/index.html`.

## Catatan

- Ekspresi yang dihasilkan model tetap perlu diperiksa pada perangkat nyata; model video dapat menyederhanakan mikro-ekspresi.
- Jika aplikasi dipasang lewat Play Store, daftarkan juga SHA-1 **App signing key** dari Play Console di Firebase.
