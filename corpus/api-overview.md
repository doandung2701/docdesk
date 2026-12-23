# Pagewren API overview

<!-- category: how_to | source: Pagewren Help Center (fictional product) | url: https://help.pagewren.example/api-overview | updated: 2026-05-12 -->

The Pagewren API lets you read and change your library from your own scripts and apps. It is a REST API that returns JSON.

## Who can use it

The API is available on Pro and Team plans. Free accounts get a 403 error with the code plan_required.

## Get an API key

1. Go to **Settings > Developer > API keys**.
2. Choose **Create key**, give it a name and pick its scopes: read, write, or both.
3. Copy the key. It is shown only once.

Send the key in the Authorization header: `Authorization: Bearer <your key>`. Keys do not expire, but you can revoke a key at any time in the same place. Each account can have up to 5 active keys.

## Base URL and main endpoints

The base URL is https://api.pagewren.example/v2. Version 1 was retired on 31 March 2026.

| Method and path | What it does |
|---|---|
| GET /books | List books in your library, 50 per page |
| GET /books/{id} | Get one book's details |
| GET /books/{id}/highlights | List a book's highlights |
| POST /highlights | Create a highlight |
| PATCH /highlights/{id} | Change a highlight's note, color or tags |
| DELETE /highlights/{id} | Delete a highlight |
| GET /me | Get your account and plan |

Lists use cursor pagination: pass the next_cursor value from one response as the cursor parameter of the next request.

## Rate limits

Pro accounts can make 60 requests per minute. When you exceed the limit, the API returns 429 Too Many Requests. See [API rate limits](api-rate-limits.md) for details.

## Errors

Errors return a JSON body with code and message fields, for example {"code":"not_found","message":"Book not found"}.
