# Paket Rilis Play Store — ALTOPRO 1.1.5 (39)

## Isi paket

| File | Fungsi |
| --- | --- |
| `ALTOPRO-1.1.5-39-release.aab` | **Upload utama ke Play Console** |
| `ALTOPRO-1.1.5-39-release.apk` | APK uji langsung (signed) |
| `ALTOPRO-1.1.5-39-playstore-package.zip` | Paket lengkap untuk arsip/upload manual |
| `PLAY_STORE_LISTING.md` | Metadata, data safety, content rating, blocker |
| `UPLOAD_GUIDE.md` | Langkah upload Play Console |
| `PRIVACY_POLICY.md` | Kebijakan privasi (Markdown) |
| `privacy.html` | Kebijakan privasi siap hosting |
| `delete-account.html` | Halaman penghapusan akun siap hosting |
| `RELEASE_NOTES.md` | Catatan rilis |
| `AUDIT_REPORT.md` | Temuan audit, verifikasi, dan batas pengujian |
| `graphics/` | Ikon 512 dan feature graphic 1024×500 |
| `screenshots/` | 7 screenshot ponsel 1170×2532 (5 kandidat store + 2 privasi) |
| `CHECKSUMS.sha256` | Checksum artefak dan aset |
| `arsip/` | Artefak rilis lama 1.0.32, 1.1.0, 1.1.2, 1.1.3, dan 1.1.4 untuk referensi |

## Langkah cepat

1. Baca `PLAY_STORE_LISTING.md`, terutama bagian **Blocker kebijakan**.
2. Host `privacy.html` dan `delete-account.html` di HTTPS publik.
3. Upload `ALTOPRO-1.1.5-39-release.aab` ke Internal testing.
4. Lengkapi store listing, data safety, content rating, dan app content.
5. Uji dari Play, lalu promosikan ke production.

## Jangan dibagikan

Jangan pernah memasukkan file berikut ke paket ini atau ke repo:

- `ALTOPRO-secure/ALTOPRO-upload.jks`
- `keystore.properties`
- `apikeys.properties`
- file password atau backup key

Upload key hanya untuk Play Console dan backup pribadi.
