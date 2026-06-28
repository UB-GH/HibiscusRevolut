# HibiscusRevolut

A [Hibiscus](https://www.willuhn.de/products/hibiscus/) plugin that synchronises your [Revolut Business](https://www.revolut.com/business/) account transactions and balances into Hibiscus via the official Revolut Business API.

## Requirements

- [Jameica](https://www.willuhn.de/products/jameica/) 2.6.0 or later
- [Hibiscus](https://www.willuhn.de/products/hibiscus/) 2.6.0 or later
- A **Revolut Business** account (not a personal Revolut account)
- A Revolut Business API application (created at [business.revolut.com](https://business.revolut.com) → API)

## Installation

1. Download `HibiscusRevolut.zip` from the [Releases](../../releases) page.
2. Copy or extract the zip into your Jameica plugins directory:
   - **Windows:** `%USERPROFILE%\.jameica\plugins\`
   - **Linux/macOS:** `~/.jameica/plugins/`
3. Restart Jameica/Hibiscus.
4. The "Revolut Business" synchronisation backend is now available.

## Configuration

### Step 1 — Create a Revolut Business API App

1. Log in to [business.revolut.com](https://business.revolut.com).
2. Go to **Settings → API** (or **Developers → API**).
3. Create a new API application.
4. Note the **Client ID** and **Client Secret**.
5. Set a **Redirect URI** (e.g. `http://localhost`).

### Step 2 — Add a Bank Account in Hibiscus

1. In Hibiscus, open **Datei → Neues Konto** (or use the account wizard).
2. Choose **Revolut Business** as the synchronisation type.
3. Fill in the account details (name, currency, etc.).
4. In the synchronisation settings, enter:
   - `client_id` — your Revolut API Client ID
   - `client_secret` — your Revolut API Client Secret
   - `redirect_uri` — the redirect URI you registered (e.g. `http://localhost`)
   - `sandbox` — set to `true` to use the Revolut sandbox environment (optional)

### Step 3 — Authorize the Plugin

1. Start a synchronisation (**Strg+S** or the sync button).
2. A browser window opens with the Revolut authorization page.
3. Approve access in Revolut.
4. After authorization Revolut redirects to your redirect URI.
   Copy the `code` parameter value from the browser's address bar.
5. Paste the code into the `auth_code` field in the account's synchronisation settings.
6. Run the synchronisation again — the plugin exchanges the code for an access token and begins importing transactions.

Subsequent synchronisations happen automatically; the access token is refreshed silently.

## Usage

- Use the standard Hibiscus sync shortcut **Strg+S** or the toolbar sync button.
- By default, the first sync fetches the last 90 days of transactions.
- Subsequent syncs fetch only transactions since the last successful sync.
- If you want to re-sync a specific account from scratch, delete the `revolut.last_sync_date` meta value in the account settings and clear the `revolut.access_token`.

## Troubleshooting

| Problem | Solution |
|---------|----------|
| "client_id / client_secret nicht gesetzt" | Enter API credentials in account sync settings. |
| Browser does not open | Copy the authorization URL from the Hibiscus log and open it manually. |
| "Access Token abgelaufen" | Clear `revolut.access_token` in account settings and re-authorize. |
| No transactions imported | Check that the `revolut_account_id` setting matches the correct account. Leave blank to auto-detect. |
| Sandbox vs. production mismatch | Set `sandbox=true` when testing; remove or set to `false` for production. |

## License

[MIT](LICENSE)
