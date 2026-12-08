# ALTOPRO

Aplikasi Android (WebView) untuk CinePrompt AI — studio pembuat naskah, visual, dan video film.

## Identitas aplikasi

| Item | Nilai |
| --- | --- |
| Nama aplikasi | **ALTOPRO** |
| Package name / applicationId | **com.altomedia.cineprompt** |
| Version name / code | 1.0.0 / 1 |
| Min SDK / Target SDK | 24 / 34 |
| Keystore | `ALTOMEDIA.jks` |
| Key alias | `kdsmedia` |
| Masa berlaku kunci | 10.000 hari |
| Subject sertifikat | `CN=ALTOMEDIA, OU=Developer, O=ALTOMEDIA, L=Karawang, ST=Jawa Barat, C=ID` |
| SHA-256 sertifikat | `4E:8B:20:85:8B:3F:35:68:93:1F:E9:8C:68:6F:C4:0E:DA:C4:94:14:AD:15:AE:96:9B:84:30:6B:C1:F7:B5:1D` |

APK release bertanda tangan dibangun secara lokal di
`dist/ALTOPRO-1.0.0-release.apk` (tidak di-commit ke repositori).

## Struktur proyek

```
app/src/main/
├── AndroidManifest.xml
├── assets/index.html              # Aplikasi web CinePrompt AI
├── java/com/altomedia/cineprompt/MainActivity.java
└── res/                           # Ikon, tema, string
```

File penandatangan (`ALTOMEDIA.jks` dan `keystore.properties`) **tidak
disertakan di repositori** karena berisi kunci privat. Simpan keduanya secara
privat di mesin build atau sebagai secret CI.

`MainActivity` memuat `assets/index.html` melalui origin virtual
`https://appassets.androidplatform.net/` (bukan `file://`), sehingga
localStorage, cookie, dan `fetch` berjalan seperti di browser. WebView juga
menangani pemilih file, unduhan `data:`/`blob:` (gambar & naskah), unduhan
`http(s)` (video) lewat DownloadManager, dan tombol back.

## Build

Prasyarat: JDK 17+ dan Android SDK dengan `platforms;android-34` serta
`build-tools;34.0.0`. Atur `sdk.dir` di `local.properties` bila lokasi SDK
berbeda.

```bash
./gradlew assembleRelease
```

Hasil build: `app/build/outputs/apk/release/ALTOPRO-1.0.0-release.apk`

Untuk build release bertanda tangan, letakkan `ALTOMEDIA.jks` di root proyek
dan buat `keystore.properties` (keduanya diabaikan oleh Git):

```properties
storeFile=ALTOMEDIA.jks
storePassword=<store password>
keyAlias=kdsmedia
keyPassword=<key password>
```

Tanpa `keystore.properties`, `assembleRelease` tetap berjalan tetapi
menghasilkan APK unsigned.

## Catatan

- `ALTOMEDIA.jks` dan `keystore.properties` adalah identitas penandatangan.
  Keduanya sengaja tidak di-commit karena repositori ini publik. Simpan secara
  privat (atau di secret CI) agar tidak ada pihak lain yang bisa menandatangani
  update atas nama aplikasi ini.
- Aplikasi memerlukan koneksi internet (Tailwind CDN, Google Fonts, Gemini/xAI,
  dan Firebase).
- Login Google memakai `signInWithPopup`, yang tidak didukung di WebView.
  Gunakan API key Gemini/xAI atau mode anonim. Login Google memerlukan alur
  OAuth khusus (Custom Tabs + deep link) bila dibutuhkan.
