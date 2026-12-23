# Integrations

<!-- category: how_to | source: Pagewren Help Center (fictional product) | url: https://help.pagewren.example/integrations | updated: 2026-09-03 -->

Pagewren connects with other tools from **Settings > Integrations**.

| Integration | Plans | What it does |
|---|---|---|
| Google Drive | all plans | Imports new EPUB and PDF files from a folder you choose, every 15 minutes |
| Notion | Pro and Team | Exports highlights to a Notion database, on demand or once a day |
| Zapier | Pro and Team | Triggers "New highlight" and "Book finished" to start your own workflows |
| Webhooks | Team | Sends highlight and book events to your own HTTPS endpoint |
| Pagewren API | Pro and Team | Read and write access to your library; see [API overview](api-overview.md) |

## Notion

1. Go to **Settings > Integrations > Notion** and choose **Connect**.
2. Sign in to Notion and allow Pagewren to access the pages you pick. Pagewren can only write to pages you share with it.
3. Choose the database where Pagewren should create a page per book.

If highlights stop arriving in Notion, the most common cause is that the database was moved or its access was removed. Choose **Reconnect** in Settings.

## Webhooks

Team admins can add up to 10 webhook endpoints in **Admin > Webhooks**. Each request is a POST with a JSON body and an X-Pagewren-Signature header, which is an HMAC-SHA256 of the body with your endpoint's signing secret. Your endpoint must answer with a 2xx status within 10 seconds. Failed deliveries are retried 5 times over about 24 hours, then the endpoint is disabled and admins are emailed.

## Disconnect

Choose **Disconnect** next to any integration. Data that was already sent, such as Notion pages, is not deleted.
