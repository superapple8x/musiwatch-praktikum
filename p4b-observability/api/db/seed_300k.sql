-- Dataset sintetis untuk E1-E3. Jalankan manual setelah skema dibuat.
-- UUID tetap mencegah jumlah baris bertambah ketika seed yang sama dijalankan ulang.
\set ON_ERROR_STOP on
INSERT INTO measurements (id, station_id, officer_id, ph, turbidity_ntu, temp_c, measured_at, change_seq)
SELECT md5('p4b-seed:' || g)::uuid, 'S-' || lpad((1 + g % 500)::text, 3, '0'), 'u-seed',
       6 + random() * 3, random() * 100, 26 + random() * 6,
       now() - make_interval(mins => g), nextval('change_seq_gen')
FROM generate_series(1, 300000) AS g
WHERE NOT EXISTS (
    SELECT 1 FROM measurements WHERE id = md5('p4b-seed:1')::uuid
)
ON CONFLICT (id) DO NOTHING;
DROP INDEX IF EXISTS idx_meas_station_time;
ANALYZE measurements;
