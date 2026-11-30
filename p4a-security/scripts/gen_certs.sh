#!/usr/bin/env bash
# CA lokal khusus praktik. Hanya rootCA.pem yang dipasang di emulator debug.
set -euo pipefail
export CAROOT="${CAROOT:-$PWD/deploy/certs/ca}"
install -d -m 700 deploy/certs
install -d -m 700 "$CAROOT"
mkcert -cert-file deploy/certs/api.pem -key-file deploy/certs/api-key.pem \
  api.musiwatch.test localhost 127.0.0.1 10.0.2.2
chmod 644 deploy/certs/api.pem
chmod 600 deploy/certs/api-key.pem
printf 'Root CA untuk curl, k6, dan emulator: %s/rootCA.pem\n' "$CAROOT"
