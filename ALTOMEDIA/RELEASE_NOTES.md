# Release Notes — ALTOPRO 1.1.5 (39)

## Ringkasan

Rilis ini menambahkan wawancara film interaktif di chat ALTO: ALTO menanyakan jenis film, alur cerita, jumlah dan nama pemeran, serta detail alur, lalu menyusun sinopsis. Sinopsis tampil sebagai kartu bacaan di chat; tombol **JADIKAN SINOPSIS** baru mengisi kolom Ide Cerita / Sinopsis setelah pengguna membacanya. ALTO tidak menjalankan generator naskah; naskah hanya dibuat lewat tombol **HASILKAN NASKAH** agar rewarded ad tetap diputar. Generate naskah dan chat ALTO tetap memakai API key Gemini default meskipun paket API key pengguna sudah habis; Admin kini dapat mengganti key default tersebut dari **Admin Panel → Pengaturan AI**. Rilis ini juga memperbaiki alur izin notifikasi dan akses ke halaman pengaturan notifikasi, serta merapikan profil pengguna menjadi tiga blok tanpa input API key manual.

## Perbaikan Sesi & Generate

- Logout membersihkan seluruh data sesi: proyek lokal, preferensi, riwayat chat, hasil generate, state admin, `localStorage`, dan `sessionStorage`.
- Logout menghentikan foreground service, progres notifikasi, dan wake lock; listener Firestore dilepas sebelum halaman dimuat ulang ke keadaan bersih.
- Generate naskah memakai fallback `gemini-2.5-flash`, `gemini-3.1-flash-lite`, dan `gemini-3.5-flash-lite` saat model utama penuh atau tidak tersedia.
- `storyBeatId` dari episode lain dinormalisasi dan beat yang belum tercakup dipetakan ulang, sehingga satu kesalahan beat tidak lagi menggagalkan seluruh naskah.
- Fallback batch sekarang memakai dialog dan aksi unik per scene; catatan validasi ditampilkan sebagai peringatan, bukan kegagalan total.
- Error generate dicatat ke console dan pesan kuota AI ditampilkan lebih jelas.

## Promo Paket

- Popup promo tampil setiap aplikasi dibuka.
- Banner sinematik, tiga pilihan paket (7/15/30 hari), label **Paling Populer** pada paket 30 hari, tombol **AMBIL PROMO**, dan tombol **Tutup**.
- **AMBIL PROMO** membuka WhatsApp Admin dengan detail paket, harga, dan ID order.
- Seluruh teks antarmuka tidak menyebut nama penyedia atau model AI internal; pengguna hanya melihat istilah **mesin AI ALTOPRO**.

## Notifikasi Pembelian

- Notifikasi pembelian dan klaim promo muncul otomatis setiap 3 menit di blok bawah header.
- Tersedia 50 akun contoh unik dengan paket 7, 15, atau 30 hari agar tampilan lebih natural.
- Teks notifikasi memakai format **Telah membeli paket** atau **Telah KLAIM PROMO**.
- Setiap notifikasi diiringi bunyi bip-bip dan dapat ditutup manual.

## Profil & Navigasi

- Tombol **Profil** selalu terlihat di header dan membuka modal profil pengguna.
- Seluruh garis scrollbar di semua halaman disembunyikan agar tampilan lebih bersih, tanpa menghilangkan fungsi gulir.
- Tombol tutup di bagian bawah halaman profil dan modal admin dihapus; penutupan memakai tombol **X** di atas.
- Panel admin memiliki tombol **X** di header untuk menutup panel tanpa mengubah mode pengguna.
- Modal profil berisi tiga blok: **Data Profil**, **Daftar Harga Paket**, dan **Tentang & Bantuan**.
- Foto profil di header dan modal mengikuti foto Akun Google. Jika tidak ada foto atau gagal dimuat, tampil inisial nama.
- Halaman profil tampil fullscreen dengan konten yang bisa digulir.
- Tidak ada input API key manual dan tidak ada pengaturan mesin AI untuk pengguna. API key dan mesin hanya diatur Admin dari Admin Panel.
- Daftar harga paket tampil langsung di profil pengguna; pengguna menghubungi Admin untuk aktivasi atau perpanjangan.
- Profil admin tidak menampilkan blok pembelian atau perpanjangan API key; fitur tersebut hanya untuk pengguna.
- Tombol **Pengaturan Notifikasi** tersedia di blok Data Profil.

## Izin & Notifikasi

- Izin `POST_NOTIFICATIONS` diminta lewat dialog sistem saat pertama membuka aplikasi di Android 13+.
- Notification channel dibuat saat aplikasi dibuka, bukan hanya saat generate latar belakang, sehingga halaman pengaturan notifikasi tersedia lebih awal.
- Jika izin pernah ditolak, aplikasi menampilkan alasan singkat sebelum meminta ulang.
- Tombol **Pengaturan Notifikasi** tersedia di Profil dan membuka halaman notifikasi aplikasi; jika halaman tersebut tidak tersedia, aplikasi membuka App Info sebagai cadangan.
- Status izin ditampilkan pada tombol: **Aktifkan Izin Notifikasi** atau **Notifikasi Aktif — Buka Pengaturan**.

