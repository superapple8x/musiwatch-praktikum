# Eksperimen P4b

Gunakan volume lab P4b yang terpisah dari data P3. Aktifkan stack dan ekspor variabel kata sandi dari file `deploy/.env`. k6 memerlukan CA lokal dan token baru untuk setiap eksperimen.

```bash
DC=(docker compose --env-file deploy/.env -p musiwatch-p4b -f deploy/docker-compose.yml)
set -a
source deploy/.env
set +a
export MUSIWATCH_PASSWORD="$PETUGAS_IB_PASSWORD"
export SSL_CERT_FILE="$PWD/deploy/certs/ca/rootCA.pem"
export BASE_URL=https://localhost:8443

SUMMARY_MODE=n1 "${DC[@]}" up -d --build
"${DC[@]}" exec -T db psql -U musiwatch -d musiwatch < api/db/seed_300k.sql
"${DC[@]}" exec -T db psql -U musiwatch -d musiwatch < api/db/explain_one_day.sql
export TOKEN="$(bash scripts/login.sh)"
k6 run -e OUT=e1.json loadtest/summary.js

"${DC[@]}" exec -T db psql -U musiwatch -d musiwatch < api/db/e2_create_index.sql
"${DC[@]}" exec -T db psql -U musiwatch -d musiwatch < api/db/explain_one_day.sql
export TOKEN="$(bash scripts/login.sh)"
k6 run -e OUT=e2.json loadtest/summary.js

SUMMARY_MODE=groupby "${DC[@]}" up -d api
export TOKEN="$(bash scripts/login.sh)"
k6 run -e OUT=e3.json loadtest/summary.js
unset TOKEN MUSIWATCH_PASSWORD
```

Setiap run ramp-up selama 1 menit, 20 VU selama 3 menit, dan ramp-down selama 30 detik. Jalankan `docker stats` untuk CPU PostgreSQL selama setiap run. Gunakan beban dan dataset yang sama dan catat kegagalan threshold E1 jika terjadi. `handleSummary()` menyimpan ringkasan JSON dan menampilkan throughput, p50/p95/p99, error rate, dan status threshold.
