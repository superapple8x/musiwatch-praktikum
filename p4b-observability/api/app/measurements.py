# Sumber: Modul Praktikum P4a, Langkah 2 ("Tambahkan GET /v1/stations/{id}/measurements").
# Kode endpoint ditulis lengkap di sini karena modul hanya mendeskripsikannya.
import os

from fastapi import APIRouter, Depends, HTTPException
from psycopg.rows import dict_row
from .auth import current_user, require_station_access
from .stations import STATIONS_BY_ID
from .sync import pool

router = APIRouter(prefix="/v1/stations")

def station_or_404(station_id: str) -> dict:
    station = STATIONS_BY_ID.get(station_id)
    if station is None:
        raise HTTPException(404, "stasiun tidak ditemukan")
    return station

@router.get("/{station_id}/measurements")
def list_measurements(station_id: str, limit: int = 100, user: dict = Depends(current_user)):
    station = station_or_404(station_id)
    require_station_access(station["region"], user)          # otorisasi objek (cegah BOLA)
    limit = max(1, min(limit, 500))
    with pool.connection() as conn:
        rows = conn.cursor(row_factory=dict_row).execute(
            """SELECT id, ph, turbidity_ntu, temp_c, note, measured_at, version FROM measurements
               WHERE station_id = %s AND NOT deleted ORDER BY measured_at DESC LIMIT %s""",
            (station_id, limit)).fetchall()
    return {"station_id": station_id, "items": rows}


# ---------------------------------------------------------------------------
# Praktik 4b, Langkah 3: endpoint ringkasan untuk eksperimen E1-E3.
# Mode n1 hanya untuk mengulang E1/E2. Layanan memakai satu GROUP BY secara default.
SUMMARY_MODE = os.environ.get("SUMMARY_MODE", "groupby")

@router.get("/{station_id}/summary")
def summary(station_id: str, days: int = 30, user: dict = Depends(current_user)):
    station = station_or_404(station_id)
    require_station_access(station["region"], user)
    days = max(1, min(days, 90))
    if SUMMARY_MODE == "groupby":
        return _summary_groupby(station_id, days)
    out = []
    with pool.connection() as conn:
        for d in range(days):
            avg_ph, max_ntu, n = conn.execute(
                """SELECT avg(ph), max(turbidity_ntu), count(*) FROM measurements
                   WHERE station_id = %s AND NOT deleted
                     AND measured_at >= date_trunc('day', now()) - make_interval(days => %s)
                     AND measured_at <  date_trunc('day', now()) - make_interval(days => %s) + interval '1 day'""",
                (station_id, d, d)).fetchone()
            out.append({"day_offset": d, "avg_ph": avg_ph, "max_ntu": max_ntu, "n": n})
    return out

def _summary_groupby(station_id: str, days: int):
    with pool.connection() as conn:
        rows = conn.execute(
            """SELECT (date_trunc('day', now())::date - date_trunc('day', measured_at)::date) AS day_offset,
                      avg(ph), max(turbidity_ntu), count(*)
               FROM measurements
               WHERE station_id = %s AND NOT deleted
                 AND measured_at >= date_trunc('day', now()) - make_interval(days => %s - 1)
                 AND measured_at <  date_trunc('day', now()) + interval '1 day'
               GROUP BY 1""", (station_id, days)).fetchall()
    daily = [
        {"day_offset": day, "avg_ph": None, "max_ntu": None, "n": 0}
        for day in range(days)
    ]
    for day, avg_ph, max_ntu, count in rows:
        daily[day].update(avg_ph=avg_ph, max_ntu=max_ntu, n=count)
    return daily
