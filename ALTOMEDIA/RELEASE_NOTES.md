# Release Notes — ALTOPRO 1.0.26 (27)

## Ringkasan

Perbaikan login Google setelah rotasi upload key. Build 1.0.26 mendaftarkan SHA-1 sertifikat release baru di konfigurasi Firebase sehingga Credential Manager dapat menemukan akun Google yang valid.

## Perubahan

- **Login Google:** `google-services.json` diperbarui dengan SHA-1 release `57:6A:EB:28:2A:E5:45:7C:20:4F:33:37:34:B4:44:12:71:6E:59:CF`.
- **OAuth client:** client Android baru `995619597884-cmfh2on9dq2jnf2ff21ep8vsb4uabhvt` terdaftar untuk package `com.altomedia.cineprompt`.
- **Iklan AdMob:** banner native di bawah WebView dan rewarded ad pada tombol HASILKAN NASKAH tetap aktif. Generate tetap berjalan jika iklan gagal, timeout, atau ditutup.
- **Privasi:** kebijakan privasi dan data safety mencakup Google AdMob/Advertising ID.
- **Dokumentasi:** README, panduan upload, store listing, audit report, dan paket rilis diperbarui.
- **Versi:** 1.0.26 / 27.

## Verifikasi build

- `assembleRelease`: sukses.
- `bundleRelease`: sukses.
- `lintRelease`: 0 error.
- APK: `versionCode 27`, `versionName 1.0.26`, targetSdk 36.
- APK signature: v2 valid, SHA-256 sertifikat `BF:02:4A:CE:F6:CE:E4:75:6B:BA:B8:89:E5:45:28:97:C7:1B:96:E5:7A:31:83:52:6E:E3:FF:1E:1E:BD:EF:F2`.
- AAB: signed, berisi `base/manifest`, `base/dex`, `base/assets/index.html`.

## Catatan

- SHA-1 di atas adalah upload key. Jika aplikasi dipasang lewat Play Store, daftarkan juga SHA-1 **App signing key** dari Play Console di Firebase.
- Build debug memerlukan SHA-1 debug keystore sendiri agar login Google berfungsi.
- Tidak ada `mapping.txt` karena minify/R8 tidak diaktifkan.
