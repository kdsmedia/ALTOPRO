# ALTOPRO

Aplikasi Android (WebView) untuk CinePrompt AI — studio pembuat naskah, visual, dan video film.

## Identitas aplikasi

| Item | Nilai |
| --- | --- |
| Nama aplikasi | **ALTOPRO** |
| Package name / applicationId | **com.altomedia.cineprompt** |
| Version name / code | 1.0.23 / 24 |
| Min SDK / Target SDK | 24 / 36 |
| Keystore | `ALTOMEDIA.jks` |
| Key alias | `kdsmedia` |
| Masa berlaku kunci | 10.000 hari |
| Subject sertifikat | `CN=ALTOMEDIA, OU=Developer, O=ALTOMEDIA, L=Karawang, ST=Jawa Barat, C=ID` |
| SHA-256 sertifikat | `4E:8B:20:85:8B:3F:35:68:93:1F:E9:8C:68:6F:C4:0E:DA:C4:94:14:AD:15:AE:96:9B:84:30:6B:C1:F7:B5:1D` |

APK release bertanda tangan: `dist/ALTOPRO-1.0.23-release.apk`.

> **Peringatan keamanan:** repositori ini menyertakan private key
> (`ALTOMEDIA.jks`) dan password keystore (`keystore.properties`). Siapa pun
> yang memiliki keduanya dapat menandatangani update atas nama aplikasi ini.
> Jaga repositori tetap privat dan batasi akses.

## Perizinan

- `INTERNET` — memuat aplikasi, API Gemini/Grok, Firebase, dan aset CDN.
- `READ_EXTERNAL_STORAGE` (Android 12 ke bawah), `READ_MEDIA_IMAGES`, dan
  `READ_MEDIA_VIDEO` — memilih/membaca foto pemeran dan menyimpan hasil.
- `WRITE_EXTERNAL_STORAGE` (Android 9 ke bawah) — menyimpan unduhan ke folder
  Downloads.
- `POST_NOTIFICATIONS` (Android 13+) — menampilkan notifikasi unduhan.

## Dua API Key & Pemilihan Mesin

- Isi **Gemini API Key** dan/atau **Grok (xAI) API Key** lewat ikon gembok di header.
- Pilih mesin secara terpisah untuk **Naskah**, **Gambar**, dan **Video**: Gemini atau Grok.
- Naskah Gemini memakai `gemini-3.8-flash` (cadangan: `gemini-3.6-flash`, `gemini-2.5-flash`, `gemini-3.5-flash-lite`) dan key naskah bawaan bila kolom Gemini kosong; naskah Grok memakai `grok-4.7`.
- Gambar Gemini memakai `gemini-3-pro-image` (cadangan: `gemini-3.1-flash-image`, `gemini-nano-banana-2.1`, `gemini-3.1-flash-lite-image`, `gemini-2.5-flash-image`); gambar Grok memakai `grok-imagine-image-2.0`.
- Video Gemini memakai `gemini-omni-1.2-flash`; video Grok memakai `grok-imagine-video-1.5`.
- Kontinuitas: batch naskah diproses berurutan dengan konteks scene sebelumnya, lalu divalidasi ketat untuk urutan scene, lokasi, pemeran, waktu, dialog, dan aksi duplikat. Generate naskah berhenti dengan pesan jelas bila hasil AI tidak lolos validasi atau memakai fallback.
- Gambar memakai referensi karakter/lokasi dan `images/edits` Grok; video memakai frame gambar scene sebagai input image-to-video.
- Download gambar/video memakai native bridge: `data:`/`blob:` diubah menjadi byte lalu disimpan ke MediaStore/Downloads lewat background executor, dengan fallback ke folder aplikasi bila MediaStore gagal.
- API Key disimpan di memori sesi (tidak ditulis ke localStorage). Isi ulang setelah aplikasi ditutup.

## Key Naskah Bawaan

- Key Gemini untuk fitur naskah ditanam saat build dari `apikeys.properties`
  di root proyek. File itu **tidak di-commit** ke repositori.
- Key tidak ditampilkan di UI dan tidak ditulis ke `assets/index.html`.
  `MainActivity` menyuntikkannya ke WebView saat halaman dimuat, lalu elemen
  script-nya dihapus.
