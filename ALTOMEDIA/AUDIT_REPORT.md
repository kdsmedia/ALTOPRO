# Audit Report — ALTOPRO 1.1.5 (39)

Tanggal audit: 2026-12-09
Cakupan: source Android/WebView, manifest, signing, dependency, HTML/JS, UI, dan paket rilis.

## Ringkasan

Build akhir berhasil, lint 0 error, APK/AAB bertanda tangan, dan UI utama lolos uji browser. Ada dua hal yang bukan bug teknis tetapi menghambat atau berisiko saat submit Play Store: **kebijakan pembelian API key** dan **key lama yang masih ada di riwayat repo publik sampai perubahan di-push**.

## Temuan dan tindakan

| Tingkat | Temuan | Status |
| --- | --- | --- |
| Kritis | `ALTOMEDIA.jks` dan `keystore.properties` pernah dilacak di repo publik | Key lama dianggap compromised; key baru dibuat di luar repo; file dihapus dari index. **Belum di-push**, jadi riwayat remote masih memuat key lama. |
| Tinggi | Penjualan paket API key Grok Premium via WhatsApp | **Belum diperbaiki**; perlu keputusan produk/kebijakan (Play Billing, hapus alur, atau pengecualian). |
| Sedang | Izin notifikasi tidak diminta dengan jelas | `POST_NOTIFICATIONS` diminta lewat dialog sistem saat pertama buka di Android 13+; rationale disediakan, channel dibuat saat startup, dan tombol Pengaturan Notifikasi tersedia di Profil. |
| Sedang | Firebase Analytics native membawa AD_ID dan pelacakan | Dependency dihapus; AD_ID sekarang hanya dari Google AdMob untuk iklan. |
| Sedang | Backup cloud dapat menyalin data proyek | `allowBackup=false`, `dataExtractionRules`, `fullBackupContent=false`. |
| Sedang | Tidak ada penghapusan akun untuk kebijakan Play | Ditambahkan **Hapus Akun & Data**; menghapus proyek cloud/lokal, chat, pengaturan, akun Firebase. |
| Sedang | Tidak ada jalur laporan konten AI | Ditambahkan **Laporkan Konten AI** di Disclaimer. |
| Sedang | WebView membuka http/https eksternal di dalam WebView | Navigasi eksternal sekarang dibuka di browser; bridge tetap dibatasi ke origin aplikasi. |
| Rendah | Path aset bisa mengandung `..` | Ditolak dengan 404. |
| Rendah | Fallback versi di HTML masih 1.0.23 | Diubah ke 1.1.5. |
| Rendah | Ikon monochrome belum ada | Ditambahkan untuk Android 13+. |
| Rendah | Warning dependency/kotlin metadata | Tidak memblokir build; dependency dapat diperbarui terpisah. |
| Sedang | Iklan AdMob ditambahkan | Banner native + rewarded ad; generate tetap berjalan jika iklan gagal/timeout. |
| Sedang | Admin Panel tanpa pembatasan server | Ditambahkan `firestore.rules`; email admin diverifikasi di client untuk UX dan di rules untuk akses data. Admin tetap bisa memakai Mode Pengguna. |
| Rendah | Profil pengguna belum terstruktur dan berpotensi membingungkan soal API key | Profil dirapikan menjadi tiga blok: Data Profil, Daftar Harga Paket, dan Tentang & Bantuan. Tidak ada input API key manual untuk pengguna; key hanya diatur Admin. |
| Sedang | Pengguna masih dapat membuka pengaturan mesin AI/API key dari profil dan ALTO | Tombol **Pengaturan Mesin AI** dihapus dari profil pengguna; modal mesin hanya dapat dibuka Admin. ALTO menolak perintah ubah provider/buka pengaturan. Jika paket belum aktif, tombol render mengarahkan pengguna untuk menghubungi Admin, bukan membuka form API key. |
| Rendah | Admin harus mencari akun secara manual di daftar panjang | Tab Cari Pengguna mencari berdasarkan email/UID, menampilkan kartu akun dengan tombol APIKEY, lalu form API key + durasi + SIMPAN. Masa aktif gambar/video mengikuti durasi paket. |
| Rendah | Foto profil tidak mencerminkan Akun Google | Avatar header dan modal profil memakai `photoURL` Akun Google; fallback ke inisial nama jika foto kosong atau gagal dimuat. |
| Rendah | Fitur beli API key terlihat di profil admin | Blok Daftar Harga Paket dan tombol pesan disembunyikan untuk admin; pengaturan mesin tidak lagi tampil untuk pengguna. |
| Sedang | API key default naskah/chat hanya bisa diganti lewat build ulang | Tab **Pengaturan AI** di Admin Panel menyimpan API key Gemini default ke `artifacts/{appId}/config/defaultApiKeys`. Key dipakai lebih dulu untuk naskah dan chat ALTO; key build menjadi cadangan. Rules mengizinkan pengguna login membaca dan hanya Admin menulis. |
| Sedang | Parameter Grok image/video belum mengikuti dokumentasi terbaru | Gambar memakai pilihan kualitas `1k/low`, `1k/medium`, atau `2k/medium`; referensi multi-gambar memakai tag `<IMAGE_n>`; video memakai image-to-video, `reference_images` karakter/lokasi, `generate_audio: true`, progress polling, deteksi `respect_moderation`, dan polling 10 menit. Parameter opsional yang ditolak API diulang tanpa parameter tersebut. |

