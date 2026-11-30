# Praktik 4b · Observability dan uji beban MusiWatch

Jalankan dari folder `p4b-observability`. Ikuti [penyiapan P4a](../p4a-security/README.md) dengan direktori P4b sebagai direktori kerja. Hentikan stack P4a sebelum menjalankan Compose P4b karena keduanya memakai port lokal 5432 dan 8443. Jalankan P4b dengan project Compose tersendiri supaya data uji terpisah dari volume P3 dan P4a.

- Grafana tersedia di `http://127.0.0.1:3000/d/musiwatch-red/musiwatch-red` dan dashboard RED diprovisi otomatis.
- Prometheus tersedia di `http://127.0.0.1:9090`. Prometheus mengambil metrik dari jaringan internal Compose. Caddy menolak akses publik ke `/metrics`.
- Endpoint ringkasan memakai satu query `GROUP BY` secara default. Mode `n1` tersedia untuk mengulang eksperimen E1 dan E2.

Ikuti [langkah eksperimen](scripts/run_experiments.md). Hasil dan diagnosis tersedia di [lembar kerja P4b](docs/P4b.md).
