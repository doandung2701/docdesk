# Two-factor authentication

<!-- category: account | source: Pagewren Help Center (fictional product) | url: https://help.pagewren.example/two-factor-authentication | updated: 2026-05-07 -->

Two-factor authentication (2FA) asks for a 6-digit code from an authenticator app each time you sign in on a new device.

## Turn on 2FA

1. Go to **Settings > Account > Security > Two-factor authentication**.
2. Choose **Set up** and scan the QR code with an authenticator app.
3. Enter the 6-digit code from the app to confirm.
4. Save your 10 backup codes somewhere safe. Each backup code works once.

Pagewren supports authenticator apps (TOTP) and hardware security keys (WebAuthn). We do not send sign-in codes by SMS.

## Lost your phone

Sign in with one of your backup codes, then set up 2FA again on your new phone. If you have no backup codes left, contact support from the sign-in page with **Can't sign in?**. We verify your identity before removing 2FA, which takes up to 3 business days.

## Team workspaces

Team owners and admins can require 2FA for every member from **Admin > Security > Require two-factor authentication**. Members without 2FA are asked to set it up at their next sign-in and cannot open shared collections until they do. Workspaces that use single sign-on (SAML) follow the 2FA rules of their identity provider instead.
