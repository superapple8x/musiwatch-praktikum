# Praktik 4b · Observability dan uji beban MusiWatch (P4.2)

Nama/NIM (kelompok P3)
- Derry Arya Saputra (09011282328036)
- Muhammad Ikhsan Revaldi (09011282328060)
- Nadila Afisa Rani (09011182227003)

Tag pengumpulan `p4b-final`.

## 1. Bukti observability

Prometheus mengembalikan `up{job="api"} = 1` untuk target internal `api:8000`. Akses `GET /metrics` melalui Caddy menghasilkan `404`. Dashboard Grafana RED menampilkan laju permintaan per endpoint, rasio respons 5xx, dan latensi p95 per endpoint. [Tangkapan layar Grafana](bukti/red-dashboard.png)

P95 Grafana adalah estimasi dari bucket histogram Prometheus. Untuk membandingkan p95 E1–E3 secara numerik, tabel memakai ringkasan k6.

Tiga respons pada uji gangguan mengembalikan header yang cocok dengan `rid` di log API.

| Permintaan | HTTP | Header respons `x-request-id` |
| --- | ---: | --- |
| `GET /health/ready` sebelum DB dihentikan | 200 | `p4b-ready-before` |
| `GET /health/live` saat DB berhenti | 200 | `p4b-live-during` |
| `GET /health/ready` saat DB berhenti | 503 | `p4b-ready-during` |

```jsonl
{"rid": "p4b-ready-before", "method": "GET", "path": "/health/ready", "status": 200, "duration_ms": 0.8}
{"rid": "p4b-live-during", "method": "GET", "path": "/health/live", "status": 200, "duration_ms": 0.4}
{"rid": "p4b-ready-during", "method": "GET", "path": "/health/ready", "status": 503, "duration_ms": 0.9}
```

## 2. Hasil eksperimen

Pengujian dilakukan pada 1 Desember 2026 WIB dengan Podman, PostgreSQL 16, dan k6 1.0.0. Dataset yang sama berisi 300.000 pengukuran sintetis. Setiap run memakai lima stasiun yang sama, rentang 30 hari, dan HTTPS melalui Caddy. k6 menaikkan beban ke 20 VU selama 1 menit, menahannya 3 menit, lalu menurunkannya selama 30 detik. Threshold p95 kurang dari 800 ms dan error rate kurang dari 1%.

| Eksperimen | Throughput (jumlah) | p50 | p95 | p99 | Error rate | CPU DB | Threshold k6 |
| --- | ---: | ---: | ---: | ---: | ---: | ---: | --- |
| E1 · Satu query per hari, tanpa indeks | 7.99 req/detik (2159) | 1147.9 ms | 1485.8 ms | 1684.5 ms | 0.00% | 1310.01% | Gagal p95 |
| E2 · Satu query per hari, dengan indeks | 16.57 req/detik (4482) | 8.2 ms | 13.1 ms | 16.4 ms | 0.00% | 7.73% | Lulus |
| E3 · Satu query GROUP BY, dengan indeks | 16.63 req/detik (4499) | 4.9 ms | 6.6 ms | 7.6 ms | 0.00% | 0.95% | Lulus |

CPU DB adalah rata-rata 12 sampel `podman stats --interval 5` pada menit terakhir saat beban bertahan di 20 VU. Nilai 100% setara dengan satu CPU logis. [Sampel CPU](bukti/postgres-cpu.csv) · [k6 E1](bukti/e1.json) · [k6 E2](bukti/e2.json) · [k6 E3](bukti/e3.json)

## 3. Diagnosis

- **E1.** Satu permintaan 30 hari menjalankan 30 SELECT. `EXPLAIN (ANALYZE, BUFFERS)` untuk satu hari menunjukkan `Parallel Seq Scan`, 3 loop, rata-rata 99.999 baris disaring per loop, 4.253 buffer hit, dan waktu eksekusi 13,600 ms. Scan diulang untuk tiap hari sehingga CPU PostgreSQL menjadi bottleneck.
- **E2.** Indeks `(station_id, measured_at DESC)` mengubah rencana menjadi `Bitmap Index Scan` dan `Bitmap Heap Scan`. Query contoh membutuhkan 3 buffer hit dan 3 read, dengan waktu eksekusi 0,103 ms. Jumlah SELECT tetap 30, tetapi PostgreSQL hanya membaca bagian data yang cocok. Ini perbaikan terbesar. p95 turun **99.1%** dan throughput naik dari 7.99 ke 16.57 req/detik.
- **E3.** Satu query `GROUP BY` mengagregasi hari dalam satu perjalanan ke PostgreSQL. p95 turun lagi **49.6%**, sementara throughput hampir tetap karena skrip memberi jeda satu detik antarpanggilan per VU. Respons 30 hari untuk `S-001` pada E2 dan E3 identik. Keduanya menghasilkan SHA-256 `5d4ccff38729a2606c59216cd1030bb6c59cecc871ebac18df701cab34fb3144`.

[Keluaran EXPLAIN E1 dan E2](bukti/query-plans.txt)

## 4. Usulan SLO dan alert

SLI ketersediaan adalah proporsi respons 2xx dari seluruh respons 2xx dan 5xx pada `GET /v1/stations/{station_id}/summary`. Respons 4xx dikeluarkan karena SLI ini mengukur keberhasilan layanan untuk permintaan yang diterimanya. SLO adalah minimal **99,9%** pada jendela bergulir 30 hari.

Alert dipicu jika rasio respons 5xx endpoint ini lebih dari **1%** pada jendela 5 menit selama 10 menit berturut-turut, dengan minimal 100 respons 2xx atau 5xx per jendela. Ini mendeteksi kegagalan yang dialami pemanggil API.

## 5. Health check

Saat PostgreSQL dihentikan, `/health/live` tetap memberi `200 {"status":"alive"}`. Pada saat yang sama, `/health/ready` memberi `503 {"status":"not-ready"}`. Setelah PostgreSQL dinyalakan dan koneksi pulih, readiness kembali memberi `200 {"status":"ready"}`. API tetap hidup selama gangguan. Ketiga permintaan dan ID terkait tercatat pada bagian 1.

## Sumber dan bantuan

- Modul Praktikum FSK4110 Komputasi Bergerak dan Awan Revisi 2, Universitas Sriwijaya, halaman 2 dan 22–25.
- Paket referensi `p4b-observability` untuk skrip k6 dan skenario eksperimen.
- OpenAI Codex membantu konfigurasi Compose dan Grafana, perubahan query, pelaksanaan uji, dan dokumentasi hasil pengukuran.
