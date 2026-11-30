#!/usr/bin/env bash
# Token dicetak ke stdout agar dapat ditangkap tanpa menuliskannya ke log.
set -euo pipefail
user=${MUSIWATCH_USER:-petugas.ib}
password=${MUSIWATCH_PASSWORD:?set MUSIWATCH_PASSWORD untuk akun lab}
ca=${MUSIWATCH_CA:-${CAROOT:-$PWD/deploy/certs/ca}/rootCA.pem}
base=${BASE_URL:-https://localhost:8443}
MUSIWATCH_USER="$user" MUSIWATCH_PASSWORD="$password" \
  python3 -c 'import json, os; print(json.dumps({"username": os.environ["MUSIWATCH_USER"], "password": os.environ["MUSIWATCH_PASSWORD"]}))' \
  | curl --fail --silent --show-error --cacert "$ca" "$base/v1/auth/login" \
      -H 'content-type: application/json' --data-binary @- \
  | python3 -c 'import json, sys; print(json.load(sys.stdin)["access_token"])'
