#!/usr/bin/env bash
# Muat tabel akun ke volume database yang sudah ada tanpa reset data P3.
set -euo pipefail
docker compose -f deploy/docker-compose.yml exec -T \
  -e PETUGAS_IB_PASSWORD="${PETUGAS_IB_PASSWORD:?set PETUGAS_IB_PASSWORD}" \
  -e PETUGAS_SU_PASSWORD="${PETUGAS_SU_PASSWORD:?set PETUGAS_SU_PASSWORD}" \
  -e ADMIN_PASSWORD="${ADMIN_PASSWORD:?set ADMIN_PASSWORD}" \
  db psql -U musiwatch -d musiwatch < api/db/002_users.sql
