# Contributing to Minha Bancada API

This is a personal project by Lucas Souza, built with AI assistance. Small, reviewable fixes and clear reproductions are welcome. The paired [web repository](https://github.com/lucasouzadev/minha_bancada) uses this API; changes to a response must consider both consumers.

## Local setup

Use JDK 21 and the checked-in Maven wrapper. Docker is only needed for the development database, not for the embedded PostgreSQL integration suite. On Unix, run the tests as a regular user (PostgreSQL cannot initialize as root).

```bash
docker compose up -d
ADMIN_KEY=local-only ./mvnw spring-boot:run
```

Open `http://localhost:8080/docs`. Use only disposable local data. Do not copy production admin keys into source, examples, issues, logs or screenshots. The example key above is only for local development.

## Validate a change

```bash
./mvnw -B verify
git diff --check
```

The Maven suite needs dependency access on the first run and downloads embedded PostgreSQL. Domain tests control TCGdex responses and dates; they should not call the public service. For a container change, also build the Dockerfile locally if Docker is available.

Choose a regression test that describes the observable bug: HTTP tests for a contract/security boundary, pure tests for valuation, and client tests for provider parsing. When changing a schema, add a new Flyway migration; do not rewrite a migration already applied to a database.

## A useful issue or PR

For a bug, include the endpoint, a minimal request, expected/actual behavior, commit or release, and whether it happens locally or on a deployed host. Remove credentials and private collection contents. For a proposal, explain the user's task and the trade-off; a showcase for one owner is the current scope.

A PR should describe the behavior change, test commands and results, any frontend compatibility requirement, and limitations not tested. Separate a successful build from a deployment and from a smoke test against that deployment. UI screenshots belong in the paired web PR.

Potential security reports should use GitHub's private “Report a vulnerability” channel if it is enabled for this repository. If it is unavailable, do not publish an exploit or credentials in an issue; request a private reporting channel from the maintainer without including sensitive details.

Code is licensed under [MIT](LICENSE). Market prices are estimates from the configured data provider; test fixtures must not be presented as live financial values.
