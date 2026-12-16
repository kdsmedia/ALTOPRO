# Play Store Listing — ALTOPRO / CinePrompt AI

## Status paket

- Versi: **1.1.5** (versionCode **39**)
- Package: `com.altomedia.cineprompt`
- Artifact utama: `ALTOPRO-1.1.5-39-release.aab`
- APK uji: `ALTOPRO-1.1.5-39-release.apk`
- Min SDK: 24 (Android 7.0)
- Target SDK: 36 (Android 16)
- Upload key: `ALTOPRO-upload.jks` (alias `altopro-upload`, di luar repo)

> **Blocker kebijakan sebelum submit:** aplikasi menjual paket API key Grok Premium
> melalui WhatsApp. API key adalah barang digital. Google Play umumnya mewajibkan
> Google Play Billing untuk penjualan barang digital di dalam aplikasi. Putuskan
> salah satu: hapus alur pembelian dari build Play Store, gunakan Play Billing,
> atau pastikan program pengecualian Play berlaku. Tanpa keputusan ini, risiko
> penolakan review tinggi. Ini bukan bug teknis.

## Metadata

| Field | Nilai |
| --- | --- |
| Nama aplikasi (maks. 30) | `ALTOPRO — CinePrompt AI` |
| Deskripsi singkat (maks. 80) | `Buat naskah, gambar, dan video film dengan AI.` |
| Kategori | `Art & Design` (alternatif: `Productivity`) |
| Tag | Film, AI, Screenwriting, Storyboard, Video |
| Email kontak | `[ISI EMAIL DUKUNGAN]` |
| Situs web | `[ISI URL SITUS, OPSIONAL]` |
| Kebijakan privasi | `[ISI URL PUBLIK privacy.html]` |
| Hapus akun | `[ISI URL PUBLIK delete-account.html]` |
| Ads | **Ya** — banner AdMob + rewarded AdMob |
| Pembelian dalam aplikasi | Tidak memakai Google Play Billing (lihat blocker) |
| Advertising ID | **Ya**, dipakai Google AdMob |

## Deskripsi lengkap

```text
ALTOPRO / CinePrompt AI adalah studio naskah dan visual film berbasis AI untuk membantu Anda menyusun cerita, adegan, gambar, dan video secara konsisten.

Fitur utama:
• Naskah film dengan struktur scene, dialog, dan kontinuitas.
• Pilihan mesin Gemini atau Grok untuk naskah, gambar, dan video.
• Render gambar scene dengan referensi karakter dan lokasi.
• Render video dari frame gambar scene.
• Ekspresi dan gestur pemeran mengikuti aksi serta dialog setiap scene.
• Timeline video 10 detik membagi dialog, aksi, dan ekspresi agar urutan adegan lebih presisi.
• Quality check video menolak hasil gelap/beku/cut dan mengulang dengan prompt ringkas.
• First-frame lock dan gerakan kamera menjaga kontinuitas visual dari gambar referensi.
• Proyek tersimpan, riwayat chat ALTO, dan sinkronisasi cloud opsional.
• ALTO, asisten chat yang bisa membantu ide cerita, mengatur genre/durasi, dan menjalankan perintah aplikasi.
• Status paket API key, kebijakan privasi, disclaimer, rating, dan kontak admin di dalam aplikasi.

Catatan:
• Hasil AI dapat tidak akurat, tidak lengkap, atau tidak sesuai harapan. Periksa kembali sebelum digunakan.
• Anda bertanggung jawab atas konten yang dimasukkan dan digunakan.
• Aplikasi memerlukan koneksi internet dan layanan pihak ketiga (Google Gemini, xAI Grok, Firebase).
• Login Google bersifat opsional. Tanpa login, proyek disimpan lokal di perangkat.
• Aplikasi menampilkan iklan melalui Google AdMob; iklan dapat dilewati/ditutup dan fitur generate tetap berjalan.
• Gunakan tombol Laporkan Konten AI di dalam Disclaimer untuk melaporkan konten yang tidak pantas.
```

## Grafik

| Aset | File | Ukuran | Catatan |
| --- | --- | --- | --- |
| App icon | `graphics/icon-512.png` | 512×512 | Full-bleed, 32-bit PNG |
| App icon round | `graphics/icon-round-512.png` | 512×512 | Alternatif |
| Feature graphic | `graphics/feature-graphic-1024x500.png` | 1024×500 | Tanpa teks penting di tepi |
| Screenshot 1 | `screenshots/phone-01-home.png` | 1170×2532 | Form produksi |
| Screenshot 2 | `screenshots/phone-02-settings.png` | 1170×2532 | Profil dan status paket |
| Screenshot 3 | `screenshots/phone-03-about-menu.png` | 1170×2532 | Tentang & bantuan |
| Screenshot 4 | `screenshots/phone-04-about-modal.png` | 1170×2532 | Modal Tentang |
| Screenshot 5 | `screenshots/phone-05-chat.png` | 1170×2532 | Chat ALTO |

