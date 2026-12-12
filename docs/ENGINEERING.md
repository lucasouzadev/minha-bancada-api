# Engineering guide

This repository is the Java half of [Minha Bancada](https://github.com/lucasouzadev/minha_bancada), a personal Pokémon TCG showcase. It models physical copies, deck boxes and daily market estimates. The browser renders the collection; this service owns the records and calculations.

## Start with one flow

Run the [local setup](../README.md#como-rodar), then open `/docs`. Create a box, add a card to the collection, move it into the box and refresh prices. `ApiIntegrationTest` exercises the same HTTP journey against embedded PostgreSQL with TCGdex responses controlled by the test.

```mermaid
flowchart TD
  Browser["Showcase / editor"] --> HTTP["REST controllers + admin filter"]
  HTTP --> Collection["Catalog, collection, deck boxes"]
  HTTP --> Pricing["Price refresh and valuation"]
  Collection --> DB["PostgreSQL + Flyway"]
  Pricing --> DB
  Pricing --> TCGdex["TCGdex HTTP client"]
```

## Decisions that can be inspected

| Decision | Purpose and trade-off | Evidence |
|---|---|---|
| Packages follow features | Catalog, collection, deckbox, pricing and valuation each keep their own domain/service/controller. A small project can be explored without navigating a separate global layer for every step. | [Main package](../src/main/java/io/github/lucasouzadev/minhabancada) |
| PostgreSQL and versioned migrations | Constraints protect quantities, foreign keys and one price per card/source/finish/day. Flyway runs in production and integration tests. | [Initial migration](../src/main/resources/db/migration/V1__esquema_inicial.sql) |
| Response records, not JPA entities | DTOs are assembled inside service transactions; `open-in-view` is disabled. Public item DTOs omit owner notes. | [Collection service](../src/main/java/io/github/lucasouzadev/minhabancada/collection/CollectionService.java), [configuration](../src/main/resources/application.yml) |
| A transaction per refreshed card | An upstream failure for one card does not discard the other updates. Repeating a refresh updates today's snapshot instead of adding another one. This is tested sequentially; overlapping refreshes are not a distributed job queue. | [Price service](../src/main/java/io/github/lucasouzadev/minhabancada/pricing/PriceUpdateService.java), [HTTP integration tests](../src/test/java/io/github/lucasouzadev/minhabancada/ApiIntegrationTest.java) |
| Separate totals per source/currency | EUR and USD are never added as one value. Unpriced copies and the oldest price date are exposed alongside each estimate. | [Valuation](../src/main/java/io/github/lucasouzadev/minhabancada/valuation/ValuationService.java), [pure calculation tests](../src/test/java/io/github/lucasouzadev/minhabancada/valuation/ValuationServiceTest.java) |
| Injected Clock and isolated HTTP client | Tests control dates and upstream responses; a passing domain test does not depend on the availability or current prices of an external service. | [MutableClock](../src/test/java/io/github/lucasouzadev/minhabancada/support/MutableClock.java), [client tests](../src/test/java/io/github/lucasouzadev/minhabancada/catalog/TcgdexClientTest.java) |
| One administrator | An API key fits a personal showcase. It is not a multi-tenant account system. Public reads and administrative reads are separate representations of the same routes. | [Admin filter](../src/main/java/io/github/lucasouzadev/minhabancada/security/AdminKeyFilter.java), [boundary tests](../src/test/java/io/github/lucasouzadev/minhabancada/security/PublicReadIntegrationTest.java) |

## Public and administrative reads

Anonymous callers see published boxes, loose cards, cards inside published boxes and their corresponding totals. Private notes are always omitted. Direct reads of a draft box or an item inside it return 404, including HEAD requests. A query parameter cannot grant access to drafts.

A valid `X-Admin-Key` also enables full GET/HEAD representations for the editor. A supplied but invalid key returns 401 rather than silently giving the caller a partial collection. API responses use `Cache-Control: no-store` so a shared HTTP cache cannot confuse administrative data with a public response. Frontends must also avoid persisting administrative responses in their own public caches.

Loose cards are intentionally public in this model. To keep a card off the showcase, put it in an unpublished box. There is no separate per-card publication flag in this release.

## Data model

```mermaid
erDiagram
  catalog_card ||--o{ collection_item : describes
  deck_box o|--o{ collection_item : contains
  deck_box ||--o{ deck_box_tag : has
  catalog_card ||--o{ price_snapshot : prices
```

Deleting a deck box leaves its cards loose; deleting a collection item removes owned copies, not the catalog identity or market history. This matters because loose cards appear in the public showcase.

## What tests prove

`./mvnw verify` runs unit, client and HTTP integration tests. Embedded PostgreSQL applies the actual Flyway migration; the upstream TCGdex dependency is mocked or served by `MockRestServiceServer`. The suite covers validation, ownership counts, box movement, daily price history, idempotent same-day refresh, partial upstream failure, currency totals, admin credentials and public read boundaries.

The [CI workflow](../.github/workflows/ci.yml) also builds the Docker image. Image build does not exercise the browser, prove that a host is running the current commit, or validate today's live upstream payload. For those, record a separate smoke result and deployment SHA.

## Reading order

1. [API journey test](../src/test/java/io/github/lucasouzadev/minhabancada/ApiIntegrationTest.java): observable contract.
2. [CollectionService](../src/main/java/io/github/lucasouzadev/minhabancada/collection/CollectionService.java): how copies move between boxes.
3. [PriceUpdateService](../src/main/java/io/github/lucasouzadev/minhabancada/pricing/PriceUpdateService.java) and [ValuationService](../src/main/java/io/github/lucasouzadev/minhabancada/valuation/ValuationService.java): history versus current estimate.
4. [PublicReadIntegrationTest](../src/test/java/io/github/lucasouzadev/minhabancada/security/PublicReadIntegrationTest.java): public/private behavior.

See [MVP status](MVP_STATUS.md) for checked and pending delivery evidence, and [contributing](../CONTRIBUTING.md) to run or change the project.
