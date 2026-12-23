# Fix import errors

<!-- category: bug_report | source: Pagewren Help Center (fictional product) | url: https://help.pagewren.example/troubleshooting-import-errors | updated: 2026-10-01 -->

When a book cannot be imported, Pagewren shows an error code. Find the code below.

| Code | Meaning | What to do |
|---|---|---|
| PW-1001 | File too large | The limit is 25 MB on Free and 100 MB on Pro and Team. Upgrade, or compress the PDF. |
| PW-1002 | Format not supported | Convert MOBI or AZW3 files to EPUB. DRM-protected books cannot be imported. |
| PW-1003 | Storage full | Your library is over its storage limit (200 MB on Free, 20 GB on Pro). Delete books or upgrade. |
| PW-1004 | Book limit reached | The Free plan holds up to 50 books. Delete a book or upgrade. |
| PW-1042 | EPUB is damaged | The file is missing META-INF/container.xml or its package file. Download the book again, or repair it with an EPUB editor. |
| PW-1043 | PDF is password-protected | Remove the password in your PDF app, then import again. |
| PW-1050 | Duplicate book | This book is already in your library. Nothing to do. |
| PW-1099 | Unknown import error | Try again in a few minutes. If it happens again, contact support with the file name and the time of the error. |

## Email-to-library errors

If a book sent by email does not appear within 15 minutes, check that:

- you sent it from the email address of your Pagewren account,
- the attachment is 25 MB or smaller, whatever your plan,
- the subject line does not start with "Fwd:", which some mail apps add and which our importer ignores.

We reply to rejected emails with the error code.

## Google Drive import stopped

If new files in your Drive folder stop appearing, open **Settings > Integrations > Google Drive**. A red status means the connection expired; choose **Reconnect**. Files over your plan's size limit are skipped with PW-1001 and listed under **Skipped files**.
