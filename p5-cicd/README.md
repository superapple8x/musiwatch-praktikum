# MusiWatch API & Deployment

Backend pemantauan kualitas air Sungai Musi menggunakan FastAPI, PostgreSQL, Caddy, dan Kubernetes.

## Menjalankan dari nol

Jalankan perintah dari folder `p5-cicd`. Siapkan Docker dengan Compose v2, OpenSSL, mkcert, dan curl. Untuk pengujian lokal gunakan Python 3.12. Latihan rollback juga memerlukan kind dan kubectl.

1. Salin `deploy/.env.example` menjadi `deploy/.env`. Ganti `DB_PASSWORD` dengan nilai acak, misalnya keluaran `openssl rand -hex 24`. Simpan file ini hanya di komputer lokal.
2. Pada penyiapan pertama, jalankan perintah berikut. Skrip sertifikat memasang CA lokal mkcert ke penyimpanan kepercayaan sistem.

   ```bash
   ./scripts/gen_keys.sh
   ./scripts/gen_certs.sh
   ```

3. Jalankan layanan dan periksa kesiapan API melalui Caddy. Compose hanya membuka port API 8000 di jaringan internal. Dari host, gunakan HTTPS di port 8443.

   ```bash
   docker compose --env-file deploy/.env -f deploy/docker-compose.yml up -d --build
   curl --fail --retry 5 --retry-connrefused --cacert "$(mkcert -CAROOT)/rootCA.pem" https://localhost:8443/health/ready
   ```

   Setelah PostgreSQL siap, respons yang diharapkan adalah HTTP 200 dengan isi `{"status":"ready"}`. Permintaan ke `https://localhost:8443/v1/stations` tanpa token harus menghasilkan HTTP 401.

## Pengujian

Gunakan lingkungan virtual Python 3.12 dan database khusus pengujian. Atur `DATABASE_URL` agar menunjuk ke PostgreSQL dengan skema `api/db/001_init.sql`. Untuk Compose lokal, gunakan host `127.0.0.1`, port `5432`, pengguna dan database `musiwatch`, serta kata sandi dari `deploy/.env`.

```bash
python -m pip install -r api/requirements.txt -r api/requirements-dev.txt
ruff check api
pytest -q api/tests
```

## Deployment dan rollback

Lihat [prosedur rilis](docs/RELEASING.md) dan [bukti pengujian P5](docs/P5.md). Untuk latihan rollback pada kluster kind lokal, jalankan `./scripts/rollback_demo.sh`.

Workflow P5 berjalan di [repositori CI terpisah](https://github.com/Hiratsuu/musiwatch-p5-ci/actions/workflows/ci-cd.yml). Tag di repositori praktikum tidak memicu workflow di repositori tersebut.
