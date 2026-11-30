# Praktik 4a · Keamanan MusiWatch

Jalankan dari folder `p4a-security`. Prasyarat lab adalah Docker Compose, OpenSSL, mkcert, Python 3.12 untuk pytest, serta Android SDK 36 untuk aplikasi. Dengan Podman, gunakan `podman-compose` sebagai pengganti `docker compose`.

## Nyalakan API dan PostgreSQL

1. Salin `deploy/.env.example` ke `deploy/.env`. Isi empat kata sandi yang berbeda dengan keluaran `openssl rand -hex 18`.
2. Buat kunci sekali dengan `bash scripts/gen_keys.sh` dan sertifikat dengan `bash scripts/gen_certs.sh`.
3. Jalankan `docker compose --env-file deploy/.env -f deploy/docker-compose.yml up -d --build`. Saat volume baru, PostgreSQL membuat skema dan akun `petugas.ib`, `petugas.su`, dan `admin`. Untuk volume dari P3, ekspor variabel dari `deploy/.env` dan jalankan `bash scripts/apply_users.sh`.

API tersedia di `https://localhost:8443`. Untuk login dan menguji sinkronisasi, gunakan:

```bash
set -a
source deploy/.env
set +a
export MUSIWATCH_PASSWORD="$PETUGAS_IB_PASSWORD"
export TOKEN="$(bash scripts/login.sh)"
bash scripts/test_sync.sh
unset TOKEN MUSIWATCH_PASSWORD
```

## Uji

```bash
python3.12 -m venv .venv
source .venv/bin/activate
pip install -r api/requirements.txt -r api/requirements-dev.txt
export DATABASE_URL="postgresql://musiwatch:$DB_PASSWORD@127.0.0.1:5432/musiwatch"
pytest -q -c api/pytest.ini api/tests
```

Untuk mengulang baseline P3, gunakan PostgreSQL lab yang sama dan arahkan impor pytest:

```bash
PYTHONPATH="$(realpath ../p3-sync/api)" pytest -q -c api/pytest.ini -o pythonpath= --import-mode=importlib \
  api/tests -k 'daftar_stasiun_tanpa_token or pull_tanpa_token or push_tanpa_token'
```

Lihat [lembar kerja P4a](docs/P4a.md) dan [petunjuk Android](android/README.md).
