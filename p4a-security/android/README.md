# MusiWatch Android · Praktik 4

Buka folder ini di Android Studio. Proyek memakai SDK 36 dan pustaka yang sama dengan P3. Untuk membangun dari terminal, jalankan dari direktori praktik:

```bash
bash ../p3-sync/android/gradlew -p android :app:assembleDebug :app:lintDebug
```

1. Nyalakan API dan buat sertifikat sesuai README praktik.
2. Salin **rootCA.pem** dari `deploy/certs/ca` ke emulator lalu pasang sebagai CA pengguna di Settings → Security → Encryption & credentials → Install a certificate → CA certificate. Build debug mempercayai CA pengguna. Aplikasi menghubungi `https://10.0.2.2:8443`.
3. Jalankan build debug. Masuk dengan `petugas.ib` dan kata sandi lab yang disetel saat menyiapkan PostgreSQL.

Sesi disimpan dengan AES-GCM dan Android Keystore. Room dan cursor sinkronisasi dipisahkan per ID akun. Setelah `401`, masuk kembali dengan akun yang sama untuk melanjutkan pengiriman outbox. Pengukuran P3 berada di database lama `musiwatch.db` karena skema P3 belum mengaitkan outbox dengan akun terautentikasi. Sinkronkan pengukuran P3 sebelum berpindah ke P4.
