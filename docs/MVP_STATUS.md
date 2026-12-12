# MVP delivery status

Scope: a personal TCG collection API paired with the [web showcase](https://github.com/lucasouzadev/minha_bancada). This branch is a candidate for review, not a production release.

| Area | State | Evidence / limit |
|---|---|---|
| Public/admin read boundary | PASS in CI | HTTP regression tests for lists, direct reads, HEAD, notes, totals and cache policy in `PublicReadIntegrationTest` |
| Existing CRUD and price journey | PASS in CI | `ApiIntegrationTest`: real embedded PostgreSQL, controlled TCGdex responses |
| Local Maven verification | BLOCKED | Maven Central DNS resolution unavailable in the current workspace; parent POM could not be downloaded |
| CI build/tests and Docker | PASS on code commit | [Run 48906949215](https://github.com/lucasouzadev/minha-bancada-api/actions/runs/48906949215), commit `16bd1a0`: 42 tests and Docker build. Later commits contain documentation and templates. |
| Live TCGdex and non-empty production collection | NOT RUN | No write or price refresh against production during this work |
| Database backup restoration | NOT RUN | Requires an isolated operational database and a representative backup |
| Repository presentation | IMPLEMENTED | README entry paths, engineering guide, contribution guide |
| Deployment / release | NOT RUN | Owner reviews and merges coordinated API/web PRs before production validation |

## Compatibility and rollout

The routes and JSON field names are retained. Anonymous reads now enforce publication and redact notes; the paired editor must send its admin key on reads. Public loose cards remain visible. Responses are not HTTP-cacheable; the web's application cache must store only anonymous public data.

Review the API and web candidates together. Deploy the API before validating administrative reads in the updated frontend; public clients continue to use the same endpoints. Verify public reads, admin read/write, price refresh in a controlled test collection, and image/CORS behavior before marking the release complete. No production migration is introduced by this branch.
