# API rate limits

<!-- category: how_to | source: Pagewren Help Center (fictional product) | url: https://help.pagewren.example/api-rate-limits | updated: 2026-09-15 -->

Rate limits protect the API for everyone. They apply per API key holder: per account on Pro, and per workspace on Team.

## Limits

| Plan | Per minute | Per day |
|---|---|---|
| Pro | 120 requests | 10,000 requests |
| Team | 300 requests per workspace | 50,000 requests per workspace |

On top of the per-minute limit, the API allows short bursts of up to 20 requests in one second.

Uploads through POST /books count as 10 requests each.

## Headers

Every response includes these headers:

- X-RateLimit-Limit: your limit per minute
- X-RateLimit-Remaining: requests left in the current minute
- X-RateLimit-Reset: seconds until the minute window resets

## When you hit a limit

The API returns 429 Too Many Requests with a Retry-After header in seconds. Wait that long before you retry. We recommend exponential backoff with jitter for repeated retries.

If you go over the daily limit, every request returns 429 until midnight UTC.

## Need more?

Team customers on annual billing can ask for a higher limit by contacting support with the expected number of requests and what they are for. We do not raise limits for Pro accounts.
