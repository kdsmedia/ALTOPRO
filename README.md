# ALTOPRO

Aplikasi Android (WebView) untuk CinePrompt AI — studio pembuat naskah, visual, dan video film.

## Identitas aplikasi

| Item | Nilai |
| --- | --- |
| Nama aplikasi | **ALTOPRO** |
| Package name / applicationId | **com.altomedia.cineprompt** |
| Version name / code | 1.1.5 / 39 |
| Min SDK / Target SDK | 24 / 36 |
| Keystore | `ALTOPRO-upload.jks` (disimpan di luar repo) |
| Key alias | `altopro-upload` |
| Masa berlaku kunci | 10.000 hari |
| Subject sertifikat | `CN=ALTOMEDIA, OU=Mobile, O=ALTOMEDIA, L=Jakarta, ST=DKI Jakarta, C=ID` |
| SHA-256 sertifikat | `BF:02:4A:CE:F6:CE:E4:75:6B:BA:B8:89:E5:45:28:97:C7:1B:96:E5:7A:31:83:52:6E:E3:FF:1E:1E:BD:EF:F2` |

APK release bertanda tangan: `dist/playstore/ALTOPRO-1.1.5-39-release.apk`.

Nama artefak memakai format `ALTOPRO-<versionName>-<versionCode>-release.apk`
dan `ALTOPRO-<versionName>-<versionCode>-release.aab`, sehingga nomor build
terlihat langsung dan tidak tertukar dengan arsip rilis lama.

> **Peringatan keamanan:** key lama (`ALTOMEDIA.jks`) dan password-nya pernah
> masuk ke riwayat repo publik. Key itu sudah dipensiunkan dan tidak dipakai
> untuk rilis baru. Upload key baru disimpan di luar repo, di
> `/workspace/project/ALTOPRO-secure/`, dengan permission terbatas. Jangan
> commit `keystore.properties`, `*.jks`, atau file kredensial lain.

## Perizinan

- `INTERNET` — memuat aplikasi, API Gemini/Grok, Firebase, dan aset CDN.
- `WRITE_EXTERNAL_STORAGE` (hanya Android 9 ke bawah) — menyimpan unduhan ke
  folder Downloads saat MediaStore belum tersedia. Izin diminta saat pengguna
  benar-benar menyimpan file. Manifest gabungan juga memuat
  `READ_EXTERNAL_STORAGE` dengan `maxSdkVersion=28` untuk perangkat lama.
- `POST_NOTIFICATIONS` (Android 13+) — notifikasi progres dan hasil generate
  latar belakang. Izin diminta saat aplikasi dibuka.
- `FOREGROUND_SERVICE`, `FOREGROUND_SERVICE_DATA_SYNC`, dan `WAKE_LOCK` —
  menjaga proses generate tetap berjalan saat aplikasi di latar belakang.
- Tidak ada izin baca media modern. Pemilih file memakai sistem
  `ACTION_GET_CONTENT`, sehingga akses foto diberikan per file oleh pengguna.
- Google AdMob dapat menambahkan `ACCESS_NETWORK_STATE` dan `AD_ID` lewat
  manifest merger untuk penayangan dan pengukuran iklan.

## Iklan (Google AdMob)

- **App ID:** `ca-app-pub-6881903056221433~7371285481`
- **Banner:** `ca-app-pub-6881903056221433/3641417320`, native `AdView` di bawah
  WebView. Banner disembunyikan otomatis jika gagal dimuat, sehingga tidak
  menyisakan ruang kosong.
- **Rewarded:** `ca-app-pub-6881903056221433/2913165729`, diminta saat tombol
  **HASILKAN NASKAH** ditekan. Generate tetap berjalan normal jika iklan gagal,
  timeout, atau ditutup.
- Build debug memakai unit tes Google; build release memakai unit produksi.
- Play Console **Data safety** harus mendeklarasikan Advertising ID/device ID
  dan data penggunaan yang diproses AdMob.

## Paket API Key & Pengaturan Mesin

