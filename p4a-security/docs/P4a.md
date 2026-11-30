# Praktik 4a · Keamanan MusiWatch (P4.1)

Nama/NIM (kelompok P3)
- Derry Arya Saputra (09011282328036)
- Muhammad Ikhsan Revaldi (09011282328060)
- Nadila Afisa Rani (09011182227003)

Tag pengumpulan `p4a-final`.

## 1. Threat model STRIDE

| Kategori | Ancaman | Kontrol yang diterapkan |
| --- | --- | --- |
| Spoofing | Klien menyamar sebagai petugas lain di `POST /v1/sync/push`. | Server memverifikasi JWT RS256 beserta penerbit, audiens, dan waktu kedaluwarsa. Identitas untuk baris baru diambil dari klaim `sub`. |
| Tampering | Klien menunjuk ID pengukuran wilayah lain dan mengubah nilai dengan ID stasiun yang diizinkan di payload. | Push memeriksa wilayah stasiun yang diminta dan wilayah stasiun dari baris yang dikunci. Versi baris harus cocok sebelum perubahan diterima. |
| Repudiation | Pengirim menyangkal memasukkan pengukuran dan mengaku bahwa nama petugas disediakan orang lain. | Baris baru menyimpan `officer_id` dari token yang diverifikasi dan waktu pengukuran. Ini memberi atribusi pembuatan. Koreksi belum memiliki riwayat audit per perubahan. |
| Information disclosure | Petugas membaca pengukuran wilayah lain melalui pull atau `GET /v1/stations/{id}/measurements`. | Pull memfilter ID stasiun berdasarkan wilayah sebelum paginasi. Endpoint pengukuran memakai pemeriksaan wilayah objek. Semua permintaan eksternal melewati TLS. |
| Denial of service | Push sangat besar atau pull berulang menghabiskan koneksi database dan memori. | Push dibatasi 500 perubahan per batch. Pull dan daftar pengukuran membatasi ukuran halaman hingga 500 baris. |
| Elevation of privilege | Klien mencoba memakai token dengan peran admin palsu untuk melewati pemeriksaan wilayah. | Verifikasi membatasi algoritme ke RS256 dan memeriksa tanda tangan. Peran berasal dari akun saat login. Uji memastikan token tanpa tanda tangan, audiens salah, penerbit salah, dan kedaluwarsa ditolak. |

## 2. Hasil pytest

Baseline memakai aplikasi P3 dan PostgreSQL lab yang sama dengan P4a. Ketiga pengujian tanpa token menerima `200` saat mengharapkan `401`.

```text
$ PYTHONPATH="$(realpath ../p3-sync/api)" pytest -q -c api/pytest.ini -o pythonpath= --import-mode=importlib api/tests -k 'daftar_stasiun_tanpa_token or pull_tanpa_token or push_tanpa_token'
FAILED ...::test_daftar_stasiun_tanpa_token_401 - AssertionError: assert 200 == 401
FAILED ...::test_pull_tanpa_token_401 - AssertionError: assert 200 == 401
FAILED ...::test_push_tanpa_token_401 - AssertionError: assert 200 == 401
3 failed, 9 deselected, 1 warning in 0.04s

$ pytest -q -c api/pytest.ini api/tests
............                                                             [100%]
12 passed, 1 warning in 0.30s
```

Peringatan berasal dari alias AnyIO yang dipakai Starlette TestClient. Pengujian setelah perbaikan mencakup akses ke wilayah sendiri (`200`), baca lintas wilayah (`403`), push lintas wilayah (`forbidden` per item), identitas petugas saat pembuatan, filter pull, dan akses admin. Uji regresi melalui Caddy menunjukkan `created → duplicate → updated → conflict → updated`, lalu pull mengembalikan tombstone `deleted=true`, versi 3.

## 3. Bukti TLS

```text
$ curl -v --cacert deploy/certs/ca/rootCA.pem https://localhost:8443/health/live
* TLSv1.3 (IN), TLS handshake, Server hello (2):
* SSL connection using TLSv1.3 / TLS_AES_128_GCM_SHA256 / x25519 / RSASSA-PSS
* subjectAltName: "localhost" matches cert's "localhost"
* SSL certificate verified via OpenSSL.
< HTTP/2 200
< server: Caddy
{"status":"alive"}

$ curl --fail --show-error --max-time 2 http://localhost:8000/health/live
curl: (7) Failed to connect to localhost:8000 after 0 ms: Could not connect to server
```

Caddy memetakan port HTTPS ke loopback host. Port 8000 API tersedia di jaringan Compose. Sertifikat juga memiliki SAN untuk `10.0.2.2` agar dapat digunakan pada emulator debug.

## 4. Bukti secret

`git log --all --format=%h -- deploy/secrets` menghasilkan keluaran kosong dari direktori P4a. `git check-ignore` mengonfirmasi tiga path berikut.

```text
deploy/secrets/jwt_private.pem
deploy/certs/ca/rootCA-key.pem
deploy/.env
```

Kunci JWT adalah bind mount per file dengan akses baca saja ke `/run/secrets/jwt`. API membaca path dari `JWT_PRIVATE_KEY_FILE` dan `JWT_PUBLIC_KEY_FILE`. Direktori kunci host bermode 700. Kata sandi akun lab dan PostgreSQL dipasok dari environment lokal dan nilai kata sandi akun disimpan sebagai hash bcrypt di PostgreSQL.

## 5. Pemetaan MASVS dan risiko tersisa

| Kategori | Kontrol Android yang diterapkan |
| --- | --- |
| STORAGE | Token dienkripsi menggunakan AES-GCM dengan kunci Android Keystore. Manifest mematikan backup aplikasi. Token dan kata sandi tidak dicatat ke log. |
| NETWORK | OkHttp memakai HTTPS. Konfigurasi jaringan melarang cleartext. CA lab hanya dipercaya oleh build debug setelah dipasang pada emulator. |
| AUTH | Worker dan klien HTTP mengirim Bearer token. Respons `401` menghapus sesi terkait dan membuka layar login. Room dan cursor dipisahkan per akun sehingga outbox akun yang sama bisa dilanjutkan setelah login. |

Satu risiko tersisa ialah access token yang sudah dicuri dapat dipakai sampai kedaluwarsa selama 15 menit. Refresh token opsional tidak diimplementasikan.

## Verifikasi build Android

`bash ../p3-sync/android/gradlew -p android --offline :app:assembleDebug :app:lintDebug` berhasil untuk snapshot P4a dan P4b. APK debug memakai alamat HTTPS emulator dan mematikan cleartext dari konfigurasi jaringan.

Uji interaksi pada perangkat belum dapat dijalankan. Emulator API 36 mengalami SIGSEGV saat boot dalam mode headless dengan akselerasi maupun fallback software. Pengujian backend, TLS, build, dan lint selesai.

## Sumber dan bantuan

- Modul Praktikum FSK4110 Komputasi Bergerak dan Awan Revisi 2, Universitas Sriwijaya, halaman 2 dan 16–21.
- Paket referensi `p4a-security` dan implementasi P3 pada commit `b4409fe`.
- OpenAI Codex membantu integrasi Android, perbaikan otorisasi, penyiapan lingkungan uji, pelaksanaan verifikasi, dan penyusunan lembar kerja.
