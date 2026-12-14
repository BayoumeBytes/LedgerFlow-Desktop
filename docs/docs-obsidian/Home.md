---
title: LedgerFlow documentation
tags: [ledgerflow, documentation]
---

# LedgerFlow documentation

LedgerFlow is a company-scoped finance, customer, invoicing, payments, inventory, and reporting application. This vault is intentionally small: the graph contains only the major documentation areas, while the detail stays inside those pages.

## Read in this order

1. [[01 - Application overview]] — what the product does and how a user moves through it.
2. [[02 - Functionalities]] — the business capabilities and their rules.
3. [[03 - Statement workflow]] — a complete example from customer selection to PDF output.
4. [[04 - Code guide]] — important classes, functions, responsibilities, and usage.
5. [[05 - Development guide]] — repository structure, API, platforms, and Gradle commands.

## Graph design

These five pages are the intended top-level graph. Source files are linked with normal Markdown links, so they remain easy to open without becoming extra Obsidian graph nodes. The result is a graph that shows the relationships between product documentation areas instead of a dot for every class or function.

## Repository entry points

- Shared application: [`shared/src`](../../shared/src)
- API contract: [`openapi.json`](../../openapi.json)
- Existing engineering notes: [`docs/FRONTEND_STRUCTURE.md`](../FRONTEND_STRUCTURE.md), [`docs/REGISTRATION.md`](../REGISTRATION.md), [`docs/CORRECTIONS.md`](../CORRECTIONS.md)
