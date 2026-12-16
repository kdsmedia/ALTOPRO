# Panduan Upload ke Play Console — ALTOPRO 1.1.5

## 1. Siapkan akun dan aplikasi

1. Buka [Play Console](https://play.google.com/console).
2. Buat aplikasi baru:
   - Nama: `ALTOPRO — CinePrompt AI`
   - Bahasa default: Indonesia
   - Jenis: Aplikasi
   - Gratis
3. Isi deklarasi yang diminta.

## 2. Siapkan signing

Upload key baru ada di:

```text
/workspace/project/ALTOPRO-secure/ALTOPRO-upload.jks
alias: altopro-upload
```

Jangan menyalin file ini ke repo, ZIP, atau chat. Simpan backup di dua tempat aman.

Fingerprint SHA-256 upload key:

```text
BF:02:4A:CE:F6:CE:E4:75:6B:BA:B8:89:E5:45:28:97:C7:1B:96:E5:7A:31:83:52:6E:E3:FF:1E:1E:BD:EF:F2
```

Jika Play Console sudah memiliki upload key lama, gunakan menu **App signing** untuk mengganti upload key. Key lama (`ALTOMEDIA.jks`) pernah ada di repo publik dan harus dianggap compromised.

## 3. Build ulang (opsional)

Dari root repo:

```bash
export JAVA_HOME=/usr/lib/jvm/java-21-openjdk-amd64
./gradlew clean assembleRelease bundleRelease
```

Hasil:

```text
app/build/outputs/bundle/release/ALTOPRO-1.1.5-39-release.aab
app/build/outputs/apk/release/ALTOPRO-1.1.5-39-release.apk
```

`keystore.properties` harus ada di root repo dan tidak boleh di-commit. Contoh ada di `keystore.properties.example`.

## 4. Upload AAB

1. Play Console → **Testing** → **Internal testing** → **Create new release**.
2. Upload `ALTOPRO-1.1.5-39-release.aab`.
3. Isi release notes dari `RELEASE_NOTES.md`.
4. Tambahkan tester, lalu roll out.
5. Instal dari Play dan uji:
   - buka aplikasi tanpa login;
   - login admin, buka **Admin Panel → Pengaturan AI**, simpan API key Gemini default;
   - login pengguna biasa dan pastikan tidak ada input API key atau pengaturan mesin;
   - buat proyek, simpan, buka kembali;
   - login Google dan sinkronkan proyek;
   - unduh naskah/gambar/video;
   - buka Kebijakan Privasi → Hapus Akun & Data;
   - buka Disclaimer → Laporkan Konten AI;
   - pastikan banner AdMob tampil di bawah konten tanpa menutup tombol;
   - tekan **HASILKAN NASKAH** untuk menguji rewarded ad;
   - matikan jaringan saat menekan generate untuk memastikan proses tetap berjalan saat iklan tidak tersedia.

## 5. Lengkapi store listing

Gunakan `PLAY_STORE_LISTING.md`. Upload:

- `graphics/icon-512.png`
- `graphics/feature-graphic-1024x500.png`
- minimal 2 screenshot dari `screenshots/` (disarankan 5)

## 6. App content

Isi:

- Privacy policy URL (host `privacy.html`)
- Ads: No
- App access: no restricted access
- Content rating questionnaire
- Target audience: 13+
- Data safety
- AI-generated content declaration
- Account deletion URL (host `delete-account.html`)
- Government/health/financial/news: No

## 7. Review kebijakan pembelian

Sebelum submit, baca blocker di `PLAY_STORE_LISTING.md`. Penjualan paket API key lewat WhatsApp adalah barang digital dan berisiko melanggar kebijakan Google Play Payments. Jangan submit tanpa keputusan sadar.

## 8. Production

Setelah internal testing lolos:

1. Promosikan rilis ke Closed/Open testing bila perlu.
2. Siapkan listing production.
3. Submit for review.
4. Pantau email Play Console dan pre-launch report.

## 9. Jika update berikutnya

- Naikkan `versionCode` (wajib) dan `versionName`.
- Build ulang dengan upload key yang sama.
- Upload AAB baru.
- Jangan mengganti upload key tanpa prosedur Play App Signing.