## Verifikasi

- `./gradlew clean assembleRelease bundleRelease lintRelease`: **BUILD SUCCESSFUL**.
- Lint: **0 error**; warning hanya dependency update, `setJavaScriptEnabled`, dan monochrome v26.
- APK: `versionCode 39`, `versionName 1.1.5`, targetSdk 36.
- APK signature: v2 valid; SHA-256 sertifikat `BF:02:4A:CE:F6:CE:E4:75:6B:BA:B8:89:E5:45:28:97:C7:1B:96:E5:7A:31:83:52:6E:E3:FF:1E:1E:BD:EF:F2`.
- AAB: `jarsigner -verify` exit 0; berisi manifest, dex, dan `base/assets/index.html`.
- Ekspresi pemeran: `test_expression.js` lulus; fallback mengisi `expression`/`bodyLanguage` dari dialog dan aksi, prompt Grok/Gemini yang ditangkap memuat ekspresi + dialog, dan kartu scene menampilkan panel **Ekspresi & Performa**.
- AAB 1.1.5 memuat `performanceDirection`, `bodyLanguage`, `buildScenePerformancePrompt`, `buildVideoTimeline`, dan `buildSceneVideoPrompt` di `base/assets/index.html`.
- Video: `test_video_prompt.js` dan `test_video_qc.js` lulus; 8 baris dialog tetap berada di bawah 9,6 detik, prompt dibatasi 5.200 karakter, scene hening menghasilkan 3 beat, prompt memuat first-frame lock + gerakan kamera, video rusak ditolak, video hitam ditolak QC, dan video bergerak lolos QC.
- Grok image/video: `test_grok_image_video_docs.js` lulus; request gambar memakai pilihan kualitas `1k/low`, `1k/medium`, atau `2k/medium`, referensi multi-gambar memakai tag `<IMAGE_n>`, request video memakai image-to-video + `reference_images` dengan tag `<IMAGE_n>`, mode reference-only tanpa frame, `generate_audio: true`, progress polling, deteksi `respect_moderation`, dan tanpa `aspect_ratio` saat frame gambar dikunci. `test_grok_api_fallbacks.js` lulus untuk fallback `quality`/`resolution` dan `generate_audio`.
- Izin final: `INTERNET`, `ACCESS_NETWORK_STATE`, `POST_NOTIFICATIONS`, `FOREGROUND_SERVICE`, `FOREGROUND_SERVICE_DATA_SYNC`, `WAKE_LOCK`, `WRITE_EXTERNAL_STORAGE` (maxSdk 28), ditambah izin Google AdMob (`AD_ID`, `ACCESS_ADSERVICES_*`).
- Tidak ada `.jks`, `keystore.properties`, `apikeys.properties`, atau `local.properties` di APK/AAB.
- Admin Panel: Puppeteer menguji deteksi email admin, auto-open panel, Mode Pengguna, kembali ke panel, daftar pengguna/proyek/log, detail scene, dan penolakan non-admin. Hasil `ok: true`, tanpa page error.
- Admin APIKEY: pencarian email/UID menampilkan satu akun + tombol APIKEY; SIMPAN mengirim API key, durasi, dan status aktif; gate gambar/video aktif sampai kedaluwarsa lalu menolak.
- Admin Pengaturan AI: `test_admin_default_script_key.js` lulus; Admin menyimpan/menghapus API key Gemini default, key langsung dipakai `getScriptApiKey()` dan `getChatApiKey()`, status menampilkan key tersamarkan, dan non-admin tidak dapat menyimpan.
- Akses pengguna: `test_user_no_api_settings.js` lulus; profil pengguna tidak memiliki tombol/form/modal pengaturan mesin atau API key, `toggleApiKeyModal(true)` tidak membuka modal untuk non-admin, dan ALTO menolak perintah ubah provider. `test_admin_engine_access.js` memastikan Admin masih dapat membuka dan menyimpan pengaturan mesin.
- Foto profil: Puppeteer menguji avatar header dan modal memakai `photoURL`, lalu kembali ke inisial nama saat foto kosong atau URL rusak.
- Profil fullscreen: pada viewport 390x844, panel profil dan isinya memenuhi seluruh viewport; area konten tetap dapat digulir.
- Profil admin: Puppeteer memastikan blok Daftar Harga Paket dan tombol pembelian tidak tampil untuk admin, sedangkan pengguna biasa tetap melihatnya.
- Firestore rules: Firebase Emulator menjalankan 14 pemeriksaan; admin bisa membaca collection group proyek, pengguna, dan log, sedangkan pengguna biasa hanya bisa mengakses proyek miliknya.
- Firestore rules key default: `rules_default_key_test.js` lulus 7 pemeriksaan; pengguna login dan admin dapat membaca `config/defaultApiKeys`, tamu ditolak, pengguna biasa tidak dapat menulis/menghapus, dan admin dapat menulis/menghapus.
- JS: semua blok script lolos `node --check`.
- Notifikasi: `test_notification_settings.js` lulus; tombol Profil memanggil bridge `requestOrOpenNotificationSettings`, label berubah antara **Aktifkan Izin Notifikasi** dan **Notifikasi Aktif — Buka Pengaturan**, dan tidak ada page error.
- UI: Puppeteer menguji modal pengaturan, Tentang/Privasi/Disclaimer, rating, WhatsApp, chat, kunci API tidak tersimpan, penghapusan data lokal, dan tidak ada nomor admin yang terlihat di DOM. Hasil `ok: true`, tanpa page error.
- Reward ad fallback diuji di browser: bridge tidak tersedia, unavailable, rewarded, dan dismissed semuanya menyelesaikan promise; generate tetap berjalan saat iklan unavailable.

## Batas pengujian

- Tidak ada panggilan AI live (Gemini/Grok) karena kuota/kredensial.
- Tidak ada uji di perangkat fisik/emulator Android; verifikasi native terbatas pada build, lint, manifest, dan signature.
- Firestore rules dan login Google end-to-end belum diuji dari Play build.
- Review Play Store tidak dapat dijalankan dari sini.

## Sebelum submit

1. Push penghapusan secret ke repo dan rotasi/revoke key lama; jika Play Console sudah punya upload key lama, reset upload key.
2. Putuskan kebijakan pembelian API key.
3. Host `privacy.html` dan `delete-account.html`.
4. Isi email/URL placeholder di store listing.
5. Uji internal track di perangkat nyata.