Screenshot di folder ini berasal dari build sebelumnya. Ambil ulang dari build 1.1.5 karena header kini memakai tombol **Profil**.

## Data safety — jawaban yang disarankan

Jawab sesuai perilaku aktual build. Build 1.1.5:

- **Mengumpulkan data?** Ya.
- **Membagikan data?** Ya, untuk memproses permintaan pengguna ke penyedia AI dan menyimpan proyek cloud.
- **Enkripsi saat transit?** Ya (HTTPS).
- **Penghapusan data?** Ya, tersedia di aplikasi dan melalui tautan `delete-account.html`.
- **Advertising ID / analytics?** Ya untuk Advertising ID/device ID melalui Google AdMob. Tidak memakai Firebase Analytics native.
- **Iklan?** Ya: banner dan rewarded ad Google AdMob.

| Tipe data | Dikumpulkan | Dibagikan | Opsional | Tujuan |
| --- | --- | --- | --- | --- |
| Nama | Ya, jika login Google | Ya, ke Firebase | Ya | Akun |
| Alamat email | Ya, jika login Google | Ya, ke Firebase | Ya | Akun |
| ID pengguna | Ya, jika login Google | Ya, ke Firebase | Ya | Akun |
| Foto/video | Ya, jika dilampirkan | Ya, ke Gemini/xAI | Ya | Fungsi aplikasi |
| File/dokumen | Ya, jika dilampirkan | Ya, ke Gemini/xAI | Ya | Fungsi aplikasi |
| Konten buatan pengguna (naskah, prompt, chat) | Ya | Ya, ke Gemini/xAI/Firebase | Ya | Fungsi aplikasi |
| Riwayat pencarian/aplikasi | Ya, interaksi iklan | Ya, ke Google AdMob | Ya | Iklan |
| ID perangkat/iklan | Ya, Advertising ID/device ID | Ya, ke Google AdMob | Ya | Iklan dan pengukuran |
| Diagnostik | Ya, metadata iklan | Ya, ke Google AdMob | Ya | Iklan dan keamanan |

Catatan: data yang dikirim ke Gemini/xAI tunduk pada kebijakan retensi masing-masing penyedia. Jangan menyatakan data dihapus dari pihak ketiga jika penyedia menyimpannya sesuai kebijakan mereka.

## Content rating

- Isi kuesioner Play Console sesuai build final.
- Rekomendasi awal: **Teen / Remaja (13+)** karena aplikasi menerima konten buatan pengguna dan dapat menghasilkan konten AI.
- Deklarasikan **user-generated content** dan mekanisme laporan konten AI.
- Jika memilih rating lebih rendah, pastikan filter dan moderasi benar-benar membatasi konten dewasa.

## App content — deklarasi

- **Privacy policy:** isi URL publik dari `privacy.html`.
- **Ads:** Ya. Deklarasikan banner dan rewarded AdMob.
- **App access:** Tidak ada login wajib. Login Google hanya untuk sinkronisasi cloud.
- **Content rating:** selesaikan kuesioner; sediakan alasan untuk UGC/AI.
- **Target audience:** 13+; bukan aplikasi anak.
- **News app:** Tidak.
- **Health:** Tidak.
- **Financial features:** Tidak ada fitur keuangan; pembayaran paket API key di luar aplikasi tetap perlu ditinjau.
- **Government:** Tidak.
- **AI-generated content:** Ya. Jelaskan bahwa aplikasi menghasilkan naskah/gambar/video AI, ada disclaimer, dan tombol Laporkan Konten AI.
- **Account deletion:** Ya. Tautkan `delete-account.html` dan jelaskan alur di aplikasi.
- **Data safety:** isi sesuai tabel di atas.
- **Advertising ID:** Ya, untuk Google AdMob.

## Checklist sebelum menekan Submit

- [ ] Ganti semua placeholder `[ISI ...]`.
- [ ] Host `privacy.html` dan `delete-account.html` di URL HTTPS publik.
- [ ] Selesaikan keputusan pembelian API key (Play Billing / hapus / pengecualian).
- [ ] Upload AAB ke track Internal testing; instal dari Play dan uji login, render, simpan, unduh, hapus akun.
- [ ] Pastikan versi di Play Console = 1.1.5 (39).
- [ ] Upload screenshot dan feature graphic di atas.
- [ ] Isi data safety dan content rating.
- [ ] Tinjau kebijakan AI-generated content, UGC, dan rewarded ads AdMob.
- [ ] Jangan unggah keystore/password ke Play Console atau repo.
