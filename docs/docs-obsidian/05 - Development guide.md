---
title: Development guide
tags: [ledgerflow, development]
---

# Development guide

## Repository structure

```text
shared/src/app/                 application composition and navigation
shared/src/core/                network, preferences, models, shared UI
shared/src/features/<area>/     feature data, DTOs, presenters, view models, screens
shared/src@android/             Android implementations
shared/src@ios/                 iOS implementations
shared/src@jvm/                 desktop JVM implementations
androidApp/                     Android launcher
desktopApp/                     Desktop launcher and packaging
iosApp/                         Xcode host for the shared framework
openapi.json                    backend API contract
```

## Data flow

```text
Compose screen
  → ViewModel or presenter
  → feature repository
  → shared Ktor client and session cookie
  → REST API /api/v1
  → serializable DTO
  → UI state
```

Repositories are the HTTP boundary. View models coordinate loading and user actions. Screens render state and send events upward. The server owns authorization, accounting, totals, and persistence.

## API and session

The contract is [`openapi.json`](../../openapi.json). The shared network implementation is under [`shared/src/core/network`](../../shared/src/core/network). Session cookies are persisted with platform-specific session stores. Appearance preferences are local; business records are not an offline database.

## Gradle modules

- `:shared` — common Compose UI, repositories, DTOs, and platform targets.
- `:androidApp` — Android application.
- `:desktopApp` — Compose Desktop application.
- `iosApp` — iOS host application.

## Useful commands

```bash
./gradlew projects
./gradlew :desktopApp:tasks --all
./gradlew :shared:compileKotlinJvm
./gradlew :desktopApp:run
./gradlew :desktopApp:hotRun
./gradlew :desktopApp:hotReloadMain
```

`hotRun` starts the desktop app with Compose Hot Reload. `hotReloadMain` applies changes to a running app when the hot reload process is active. Use the Gradle tasks exposed by the current project; do not assume the older Kotlin Toolchain commands are still the active build path.

## Change checklist

1. Find the screen and its view model.
2. Find the repository method and compare it with `openapi.json`.
3. Check DTO nullability, pagination, currency, version, and idempotency behavior.
4. Check workspace refresh callbacks if the change writes financial or stock data.
5. Update the relevant section of [[04 - Code guide]] when a public class or function changes.

For product behavior, read [[01 - Application overview]] and [[02 - Functionalities]].
