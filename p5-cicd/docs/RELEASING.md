# Prosedur Rilis MusiWatch

## Langkah rilis

Periksa tujuan `origin` dengan `git remote -v`. Tag `v0.5.0` di `superapple8x/musiwatch-praktikum` menandai kode praktikum. Langkah publikasi image di bawah berlaku di `Hiratsuu/musiwatch-p5-ci`, tempat workflow berada di akar repositori. Tag di satu repositori tidak memicu workflow di repositori lain.

1. Pastikan main hijau di CI (test, build, staging).
2. Perbarui CHANGELOG.md dengan rincian perubahan versi baru.
3. Buat tag semantik baru dan dorong ke remote: git tag v0.5.0 && git push origin v0.5.0.
4. Pantau pipeline CI/CD yang terpicu oleh tag v* untuk memverifikasi publikasi artefak image resmi.

## Kriteria lulus staging
- Endpoint /health/ready mengembalikan HTTP 200.
- Endpoint /v1/stations tanpa token otentikasi mengembalikan HTTP 401.
- Rollout deployment musiwatch-api selesai dan seluruh pod berstatus Ready dalam waktu < 180 detik.

## Prosedur rollback
- Kubernetes: Jalankan kubectl rollout undo deployment/musiwatch-api, lalu verifikasi dengan kubectl rollout status deployment/musiwatch-api dan uji ulang smoke test.
- Waktu pemulihan terukur saat latihan: 1 detik.

## Aturan migrasi database
- Menerapkan pola expand-contract tanpa downtime. Tidak ada perubahan merusak (seperti hapus, ganti nama, atau ubah tipe kolom) dalam satu rilis yang sama.
- Rilis tahap awal (expand) menambahkan kolom baru yang bersifat nullable dan mengaktifkan penulisan ganda.
- Tahap akhir (contract) baru menghapus kolom lama setelah seluruh klien dan layanan versi terdahulu selesai diperbarui.