- API key **Gemini** dan **Grok (xAI)** sepenuhnya dikelola Admin sesuai paket
  yang dibeli pengguna. Halaman pengguna tidak memiliki tombol, form, atau modal
  pengaturan API key/mesin AI.
- Pengguna tidak dapat memilih provider atau model. Aplikasi memakai mesin
  default dan fallback otomatis; perubahan mesin hanya tersedia untuk Admin.
- Admin mencari pengguna lewat **email atau UID** di tab **Cari Pengguna**.
  Hasil pencarian menampilkan akun dan tombol **APIKEY**.
- Tombol **APIKEY** membuka form isian API key, durasi paket, dan opsi aktif.
  Setelah **SIMPAN**, pengguna dapat generate gambar dan video sampai masa
  aktif berakhir. Durasi dihitung dari waktu simpan, atau ditambahkan ke sisa
  masa aktif bila opsi perpanjangan dicentang.
- Hitungan mundur berjalan otomatis; saat habis, API key tidak dipakai dan
  pengguna diminta memperpanjang paket melalui Admin.
- Mesin **Naskah**, **Gambar**, dan **Video** memakai konfigurasi default
  aplikasi; pengguna tidak dapat mengubahnya.
- Tab **Pengaturan AI** di Admin Panel menyimpan **API key Gemini default**
  untuk generate naskah dan chat ALTO. Key disimpan di Firestore
  (`artifacts/{appId}/config/defaultApiKeys`) dan hanya dapat ditulis Admin; pengguna yang
  login membacanya untuk memanggil Gemini.
- API key default dari Admin Panel menggantikan key bawaan build. Jika key
  panel dihapus, aplikasi kembali memakai key bawaan build bila tersedia.
- Key default dapat dibaca pengguna yang login karena dipakai di WebView;
  gunakan key dengan kuota terbatas, pantau pemakaian, dan rotasi bila perlu.
