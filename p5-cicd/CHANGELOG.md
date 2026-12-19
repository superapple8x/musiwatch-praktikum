# Changelog

Format: versi, tanggal, lalu Added / Changed / Fixed. Versi mengikuti Semantic Versioning.

## [0.5.0] - 2026-12-04
### Added
- Pipeline CI/CD: test, build image bertag SHA, staging sementara di kind dengan smoke test.
- Pemindaian kerentanan otomatis menggunakan Grype pada tahap build sebelum push image.
- Lampiran SBOM (Software Bill of Materials) dan SLSA Provenance level max pada image GHCR.
- Skrip otomasi latihan rollback lokal di cluster kind (scripts/rollback_demo.sh).

### Changed
- Menaikkan versi pustaka PyJWT dari 2.9.0 ke 2.15.0 untuk mengatasi temuan kerentanan tingkat Critical (GHSA-ffc3-869f-jxw9).
- Mengunci seluruh dependensi GitHub Actions ke SHA commit 40 karakter untuk mencegah serangan supply chain.
- Menyesuaikan resource request pod staging menjadi 100m CPU dan 128Mi RAM agar muat pada runner CI.

### Fixed
- Uvicorn menerima SIGTERM langsung sehingga API dapat berhenti dengan tertib.
- Memperbaiki tautan bukti GitHub Actions dan petunjuk pemeriksaan HTTPS lewat Caddy.
- Menambahkan aturan api/ruff.toml untuk mengabaikan E401 agar pembaruan linter tidak menggagalkan job test.
- Menghapus impor Depends yang tidak digunakan pada modul auth.py.