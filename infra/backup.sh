#!/usr/bin/env bash
# Nightly database backup, kept for 7 days. Add to crontab with: crontab -e
#   30 2 * * * /home/deploy/llm-app/infra/backup.sh >> /home/deploy/backup.log 2>&1
set -euo pipefail
cd "$(dirname "$0")/.."
mkdir -p backups
FILE="backups/docdesk-$(date +%F).sql.gz"
docker compose -f infra/compose.prod.yaml --env-file infra/.env exec -T postgres \
  pg_dump -U docdesk docdesk | gzip > "$FILE"
find backups -name 'docdesk-*.sql.gz' -mtime +7 -delete
echo "Saved $FILE"