- Naskah Gemini memakai `gemini-3.8-flash` (cadangan: `gemini-3.6-flash`, `gemini-2.5-flash`, `gemini-3.5-flash-lite`) dan key naskah bawaan bila paket tidak menyertakan key Gemini; naskah Grok memakai `grok-4.7`.
- Gambar Gemini memakai `gemini-3-pro-image` (cadangan: `gemini-3.1-flash-image`, `gemini-nano-banana-2.1`, `gemini-3.1-flash-lite-image`, `gemini-2.5-flash-image`); gambar Grok memakai `grok-imagine-image-2.0` dengan kualitas default **Detail** (`2k` + `medium`); Admin dapat memilih **Standar** (`1k` + `low`) atau **Seimbang** (`1k` + `medium`). Prompt gambar mendahulukan subjek sebelum aturan kontinuitas.
- Video Gemini memakai `gemini-omni-1.2-flash`; video Grok memakai `grok-imagine-video-1.5` dengan mode image-to-video, reference-to-video, audio native, progress persentase dari API, deteksi `respect_moderation`, dan polling maksimal 10 menit.
- Akurasi naskah: sinopsis asli dikirim ulang ke setiap batch; setiap episode memiliki 4–6 beat wajib; batch dibatasi 15 scene; setiap scene wajib mengisi `storyBeatId`, `plotPurpose`, dan `dialogueIntent`.
- Audit naskah: setelah semua scene dibuat, script editor AI memeriksa kecocokan dengan sinopsis/beat, kesinambungan aksi, dan kesinambungan dialog; scene yang bermasalah direvisi sebelum validasi akhir.
- Dialog wajib memakai bahasa percakapan sehari-hari, bukan bahasa buku/pidato/formal. Setiap karakter memiliki `voice` yang konsisten.
- Kunci kontinuitas: `characterLock` mengunci wajah/rambut, kostum, dan suara; `propLock` mengunci bentuk/warna/posisi properti sekitar dan yang dipegang; `locationLock` mengunci arsitektur lokasi. `locationChanged` hanya true jika cerita benar-benar pindah lokasi.
- Dialog disimpan sebagai `dialogueLines` (`speaker`, `line`, `expression`, `bodyLanguage`); validator menolak pembicara yang tidak ada di `charactersPresent` agar dialog tidak tertukar.
- Ekspresi pemeran: setiap baris dialog wajib punya `expression` dan `bodyLanguage` yang cocok dengan isi kalimat serta aksi. `performanceDirection` menjelaskan busur ekspresi 10 detik; prompt gambar dan video mengirim arahan ini agar mimik, tatapan, napas, dan gestur mengikuti adegan.
- Timeline video: dialog dibagi ke jendela waktu 10 detik berdasarkan panjang kalimat; prompt video memuat urutan aksi, ekspresi, dan dialog per detik agar model tidak menebak urutan adegan.
- Validasi video: durasi dan resolusi hasil render diperiksa; frame sampel dianalisis untuk menolak video gelap atau beku, lalu aplikasi mencoba ulang dengan prompt ringkas sebelum pindah provider.
- Frame referensi otomatis: jika video dirender tanpa gambar scene, aplikasi membuat gambar scene lebih dulu agar wajah, kostum, dan ekspresi punya acuan visual.
- First-frame lock dan gerakan kamera: prompt mengunci frame pembuka ke gambar referensi dan menurunkan gerakan kamera dari tipe shot agar hasil tidak liar.
- Prompt gambar dan video ikut mengirim ketiga lock tersebut, ditambah arahan ekspresi per dialog; audit episode memeriksa pelanggaran lock dan ekspresi sebelum validasi akhir.
- Validasi ketat memeriksa urutan scene, cakupan beat, lokasi, pemeran, waktu, dialog formal, dan aksi/dialog duplikat. Generate berhenti dengan pesan jelas bila hasil AI tidak lolos validasi atau masih memakai fallback.
- Gambar Grok memakai referensi karakter/lokasi dan `images/edits`; setiap referensi diberi label dan prompt multi-gambar memakai tag `<IMAGE_0>`, `<IMAGE_1>`, dst. sesuai urutan `images`. Video Grok memakai frame gambar scene sebagai `image` (image-to-video) plus `reference_images` karakter/lokasi (reference-to-video) dengan tag `<IMAGE_n>` di prompt.
- Input Grok memakai data URI base64 yang didukung dokumentasi, sehingga tidak perlu mengunggah ulang file ke Files API. Audio video memakai `generate_audio: true` agar dialog dan ambience tetap dihasilkan model.
- Jika API menolak parameter opsional `quality`/`resolution` atau `generate_audio`, aplikasi mencoba ulang tanpa parameter tersebut agar render tidak gagal total. Progress video dari polling ditampilkan di kartu scene, dan respons `respect_moderation: false` langsung menghasilkan pesan moderasi yang jelas.
- Download gambar/video memakai native bridge: `data:`/`blob:` diubah menjadi byte lalu disimpan ke MediaStore/Downloads lewat background executor, dengan fallback ke folder aplikasi bila MediaStore gagal.
- API key pengguna dan key default Gemini dibaca dari Firestore saat login dan tidak ditulis ke localStorage. API key hanya dapat diubah Admin.

## Key Naskah Bawaan

- Key Gemini untuk fitur naskah ditanam saat build dari `apikeys.properties`
  di root proyek. File itu **tidak di-commit** ke repositori.
- Key tidak ditampilkan di UI dan tidak ditulis ke `assets/index.html`.
  `MainActivity` menyuntikkannya ke WebView saat halaman dimuat, lalu elemen
  script-nya dihapus.
- Key bawaan dipakai untuk **Naskah Gemini** dan **Chat ALTO**, termasuk saat
  paket API key pengguna sudah habis. Gambar dan Video memerlukan paket API key
  yang dikelola Admin.
- Admin dapat mengganti key bawaan tanpa build ulang lewat **Admin Panel →
  Pengaturan AI**. Key dari panel disimpan di Firestore dan dipakai lebih dulu;
  key build menjadi cadangan.
