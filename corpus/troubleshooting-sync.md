# Fix sync problems

<!-- category: bug_report | source: Pagewren Help Center (fictional product) | url: https://help.pagewren.example/troubleshooting-sync | updated: 2026-11-02 -->

Most sync problems fix themselves when the device is back online. If changes still do not appear after a few minutes, look for an error code in **Settings > Sync status**.

| Code | Meaning | What to do |
|---|---|---|
| PW-2001 | Device limit reached | Remove a device in **Settings > Devices**, or upgrade. Free allows 2 devices, Pro 10. |
| PW-2003 | Signed out on this device | Your password was changed or the device was removed. Sign in again. |
| PW-2007 | Device clock is wrong | Your device's time is more than 5 minutes off. Turn on automatic date and time. |
| PW-2010 | Offline changes full | The app holds up to 500 offline changes. Connect to the internet to sync them. |
| PW-2015 | Conflicting edits | The same note was changed on two devices while offline. Pagewren keeps both versions; choose one in **Library > Conflicts**. |

## Reading position jumps back

The newest reading position wins. If you read on a device that was offline, its position is sent when it reconnects, which can move your place on other devices. Turn on **Settings > Reading > Ask before jumping** to be asked first.

## Force a full sync

On iPhone and Android, go to **Settings > Sync status > Sync now**. On the web, reload the page. If that does not help, sign out and sign in again. Signing out removes offline downloads but never deletes highlights that already synced.

## Still not working?

Contact support from **Help > Contact support** and include the sync log: **Settings > Sync status > Share log**. The log contains no book text.