- Key bawaan dipakai untuk **Naskah Gemini** dan **Chat ALTO**. Gambar dan Video
  Gemini memerlukan Gemini API Key yang diisi pengguna.
- Untuk build ulang, buat `apikeys.properties`:

  ```properties
  defaultScriptApiKey=<key>
  ```

- Peringatan: key di dalam APK dapat diekstrak. Gunakan key terbatas, pantau
  kuota, dan rotasi bila perlu.

## Tentang & Bantuan

- Bagian **Tentang & Bantuan** berada di dalam modal Pengaturan API Key.
- Berisi **Tentang Aplikasi**, **Kebijakan Privasi**, **Disclaimer**,
  **Beri Rating**, dan **Kontak Admin via WhatsApp**.
- Tentang, Privasi, dan Disclaimer dibuka dalam modal informasi dengan gaya yang
  sama seperti modal pengaturan.
- Beri Rating membuka Google Play untuk paket `com.altomedia.cineprompt`.
- Kontak Admin memakai nomor WhatsApp order yang sama; nomor tidak ditampilkan.
- Versi aplikasi di modal Tentang dibaca dari konfigurasi native.

## Chat ALTO

- Tombol melayang di kanan bawah membuka chat ALTO **fullscreen**. Tombol tutup
  atau Escape menutup chat.
- Panel chat memberi jarak di atas navigation bar Android; kolom input tidak
  terpotong tombol navigasi bawaan HP.
- Popup Pengaturan API Key diratakan ke atas dan diberi jarak bawah agar tidak
  tertutup navigation bar.
- Ikon chat melayang bersih: tanpa background/blok dan tanpa teks "AI".
- Panel chat memakai permukaan lebih terang dengan border amber, berbeda dari
  background aplikasi agar tidak terlihat menyatu.
- ALTO memakai key Gemini bawaan yang sama dengan key naskah; jika key bawaan
  tidak ada, ALTO memakai Gemini API Key yang diisi pengguna.
- Tombol **Pesan via WhatsApp** membuka chat WhatsApp langsung ke nomor order
  dengan detail paket sudah terisi. Nomor tidak ditampilkan di antarmuka.
- ALTO bisa mengobrol, memberi saran, menganalisis lampiran, dan menjalankan
  perintah aplikasi.
- Perintah yang didukung: mengubah ide cerita, genre, negara, bahasa, durasi,
  aspect ratio, gaya visual, sinematografi; memilih mesin Gemini/Grok;
  membuka pengaturan API Key; generate naskah; render gambar/video scene;
  membuka proyek tersimpan; menggulir ke bagian form; mengisi contoh cerita;
  dan menghapus chat.
- Lampiran: gambar, PDF, teks, audio, dan video. Maksimal 3 file, 8 MB per
  file, total 10 MB. Gambar dikompresi otomatis.
- Header chat menampilkan proyek aktif: judul dan jumlah scene.
- ALTO menerima konteks proyek aktif: ide cerita/form, judul, sinopsis,
  karakter, lokasi, episode, daftar scene, status gambar/video, dan status
  simpan. ALTO menjawab berdasarkan data proyek itu, bukan mengarang.
- ALTO bisa membuka scene tertentu, menyimpan proyek, dan mengunduh naskah.
- Riwayat chat disimpan lokal di perangkat dan bisa dihapus dari header chat.
- ALTO tidak pernah menampilkan API Key.

## Tampilan

- Scrollbar aplikasi disembunyikan di seluruh halaman dan panel chat.
  Halaman tetap bisa digulir dengan sentuhan atau scroll.

## Render Gambar & Video

- Key Gemini bawaan hanya dipakai untuk **Naskah Gemini** dan **Chat ALTO**.
- Gambar dan Video Gemini memerlukan Gemini API Key yang diisi pengguna.
- Grok memerlukan Grok API Key.
- Jika key belum diisi, kotak render gambar/video menampilkan teks merah
  **HARAP MASUKAN APIKEY** dan tombol **Isi API Key**.
- Naskah Gemini tetap bisa di-generate tanpa mengisi API Key karena memakai
  key bawaan.

## Struktur proyek