- Untuk build ulang, buat `apikeys.properties`:

  ```properties
  defaultScriptApiKey=<key>
  ```

- Peringatan: key di dalam APK dapat diekstrak. Gunakan key terbatas, pantau
  kuota, dan rotasi bila perlu.

## Tentang & Bantuan

- Bagian **Tentang & Bantuan** berada di blok ketiga modal Profil pengguna.
- Berisi **Tentang Aplikasi**, **Kebijakan Privasi**, **Disclaimer**,
  **Beri Rating**, dan **Kontak Admin via WhatsApp**.
- **Kebijakan Privasi** menyediakan **Hapus Akun & Data** untuk menghapus
  proyek cloud, data lokal, riwayat chat, pengaturan, dan akun Firebase.
- **Disclaimer** menyediakan **Laporkan Konten AI** untuk melaporkan konten
  yang tidak pantas.
- Tentang, Privasi, dan Disclaimer dibuka dalam modal informasi dengan gaya yang
  sama seperti modal pengaturan.
- Beri Rating membuka Google Play untuk paket `com.altomedia.cineprompt`.
- Kontak Admin memakai nomor WhatsApp order yang sama; nomor tidak ditampilkan.
- Versi aplikasi di modal Tentang dibaca dari konfigurasi native.
- Header memiliki tombol **Profil** yang selalu terlihat dan membuka modal profil
  pengguna. Profil berisi tiga blok: **Data Profil**, **Daftar Harga Paket**, dan
  **Tentang & Bantuan**.
- Foto profil di header dan modal profil mengikuti foto Akun Google yang sedang
  login. Jika akun tidak punya foto atau gambar gagal dimuat, tampil inisial nama.
- Halaman profil dibuka **fullscreen** dan kontennya dapat digulir, sehingga semua
  blok terlihat nyaman di layar ponsel.
- Blok **Daftar Harga Paket** dan tombol pembelian/perpanjangan hanya tampil di
  profil pengguna. Profil admin tidak menampilkan fitur beli API key.
- Pengguna tidak memiliki input API key manual dan tidak dapat membuka
  pengaturan mesin AI. API key dan mesin hanya diatur Admin dari Admin Panel.

## Chat ALTO

- Tombol melayang di kanan bawah membuka chat ALTO **fullscreen**. Tombol tutup
  atau Escape menutup chat.
- Panel chat memberi jarak di atas navigation bar Android; kolom input tidak
  terpotong tombol navigasi bawaan HP.
- Ikon chat melayang bersih: tanpa background/blok dan tanpa teks "AI".
- Panel chat memakai permukaan lebih terang dengan border amber, berbeda dari
  background aplikasi agar tidak terlihat menyatu.
- ALTO memakai key Gemini bawaan yang sama dengan key naskah. Chat ALTO dan
  generate naskah tetap bisa dipakai meskipun paket API key pengguna sudah habis;
  paket hanya diperlukan untuk gambar dan video.
- ALTO bisa memandu pembuatan film baru lewat empat pertanyaan: jenis film,
  alur cerita, jumlah dan nama pemeran, lalu detail alur. Setelah jawaban cukup,
  ALTO menyusun sinopsis dan menampilkannya sebagai kartu bacaan di chat,
  lengkap dengan tombol **JADIKAN SINOPSIS**.
- ALTO tidak menjalankan generator naskah. Naskah hanya dibuat saat pengguna
  mengklik tombol **HASILKAN NASKAH** di beranda agar rewarded ad pada tombol
  tersebut tetap diputar.
- Tombol **JADIKAN SINOPSIS** mengisi kolom **Ide Cerita / Sinopsis** di beranda
  tanpa copy-paste, menutup chat, lalu menggulir ke kolom tersebut.
- Di Android 13+, izin notifikasi diminta lewat dialog sistem saat pertama
  membuka aplikasi. Notification channel dibuat saat startup, dan tombol
  **Pengaturan Notifikasi** tersedia di Profil jika izin pernah ditolak.
