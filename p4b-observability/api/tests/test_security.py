# Sumber: Modul Praktikum P4a, Langkah 3 (verbatim) + TAMBAHAN: token kedaluwarsa dan push lintas wilayah.
import base64, json, uuid

def b64(d): return base64.urlsafe_b64encode(json.dumps(d).encode()).rstrip(b"=").decode()

def test_tanpa_token_401(client):
    assert client.get("/v1/stations/S-001/measurements").status_code == 401

def test_wilayah_lain_403(client, token_ilir_barat):     # S-002 milik seberang-ulu
    r = client.get("/v1/stations/S-002/measurements", headers={"Authorization": f"Bearer {token_ilir_barat}"})
    assert r.status_code == 403

def test_wilayah_sendiri_200(client, token_ilir_barat):
    r = client.get("/v1/stations/S-001/measurements", headers={"Authorization": f"Bearer {token_ilir_barat}"})
    assert r.status_code == 200

def test_alg_none_ditolak(client):
    forged = b64({"alg": "none", "typ": "JWT"}) + "." + b64({"sub": "x", "role": "admin"}) + "."
    assert client.get("/v1/stations", headers={"Authorization": f"Bearer {forged}"}).status_code == 401

def test_audiens_salah_ditolak(client, token_audiens_lain):
    assert client.get("/v1/stations", headers={"Authorization": f"Bearer {token_audiens_lain}"}).status_code == 401

def test_token_kedaluwarsa_ditolak(client, token_kedaluwarsa):
    assert client.get("/v1/stations", headers={"Authorization": f"Bearer {token_kedaluwarsa}"}).status_code == 401

def test_push_wilayah_lain_ditolak(client, token_ilir_barat):
    body = {"changes": [{"id": str(uuid.uuid4()), "station_id": "S-002", "ph": 7.0,
                         "measured_at": "2026-11-10T08:00:00Z"}]}
    r = client.post("/v1/sync/push", json=body, headers={"Authorization": f"Bearer {token_ilir_barat}"})
    assert r.status_code == 200 and r.json()["results"][0]["status"] == "forbidden"

def test_daftar_stasiun_tanpa_token_401(client):
    assert client.get("/v1/stations").status_code == 401


def test_pull_tanpa_token_401(client):
    assert client.get("/v1/sync/pull").status_code == 401


def test_push_tanpa_token_401(client):
    assert client.post("/v1/sync/push", json={"changes": []}).status_code == 401


def test_issuer_salah_dan_exp_hilang_ditolak(client, sign_token):
    for token in (sign_token(iss="https://wrong.example"), sign_token(exp=None)):
        assert client.get("/v1/stations", headers={"Authorization": f"Bearer {token}"}).status_code == 401


def test_push_pull_memeriksa_wilayah_objek_dan_identitas(client, sign_token):
    from app.sync import pool

    admin = {"Authorization": f"Bearer {sign_token(sub='u-adm-1', role='admin', region=None)}"}
    officer = {"Authorization": f"Bearer {sign_token()}"}
    own, other = str(uuid.uuid4()), str(uuid.uuid4())

    def push(headers, measurement_id, station, version=None, ph=7):
        data = {
            "id": measurement_id, "station_id": station, "base_version": version,
            "officer_id": "untrusted-client-id", "measured_at": "2026-11-10T08:00:00Z", "ph": ph,
        }
        response = client.post("/v1/sync/push", json={"changes": [data]}, headers=headers)
        assert response.status_code == 200
        return response.json()["results"][0]["status"]

    with pool.connection() as conn:
        cursor = conn.execute("SELECT coalesce(max(change_seq), 0) FROM measurements").fetchone()[0]
    try:
        assert push(admin, other, "S-002") == "created"
        assert push(officer, own, "S-001") == "created"
        assert push(officer, other, "S-001", version=1, ph=8) == "forbidden"

        response = client.get(f"/v1/sync/pull?since={cursor}", headers=officer)
        assert response.status_code == 200
        own_rows = {row["id"]: row for row in response.json()["changes"]}
        assert own_rows[own]["officer_id"] == "u-ib-1"
        assert other not in own_rows

        response = client.get(f"/v1/sync/pull?since={cursor}", headers=admin)
        assert response.status_code == 200
        admin_rows = {row["id"]: row for row in response.json()["changes"]}
        assert admin_rows[other]["ph"] == 7
        assert admin_rows[other]["version"] == 1
    finally:
        with pool.connection() as conn:
            conn.execute("DELETE FROM measurements WHERE id IN (%s, %s)", (own, other))
