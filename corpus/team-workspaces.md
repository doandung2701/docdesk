# Team workspaces

<!-- category: account | source: Pagewren Help Center (fictional product) | url: https://help.pagewren.example/team-workspaces | updated: 2026-09-03 -->

A Team workspace lets a group share collections of books and highlights and be billed together.

## Roles

| Role | Can do |
|---|---|
| Owner | Everything, including billing, deleting the workspace and transferring ownership. There is exactly one owner. |
| Admin | Invite and remove members, manage shared collections, change security settings. Cannot change billing unless also made a billing admin. |
| Member | Read and add to shared collections they belong to, and keep a personal library. |

## Invite members

1. Go to **Admin > Members > Invite**.
2. Enter one or more email addresses and choose a role.

Invitations expire after 7 days. Each accepted invitation adds a paid seat, charged at a prorated amount for the rest of the billing period. A workspace needs at least 3 seats.

## Remove a member

Go to **Admin > Members**, open the member and choose **Remove from workspace**. The member's personal library stays with them, and their account moves to the Free plan. Books and highlights they added to shared collections stay in the workspace. The unused part of their seat is credited to your next invoice.

## Single sign-on

Annual Team plans can sign in with SAML single sign-on through Okta, Microsoft Entra ID or Google Workspace. Set it up from **Admin > Security > Single sign-on**. When SSO is enforced, members can no longer sign in with a password.

## Transfer ownership

The owner can go to **Admin > Workspace > Transfer ownership** and choose an admin. The new owner must accept within 72 hours.
