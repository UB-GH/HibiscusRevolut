# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## Project Overview

HibiscusRevolut is a plugin for [Hibiscus](https://www.willuhn.de/products/hibiscus/) (a Java/SWT banking app built on the [Jameica](https://www.willuhn.de/products/jameica/) framework) that syncs Revolut Business account transactions and balances via the Revolut Business REST API.

## Build Commands

```bash
# First-time only: download Maven Resolver bootstrap JAR
ant -f build/build.xml bootstrap

# Standard build (resolve deps, compile, jar, zip)
ant fast

# Clean build outputs
ant clean
```

Build output: `build/HibiscusRevolut.zip` — extract into `~/.jameica/plugins/` to install.

The project expects `../jameica` and `../hibiscus` as sibling checkouts (see `build/build.properties`).

## Architecture

The plugin follows the standard Jameica/Hibiscus synchronisation plugin pattern, modelled after [SyncusGnampfus](https://github.com/gnampf1/SyncusGnampfus).

**Package:** `de.beierlein.hibiscusrevolut`

**Key classes and their roles:**

| Class | Role |
|-------|------|
| `Plugin` | Jameica plugin entry point, extends `AbstractPlugin` |
| `RevolutSynchronizeBackend` | Registered as the "Revolut Business" sync backend; declares per-account config fields |
| `RevolutSynchronizeJob` | Marker interface; ties our jobs to our backend |
| `RevolutSynchronizeJobKontoauszug` | Executes the sync: OAuth flow → token refresh → fetch transactions → import `Umsatz` records |
| `RevolutSynchronizeJobProviderKontoauszug` | Tells Hibiscus which jobs to create for a given account |
| `api/RevolutApiClient` | HTTP client wrapping the Revolut Business API (Java 11 `HttpClient`) |
| `api/RevolutToken` | OAuth token model |
| `api/RevolutAccount` | DTO for Revolut account JSON |
| `api/RevolutTransaction` | DTO for Revolut transaction JSON (including leg resolution) |

**Plugin discovery:** Jameica scans the JAR via `<classfinder>` in `plugin.xml` and auto-discovers `@Lifecycle`-annotated classes and `SynchronizeJobProvider` implementations.

**OAuth flow (one-time per account):**
1. User sets `client_id`, `client_secret`, `redirect_uri` in account sync settings.
2. First sync opens OS browser to Revolut authorization URL.
3. User pastes the returned `code` into the `auth_code` account setting.
4. Next sync exchanges code for tokens; tokens are stored via `konto.setMeta()`.
5. Subsequent syncs auto-refresh the token when it expires.

**Transaction deduplication:** Revolut transaction IDs (UUIDs) are stored in `Umsatz.gvCode`. Before inserting, the job loads all existing `gvCode` values for the account into a `Set` and skips any transaction already present.

## Revolut Business API

- Production: `https://b2b.revolut.com/api/1.0`
- Sandbox: `https://sandbox-b2b.revolut.com/api/1.0`
- Docs: https://developer.revolut.com/docs/guides/manage-accounts/
- Key endpoints: `GET /accounts`, `GET /transactions?from=&to=&count=`

## Hibiscus RMI Objects

All Hibiscus data objects (`Konto`, `Umsatz`) are RMI interfaces — every method throws `RemoteException`. Call `konto.getMeta(key, default)` / `konto.setMeta(key, value)` for per-account config storage. Use `Settings.getDBService()` to create new `Umsatz` objects.