## Chat ALTO & Sinopsis

- Tombol chat ALTO memakai ikon kepala robot dengan animasi bounce dan ring pulse.
- Balon sapaan **Hai, ALTO disini siap bantu kamu** tampil setelah promo ditutup, bisa ditutup manual, dan muncul lagi saat tombol chat di-hover.
- Ikon kepala robot juga dipakai di header panel chat ALTO, avatar balasan, dan indikator ALTO mengetik.
- Balasan ALTO memakai streaming dan model cepat, sehingga teks mulai muncul tanpa menunggu jawaban selesai.
- Pertanyaan umum tentang paket, bantuan, sapaan, dan ucapan terima kasih dijawab langsung tanpa menunggu mesin AI.
- ALTO sesekali menawarkan paket **ALTOPRO Premium** dengan kartu harga dan tombol **Lihat Paket** serta **Chat Admin**.
- Jika ALTO tidak bisa menyelesaikan masalah, chat menampilkan kartu **Butuh bantuan Admin?** dengan tombol **Chat WhatsApp Admin**.
- Tombol **WhatsApp Admin** juga tersedia di header chat ALTO agar pengguna bisa langsung menghubungi Admin.
- ALTO memandu wawancara empat pertanyaan untuk film baru.
- Setelah jawaban cukup, ALTO menyusun sinopsis dan menampilkannya sebagai kartu bacaan di chat.
- Pengguna dapat membaca sinopsis lengkap sebelum menekan tombol **JADIKAN SINOPSIS**.
- Tombol tersebut mengisi kolom Ide Cerita / Sinopsis, menutup chat, dan menggulir ke form.
- ALTO tidak menjalankan generator naskah dari chat. Generate naskah hanya dilakukan saat pengguna mengklik tombol **HASILKAN NASKAH**, sehingga rewarded ad pada tombol tetap diputar.
- Chat ALTO dan generate naskah tidak diblokir saat paket API key habis; keduanya memakai key Gemini default.
- Paket API key tetap diperlukan untuk generate gambar dan video.

## Paket API Key & Profil

- Input API key manual di halaman utama dan profil pengguna sudah dihapus. Pengguna tidak dapat mengisi atau mengganti API key sendiri.
- Admin mencari pengguna berdasarkan **email atau UID** di tab **Cari Pengguna**. Akun yang ditemukan tampil dengan tombol **APIKEY**.
- Tombol **APIKEY** membuka form API key Gemini/Grok, durasi paket, dan opsi aktif. Setelah **SIMPAN**, pengguna dapat generate gambar dan video sesuai masa aktif.
- Hitungan mundur berjalan otomatis; API key berhenti dipakai saat paket kedaluwarsa dan pengguna diarahkan menghubungi Admin untuk perpanjangan.
- Profil pengguna menampilkan data akun, status paket, daftar harga, dan bantuan; tombol **Logout** tetap tersedia.
- Aturan Firestore baru: pengguna hanya dapat membaca `private/apiKeys` dan `config/defaultApiKeys`; penulisan hanya admin.

## Admin Panel

- Tampilan Admin Panel dirombak lebih modern: header glass, aksen amber, dan latar gradien halus.
- Menu admin memakai sidebar vertikal di desktop dan grid lima tombol rapi di layar kecil.
- Tombol aksi header diringkas dan ditata ulang: **Muat Ulang**, **Mode Pengguna**, **Profil Admin**, **Logout**, dan **X**.
- Kartu statistik memakai ikon berwarna, kartu konten seragam, dan kolom pencarian yang lebih jelas.
- Login Google dengan **`appsidhanie@gmail.com`** otomatis membuka Admin Panel.
- Admin dapat beralih ke **Mode Pengguna** untuk tetap menghasilkan naskah,
  gambar, dan video seperti pengguna biasa.
- Panel menampilkan statistik pengguna, proyek, scene, aktivitas tujuh hari,
  daftar pengguna, semua proyek cloud, detail scene, dan log admin.
- Tab **Pengaturan AI** menyimpan API key Gemini default untuk generate naskah
  dan chat ALTO. Key ditampilkan tersamarkan, disimpan di Firestore, dan hanya
  dapat ditulis Admin. Tombol **Hapus Key Default** mengembalikan aplikasi ke
  key bawaan build.
- Admin dapat menghapus proyek cloud atau data Firestore pengguna. Akun Google
  pengguna tidak dihapus.
- Akses data ditegakkan oleh `firestore.rules`, bukan hanya pengecekan email di
  JavaScript. Terapkan aturan dengan `firebase deploy --only firestore:rules`.

## Perubahan

