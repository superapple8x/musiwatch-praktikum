-- Sumber: Modul Praktikum P4a, Langkah 2. Kata sandi berasal dari environment lab.
\set ON_ERROR_STOP on
\getenv petugas_ib_password PETUGAS_IB_PASSWORD
\getenv petugas_su_password PETUGAS_SU_PASSWORD
\getenv admin_password ADMIN_PASSWORD

CREATE EXTENSION IF NOT EXISTS pgcrypto;
CREATE TABLE IF NOT EXISTS users (
  id            TEXT PRIMARY KEY,
  username      TEXT NOT NULL UNIQUE,
  password_hash TEXT NOT NULL,
  role          TEXT NOT NULL CHECK (role IN ('petugas', 'supervisor', 'admin')),
  region        TEXT
);
INSERT INTO users (id, username, password_hash, role, region) VALUES
  ('u-ib-1',  'petugas.ib', crypt(:'petugas_ib_password', gen_salt('bf', 10)), 'petugas', 'ilir-barat'),
  ('u-su-1',  'petugas.su', crypt(:'petugas_su_password', gen_salt('bf', 10)), 'petugas', 'seberang-ulu'),
  ('u-adm-1', 'admin',      crypt(:'admin_password',      gen_salt('bf', 10)), 'admin', NULL)
ON CONFLICT (id) DO NOTHING;
