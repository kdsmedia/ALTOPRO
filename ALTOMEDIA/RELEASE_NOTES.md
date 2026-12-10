# Release Notes — ALTOPRO 1.0.28 (29)

## Ringkasan

Peningkatan akurasi naskah dan kontinuitas visual: Gemini sekarang menerima sinopsis asli dan beat wajib di setiap batch, lalu hasilnya diaudit ulang per episode. Karakter, dialog, kostum, lokasi, dan properti dikunci dengan validasi khusus agar tidak tertukar atau berubah di tengah adegan.

## Perubahan

- **Story anchor:** sinopsis asli dikirim ulang ke setiap batch scene sebagai sumber kebenaran tunggal, sehingga alur tidak mudah melenceng.
- **Beat sheet:** setiap episode memiliki 4–6 beat wajib (`beatId`, `purpose`, `mandatoryEvent`, `outcome`). Setiap scene wajib memilih `storyBeatId` dan menjelaskan `plotPurpose`.
- **Audit naskah:** setelah semua scene dibuat, script editor AI memeriksa kecocokan dengan sinopsis/beat, kesinambungan aksi, dan kesinambungan dialog. Revisi diterapkan sebelum validasi akhir.
- **Dialog natural & anti-tertukar:** dialog wajib memakai bahasa percakapan sehari-hari. Setiap baris disimpan sebagai `dialogueLines` berisi `speaker` dan `line`; validator menolak pembicara yang tidak ada di `charactersPresent`.
- **Kunci sheet karakter:** `characterLock` menyalin wajah/rambut, kostum, dan gaya bicara dari Bible. Kostum tidak boleh berubah di tengah adegan.
- **Kunci properti:** Bible memiliki daftar `props` (bentuk, warna, bahan, ukuran, pemegang, lokasi). Setiap scene membawa `propLock` agar properti sekitar dan yang dipegang tidak berubah bentuk/warna/posisi.
- **Kunci lokasi:** `locationChanged` hanya true jika cerita benar-benar pindah. Jika masih di lokasi yang sama, lokasi scene sebelumnya dipertahankan dan `locationLock` menyalin arsitektur dari Bible.
- **Audit kontinuitas:** audit episode memeriksa pembicara dialog, lock karakter/properti/lokasi, dan konsistensi kostum sebelum validasi akhir.
- **Prompt gambar/video:** `characterLock`, `propLock`, dan `locationLock` ikut dikirim ke model gambar dan video sebagai aturan kontinuitas terkunci.
- **Tampilan Bible:** daftar properti tetap ditampilkan di panel Master Production Bible dan ringkasan scene.
- **Batch lebih kecil:** maksimal 15 scene per panggilan, dengan konteks 3 scene sebelumnya untuk menjaga kesinambungan.
- **Validasi diperketat:** cakupan beat, `storyBeatId` yang valid, `plotPurpose`, `dialogueIntent`, dialog formal, dan duplikasi dialog/aksi.
- **Genre baru:** pilihan **Komedi Absurd** ditambahkan, lengkap dengan arahan humor absurd yang tetap aman PG.
- **Tampilan Bible:** gaya bicara setiap karakter ditampilkan di Master Cast Bible.
- **Versi:** 1.0.28 / 29.

## Verifikasi build

- `assembleRelease`: sukses.
- `bundleRelease`: sukses.
- APK: `versionCode 29`, `versionName 1.0.28`, targetSdk 36.
- APK signature: v2 valid, SHA-1 `57:6A:EB:28:2A:E5:45:7C:20:4F:33:37:34:B4:44:12:71:6E:59:CF`.
- AAB: signed, berisi `base/manifest`, `base/dex`, `base/assets/index.html`.

## Catatan

- Jika aplikasi dipasang lewat Play Store, daftarkan juga SHA-1 **App signing key** dari Play Console di Firebase.
- Build debug memerlukan SHA-1 debug keystore sendiri agar login Google berfungsi.
- Tidak ada `mapping.txt` karena minify/R8 tidak diaktifkan.
