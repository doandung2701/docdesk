#!/usr/bin/env bash
# Run on the server, from the project folder: ./infra/deploy.sh
set -euo pipefail
cd "$(dirname "$0")/.."

COMPOSE="docker compose -f infra/compose.prod.yaml --env-file infra/.env"

git pull --ff-only
$COMPOSE up -d --build

echo "Pulling the embedding model (first run only takes a while)..."
$COMPOSE exec -T ollama ollama pull nomic-embed-text

echo "Ingesting the corpus..."
$COMPOSE run --rm -e SPRING_PROFILES_ACTIVE=anthropic,ingest app

echo "Waiting for the app..."
for i in $(seq 1 30); do
  if $COMPOSE exec -T app bash -c 'exec 3<>/dev/tcp/localhost/8080' 2>/dev/null; then
    echo "App is up."
    exit 0
  fi
  sleep 5
done
echo "App did not start. Check: $COMPOSE logs app" >&2
exit 1