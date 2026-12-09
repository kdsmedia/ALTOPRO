# Release Notes — ALTOPRO 1.0.25 (26)

## Ringkasan

Rilis audit dan kesiapan Play Store. Fokus: keamanan signing, izin minimum, privasi, dan kelengkapan halaman Tentang/Bantuan.

## Perubahan

- **Keamanan signing:** upload key baru `ALTOPRO-upload.jks` (RSA 4096, alias `altopro-upload`). Key lama yang pernah masuk repo publik dipensiunkan.
- **Repo hygiene:** `ALTOMEDIA.jks`, `keystore.properties`, dan file kredensial lain dikeluarkan dari tracking; contoh file disediakan.
- **Izin minimum:** hanya `INTERNET` dan `WRITE_EXTERNAL_STORAGE` (maks. Android 9). Izin baca media dan notifikasi dihapus.
- **Backup:** `allowBackup=false`, `dataExtractionRules`, dan `fullBackupContent=false`; data tidak ikut cloud backup/transfer.
- **Privasi:** Firebase Analytics native dihapus. Advertising ID/AD_ID sekarang hanya dipakai Google AdMob untuk iklan banner/rewarded.
- **Akun:** tombol **Hapus Akun & Data** di Kebijakan Privasi; menghapus proyek cloud, data lokal, riwayat chat, pengaturan, dan akun Firebase.
- **Konten AI:** tombol **Laporkan Konten AI** di Disclaimer.
- **Tentang & Bantuan:** Tentang Aplikasi, Kebijakan Privasi, Disclaimer, Beri Rating, dan Kontak Admin via WhatsApp.
- **Ikon:** monochrome adaptive icon untuk Android 13+.
- **Iklan:** banner AdMob native di bawah WebView; rewarded ad pada tombol HASILKAN NASKAH. Generate tetap berjalan jika iklan gagal/timeout.
- **WebView:** navigasi http/https di luar origin aplikasi dibuka di browser, bukan di WebView; path aset menolak `..`.
- **Dokumentasi:** README, panduan upload, store listing, data safety, privacy policy, dan halaman hapus akun.
- **Versi:** 1.0.25 / 26.

## Verifikasi build

- `assembleRelease`: sukses.
- `bundleRelease`: sukses.
- `lintRelease`: 0 error.
- APK signature: v2 valid, SHA-256 sertifikat `BF:02:4A:CE:F6:CE:E4:75:6B:BA:B8:89:E5:45:28:97:C7:1B:96:E5:7A:31:83:52:6E:E3:FF:1E:1E:BD:EF:F2`.
- AAB: signed, berisi `base/manifest`, `base/dex`, `base/assets/index.html`.
- Izin final: `INTERNET`, `WRITE_EXTERNAL_STORAGE` (maxSdk 28), `READ_EXTERNAL_STORAGE` (maxSdk 28, implisit).

## Catatan

- Tidak ada `mapping.txt` karena minify/R8 tidak diaktifkan.
- Pembelian paket API key via WhatsApp masih ada dan perlu keputusan kebijakan sebelum submit Play Store.