- **Pengaturan API key khusus Admin:** halaman pengguna tidak lagi menampilkan tombol, form, atau modal pengaturan mesin AI/API key. Pengguna hanya melihat status paket; aktivasi dan perpanjangan dilakukan Admin.
- **Key default dari Admin Panel:** Admin dapat menyimpan atau menghapus API key Gemini default untuk naskah dan chat ALTO tanpa build ulang. Key dari panel dipakai lebih dulu; key build menjadi cadangan.
- **ALTO tidak mengubah mesin:** perintah ALTO untuk memilih provider atau membuka pengaturan API key dinonaktifkan. ALTO mengarahkan pengguna ke Admin.
- **Pesan API key jelas:** jika paket belum aktif, tombol render menampilkan **Hubungi Admin**, bukan membuka pengaturan API key.
- **Frame referensi otomatis:** jika video dirender tanpa gambar scene, aplikasi membuat gambar scene lebih dulu agar wajah, kostum, properti, dan ekspresi punya acuan visual.
- **First-frame lock:** prompt mewajibkan frame pembuka sama dengan gambar referensi, lalu animasi bergerak tanpa reframing atau relighting.
- **Gerakan kamera:** push-in, dolly, tracking, atau tilt diturunkan dari tipe shot; prompt melarang whip pan, zoom pumping, dan crash zoom.
- **Timeline 10 detik:** dialog dibagi berdasarkan panjang kalimat, dengan lead-in 0,4 detik dan tail 0,4 detik. Setiap baris mendapat jendela waktu, ekspresi, body language, dan potongan aksi.
- **Prompt video terstruktur:** prompt memuat shot, scene, reference images, first-frame lock, kamera, gerakan kamera, aksi, performance, timeline dialog, audio, continuity lock, gaya sinematik, dan hard rules.
- **Grok image 2.0:** gambar memakai kualitas default **Detail** (`2k` + `medium`); Admin dapat memilih **Standar** (`1k` + `low`) atau **Seimbang** (`1k` + `medium`). Prompt gambar mendahulukan subjek dan aksi sebelum aturan kontinuitas.
- **Tag referensi gambar:** prompt multi-gambar memakai `<IMAGE_0>`, `<IMAGE_1>`, dst. sesuai urutan `images`, sehingga model mengaitkan karakter/lokasi ke referensi yang tepat.
- **Grok reference-to-video:** video memakai gambar scene sebagai `image` (image-to-video) dan referensi karakter/lokasi sebagai `reference_images` dengan tag `<IMAGE_n>`.
- **Audio native:** video Grok meminta `generate_audio: true` agar dialog dan ambience dihasilkan bersama video.
- **Progress dan moderasi:** progress persentase dari polling ditampilkan di kartu scene; `respect_moderation: false` langsung menampilkan pesan moderasi tanpa menunggu timeout.
- **Fallback parameter opsional:** bila API menolak `quality`/`resolution` atau `generate_audio`, request diulang tanpa parameter tersebut agar render tidak gagal total.
- **Polling video:** batas tunggu dinaikkan menjadi 10 menit untuk mengakomodasi render 720p yang lebih lama.
- **Batas panjang prompt:** prompt dipadatkan otomatis agar model fokus pada aksi, dialog, dan ekspresi.
- **Retry prompt ringkas:** bila render gagal atau hasil tidak valid, aplikasi mengulang dengan prompt yang lebih pendek sebelum pindah provider.
- **Quality check video:** lima frame sampel dianalisis untuk mendeteksi video gelap, beku, dan cut. Video yang gagal QC ditolak.
- **Metadata video:** durasi, resolusi, status QC, dan jumlah cut ditampilkan setelah render.
- **Tampilan timeline:** kartu scene menampilkan jendela waktu dialog dan aksi.
- **Ekspresi per dialog:** `expression` dan `bodyLanguage` tetap wajib dan masuk ke timeline.
- **Generate latar belakang:** foreground service, progres notifikasi, dan hasil sukses/gagal.
- **Versi:** 1.1.5 / 39.

## Verifikasi build

- `clean assembleRelease bundleRelease lintRelease`: sukses.
- `lintRelease`: build sukses; warning metadata Kotlin dari `play-services-ads-25.5.0` tidak memblokir.
- APK: `versionCode 39`, `versionName 1.1.5`, targetSdk 36.
- APK signature: valid, sertifikat `CN=ALTOMEDIA`.
- AAB: signed dan berisi `base/assets/index.html`.
- `web/index.html` identik byte-per-byte dengan `app/src/main/assets/index.html`.
- UI test profil: tiga blok tampil, tiga harga paket terlihat, serta tidak ada input API key atau tombol pengaturan mesin untuk pengguna.
- UI test Admin: tab **Pengaturan AI** menyimpan API key default Gemini, key langsung dipakai naskah dan chat ALTO, key tersamarkan, dan non-admin tidak dapat menyimpan.
- Puppeteer: tombol Pengaturan Notifikasi memanggil bridge native, label status berubah sesuai izin, dan tidak ada page error.

## Catatan

- Timeline adalah arahan waktu untuk model video, bukan jaminan lip-sync frame-per-frame.
- Quality check mendeteksi masalah visual umum, bukan kesesuaian semantik penuh dengan naskah.
- Audio/TTS, SFX, ambience, dan musik belum termasuk dalam build ini.
