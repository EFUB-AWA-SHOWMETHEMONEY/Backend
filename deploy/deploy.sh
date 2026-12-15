#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")"

# stdin의 KEY=VALUE 줄을 환경변수로 export (값이 빈 줄은 건너뛴다:
# 미설정 시크릿을 빈 문자열로 주입하면 애플리케이션의 기본값 치환이 막히므로)
while IFS='=' read -r k v; do [ -n "$k" ] && [ -n "$v" ] && export "$k=$v"; done

export DOCKER_CONFIG="$(mktemp -d)"
trap 'rm -rf "$DOCKER_CONFIG"' EXIT
echo "$DOCKER_TOKEN" | docker login -u "$DOCKER_USERNAME" --password-stdin

docker compose -f docker-compose.prod.yml pull app
docker compose -f docker-compose.prod.yml up -d --remove-orphans

# 헬스체크: 최대 약 3분. 502/503/504나 무응답이면 아직 기동 중으로 본다.
for i in $(seq 1 36); do
  code=$(curl -s -o /dev/null -w '%{http_code}' "https://$DOMAIN/" || true)
  case "$code" in 000|502|503|504) sleep 5 ;; *) echo "healthy ($code)"; exit 0 ;; esac
done
echo "health check failed"; docker compose -f docker-compose.prod.yml logs --tail 100 app; exit 1