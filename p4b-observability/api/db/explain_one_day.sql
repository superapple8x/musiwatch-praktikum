-- Rencana eksekusi untuk satu hari pada E1 dan E2.
EXPLAIN (ANALYZE, BUFFERS)
SELECT avg(ph), max(turbidity_ntu), count(*) FROM measurements
WHERE station_id = 'S-001' AND NOT deleted
  AND measured_at >= date_trunc('day', now()) - make_interval(days => 3)
  AND measured_at <  date_trunc('day', now()) - make_interval(days => 2);
