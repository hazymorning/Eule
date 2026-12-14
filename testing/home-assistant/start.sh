#!/usr/bin/env bash
# Starts Home Assistant with its demo entities in Docker on port 8123, onboarded with the test user.
set -euo pipefail

name=malu-ha
url=http://localhost:8123
config="${HA_CONFIG_DIR:-${RUNNER_TEMP:-/tmp}/malu-ha-config}"
user="${HA_USERNAME:-malu}"
password="${HA_PASSWORD:-malu-test-password}"

rm -rf "$config"
mkdir -p "$config"
cp "$(dirname "$0")/configuration.yaml" "$config/"
echo "[]" > "$config/scenes.yaml"
docker rm -f "$name" >/dev/null 2>&1 || true
docker run -d --name "$name" -p 127.0.0.1:8123:8123 -v "$config:/config" ghcr.io/home-assistant/home-assistant:stable >/dev/null

for _ in $(seq 1 240); do
  curl -fs "$url/api/onboarding" >/dev/null 2>&1 && break
  sleep 1
done

json() { python3 -c "import json, sys; print(json.load(sys.stdin)['$1'])"; }
post() { curl -fsS -X POST -H 'Content-Type: application/json' "$@"; }

code=$(post -d "{\"client_id\": \"$url/\", \"name\": \"Malu Test\", \"username\": \"$user\", \"password\": \"$password\", \"language\": \"en\"}" \
  "$url/api/onboarding/users" | json auth_code)
token=$(curl -fsS -X POST -d "grant_type=authorization_code&code=$code&client_id=$url/" "$url/auth/token" | json access_token)
post -H "Authorization: Bearer $token" -d '{}' "$url/api/onboarding/core_config" >/dev/null
post -H "Authorization: Bearer $token" -d '{}' "$url/api/onboarding/analytics" >/dev/null
post -H "Authorization: Bearer $token" -d "{\"client_id\": \"$url/\", \"redirect_uri\": \"$url/?auth_callback=1\"}" \
  "$url/api/onboarding/integration" >/dev/null

for _ in $(seq 1 120); do
  curl -fs -H "Authorization: Bearer $token" "$url/api/states/light.bed_light" >/dev/null 2>&1 && exit 0
  sleep 1
done
echo "Home Assistant did not load its demo entities" >&2
exit 1