```
app/src/main/
├── AndroidManifest.xml
├── assets/index.html              # Aplikasi web CinePrompt AI
├── java/com/altomedia/cineprompt/MainActivity.java
└── res/                           # Ikon, tema, string
ALTOMEDIA.jks                      # Keystore penandatangan
keystore.properties                # Kredensial keystore untuk Gradle
apikeys.properties                 # Key naskah bawaan (lokal, tidak di-commit)
app/google-services.json           # Konfigurasi Firebase Analytics
dist/ALTOPRO-1.0.23-release.apk     # Hasil build lokal (tidak di-commit)
```

`MainActivity` memuat `assets/index.html` melalui origin virtual
`https://appassets.androidplatform.net/` (bukan `file://`), sehingga
localStorage, cookie, dan `fetch` berjalan seperti di browser. WebView juga
menangani pemilih file, unduhan `data:`/`blob:` (gambar & naskah), unduhan
`http(s)` (video) lewat DownloadManager, dan tombol back.

## Build

Prasyarat: JDK 17+ dan Android SDK dengan `platforms;android-36` serta
`build-tools;36.0.0`, Android Gradle Plugin 8.9.1, dan Gradle 8.11.1. Atur
`sdk.dir` di `local.properties` bila lokasi SDK berbeda. Aplikasi memakai
`compileSdk`/`targetSdk` 36 (Android 16) dan `minSdk` 24.

```bash
./gradlew assembleRelease
```

Hasil build: `app/build/outputs/apk/release/ALTOPRO-1.0.23-release.apk`

`apikeys.properties` bersifat opsional. Tanpa file itu, build tetap berjalan
tetapi key naskah bawaan kosong dan pengguna harus mengisi Gemini API Key
sendiri.

Konfigurasi signing dibaca dari `keystore.properties` yang disertakan:

```properties
storeFile=ALTOMEDIA.jks
storePassword=<lihat keystore.properties>
keyAlias=kdsmedia
keyPassword=<lihat keystore.properties>
```

## Catatan

- `ALTOMEDIA.jks` dan `keystore.properties` adalah identitas penandatangan dan
  disertakan di repositori ini atas permintaan pemilik aplikasi. Jangan jadikan
  repositori publik atau bagikan file tersebut; siapa pun yang memilikinya
  dapat menandatangani update atas nama aplikasi ini.
- Aplikasi memerlukan koneksi internet (Tailwind CDN, Google Fonts, Gemini/xAI,
  dan Firebase).
- Firebase Analytics dikonfigurasi dari `app/google-services.json` (project
  `cineprompt-8a29c`, package `com.altomedia.cineprompt`) melalui plugin
  `com.google.gms.google-services` 4.6.0 dan Firebase BOM 35.2.0.
- Login Google di aplikasi Android memakai Credential Manager native dengan
  web client ID dari `google-services.json`. ID token diteruskan ke Firebase
  JS Auth melalui `signInWithCredential`. Bila muncul error developer, daftarkan
  SHA-1 sertifikat rilis di Firebase Console agar Android OAuth client dibuat.
- Di browser, login Google memakai `signInWithPopup`. Di aplikasi Android,
  tombol login diarahkan ke Credential Manager native; fallback popup hanya
  dipakai bila bridge native tidak tersedia.
- Render gambar memakai model Gemini image terbaru (`gemini-3.1-flash-image`,
  dengan fallback `gemini-3-pro-image`, `gemini-3.1-flash-lite-image`, dan
  `gemini-2.5-flash-image`). Isi Gemini API Key lewat ikon gembok di header;
  tanpa key, tombol render menampilkan pesan bahwa API Key belum diisi.
- Bila memakai Grok, render gambar memakai `grok-imagine-image-2.0`.
- Generator naskah memakai Gemini `gemini-3.6-flash` (fallback
  `gemini-3.5-flash-lite`) atau Grok `grok-4.7`, sesuai pilihan mesin. Alur
  kerjanya menyusun Master Production Bible lebih dulu, lalu menulis scene per
  batch dengan konteks dua scene sebelumnya agar alur, kostum, lokasi, dan
  properti berkesinambungan.
- Jika provider Grok dipilih, model naskah memakai `grok-4.7` dengan pilihan
  `grok-4.6` atau `grok-4.5`.