- Tombol **Pesan via WhatsApp** membuka chat WhatsApp langsung ke nomor order
  dengan detail paket sudah terisi. Nomor tidak ditampilkan di antarmuka.
- ALTO bisa mengobrol, memberi saran, menganalisis lampiran, dan menjalankan
  perintah aplikasi.
- Perintah yang didukung: mengubah ide cerita, genre, negara, bahasa, durasi,
  aspect ratio, gaya visual, dan sinematografi; render gambar/video scene;
  membuka proyek tersimpan; menggulir ke bagian form; mengisi contoh cerita;
  dan menghapus chat. ALTO tidak dapat mengubah mesin AI atau API key karena
  pengaturan tersebut khusus Admin. Generate naskah tidak termasuk karena hanya
  bisa lewat tombol manual.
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

- Key Gemini bawaan hanya dipakai untuk **Naskah Gemini** dan **Chat ALTO**,
  termasuk saat paket API key habis.
- Gambar dan Video Gemini memerlukan paket API key Gemini yang dikelola Admin.
- Gambar dan Video Grok memerlukan paket API key Grok yang dikelola Admin.
- Jika paket API key belum aktif, kotak render gambar/video menampilkan pesan
  paket belum aktif dan tombol **Hubungi Admin**.
- Naskah Gemini tetap bisa di-generate karena memakai key bawaan.

## Struktur proyek

```
app/src/main/
├── AndroidManifest.xml
├── assets/index.html              # Aplikasi web CinePrompt AI
├── java/com/altomedia/cineprompt/MainActivity.java
└── res/                           # Ikon, tema, string
app/google-services.json           # Konfigurasi Firebase Auth/Firestore
apikeys.properties                 # Key naskah bawaan (lokal, tidak di-commit)
keystore.properties                # Kredensial signing (lokal, tidak di-commit)
../ALTOPRO-secure/                 # Upload key baru (di luar repo)
dist/playstore/ALTOPRO-1.1.5-39-release.apk # Hasil build lokal (tidak di-commit)
dist/playstore/                    # Paket rilis Play Store (tidak di-commit)
ALTOMEDIA/                         # Salinan paket rilis yang di-commit ke repo
```

Paket rilis untuk Play Store ada di `ALTOMEDIA/`: AAB, APK uji, dokumen
kebijakan, metadata listing, screenshot, grafik, dan ZIP paket lengkap.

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

Hasil build: `app/build/outputs/apk/release/ALTOPRO-1.1.5-39-release.apk`

`apikeys.properties` bersifat opsional. Tanpa file itu, build tetap berjalan
tetapi key bawaan untuk naskah dan chat ALTO kosong. Pengguna tidak mengisi key
secara manual; paket API key untuk gambar/video dikelola Admin.

Konfigurasi signing dibaca dari `keystore.properties` lokal yang tidak
di-commit. Contoh tersedia di `keystore.properties.example`:

```properties
storeFile=../ALTOPRO-secure/ALTOPRO-upload.jks
storePassword=<password aman>
keyAlias=altopro-upload
keyPassword=<password aman>
```

## Catatan

- Upload key baru dan `keystore.properties` berada di luar repo. Backup
  keduanya di tempat aman; tanpa key itu update Play Store tidak bisa
  ditandatangani. Jangan commit atau membagikannya.
- Aplikasi memerlukan koneksi internet (Tailwind CDN, Google Fonts, Gemini/xAI,
  dan Firebase).
- Firebase Auth/Firestore dikonfigurasi dari `app/google-services.json`
  (project `cineprompt-8a29c`, package `com.altomedia.cineprompt`) melalui
  plugin `com.google.gms.google-services` 4.6.0. Firebase Analytics native
  tidak dipakai. Advertising ID/AD_ID sekarang hanya dipakai Google AdMob untuk
  penayangan dan pengukuran iklan.
