# MusiWatch API & Deployment

Sistem backend pemantauan kualitas air Sungai Musi berbasis FastAPI, PostgreSQL, Docker, dan Kubernetes.

## Menjalankan dari nol
1. Prasyarat: Docker Desktop (dengan integrasi WSL2 aktif), Python 3.12, kubectl, dan kind.
2. Salin template environment: cp deploy/.env.example deploy/.env dan isi nilai DB_PASSWORD.
3. Buat pasangan kunci kriptografi JWT dan sertifikat TLS lokal:
   ./scripts/gen_keys.sh dan ./scripts/gen_certs.sh
4. Jalankan stack layanan secara lokal dengan Docker Compose:
   docker compose -f deploy/docker-compose.yml up -d --build
5. Verifikasi kesehatan sistem: curl http://localhost:8000/health/ready

## Pengujian
- Jalankan linter kode: ruff check api
- Jalankan unit test dan security test:
  cd api && DATABASE_URL=postgresql://musiwatch:rahasia123@localhost:5432/musiwatch pytest -q

## Deployment dan rollback
Lihat docs/RELEASING.md. Untuk menguji latihan rollback di Kubernetes kind lokal, jalankan ./scripts/rollback_demo.sh.