- Login Google di aplikasi Android memakai Credential Manager native dengan
  web client ID dari `google-services.json`. ID token diteruskan ke Firebase
  JS Auth melalui `signInWithCredential`. SHA-1 upload key rilis saat ini
  `57:6A:EB:28:2A:E5:45:7C:20:4F:33:37:34:B4:44:12:71:6E:59:CF`; daftarkan
  juga SHA-1 Play App Signing bila aplikasi dipasang dari Play Store. Daftar
  SHA-1 yang berlaku dikelola di Firebase Console; `google-services.json`
  tidak harus memuat semua SHA-1 yang terdaftar.
- Di browser, login Google memakai `signInWithPopup`. Di aplikasi Android,
  tombol login diarahkan ke Credential Manager native; fallback popup hanya
  dipakai bila bridge native tidak tersedia.

## Admin Panel

- Login dengan akun Google **`appsidhanie@gmail.com`** otomatis membuka
  **Admin Panel** setelah autentikasi berhasil.
- Admin dapat menekan **Mode Pengguna** untuk menutup panel dan memakai
  aplikasi seperti pengguna biasa, termasuk generate naskah, gambar, dan video.
  Tombol perisai di header membuka panel kembali.
- Panel menampilkan ringkasan pengguna, proyek, jumlah scene, aktivitas tujuh
  hari terakhir, daftar pengguna, semua proyek cloud, detail scene, dan log
  tindakan admin.
- Tab **Cari Pengguna** mencari akun berdasarkan email atau UID. Jika akun
  ditemukan, kartu akun tampil dengan tombol **APIKEY**.
- Tombol **APIKEY** membuka form API key Gemini/Grok, durasi paket dalam hari,
  opsi aktif untuk gambar & video, dan tombol **SIMPAN**. Setelah disimpan,
  masa aktif pengguna mengikuti durasi tersebut.
- Tab **Pengaturan AI** menyimpan API key Gemini default untuk generate naskah
  dan chat ALTO. Status menampilkan key yang aktif dalam bentuk tersamarkan,
  waktu pembaruan, dan admin yang terakhir mengubah. Tombol **Hapus Key
  Default** mengembalikan aplikasi ke key bawaan build.
- Key default disimpan di `artifacts/{appId}/config/defaultApiKeys`; `firestore.rules`
  mengizinkan pengguna login membaca key tersebut dan hanya Admin yang dapat
  menulis.
- Admin dapat menghapus proyek cloud atau seluruh data Firestore pengguna.
  Akun Google pengguna tidak dihapus.
- Pengecekan email di JavaScript hanya untuk tampilan. Akses data tetap
  ditegakkan oleh `firestore.rules`; tanpa aturan itu, admin tidak bisa membaca
  proyek pengguna lain.
- Terapkan aturan dari root repo:

  ```bash
  firebase deploy --only firestore:rules
  ```

- Di versi web single HTML, isi `window.CINEPROMPT_FIREBASE_CONFIG` dengan
  konfigurasi Firebase project `cineprompt-8a29c` agar login Google dan Admin
  Panel aktif.
- Email admin dapat diubah lewat `window.CINEPROMPT_ADMIN_EMAILS`, tetapi
  `firestore.rules` juga harus diperbarui agar cocok.
- Render gambar memakai model Gemini image terbaru (`gemini-3.1-flash-image`,
  dengan fallback `gemini-3-pro-image`, `gemini-3.1-flash-lite-image`, dan
  `gemini-2.5-flash-image`). API key dan mesin dikelola Admin; pengguna hanya
  melihat harga paket di blok **Daftar Harga Paket**.
- Bila memakai Grok, render gambar memakai `grok-imagine-image-2.0`.
- Generator naskah memakai Gemini `gemini-3.6-flash` (fallback
  `gemini-3.5-flash-lite`) atau Grok `grok-4.7`, sesuai konfigurasi mesin Admin. Alur
  kerjanya menyusun Master Production Bible lebih dulu, lalu menulis scene per
  batch dengan konteks dua scene sebelumnya agar alur, kostum, lokasi, dan
  properti berkesinambungan.
- Jika konfigurasi Admin memakai Grok, model naskah memakai `grok-4.7` dengan
  pilihan `grok-4.6` atau `grok-4.5`.
