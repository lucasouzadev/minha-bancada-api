# minha-bancada-api

API em Java e Spring Boot para quem coleciona cartas Pokémon: você cadastra as cartas que tem,
guarda os decks em caixas, e a API busca o preço de cada carta todo dia e monta o histórico.
Assim dá para saber quanto vale a coleção inteira, ou só uma caixa, e como esse valor mudou.

Este é o servidor do projeto **minha_bancada**. O front (o mostruário 3D, com as caixas na
prateleira) vem do projeto [minha_bancada](https://github.com/lucasouzadev/minha_bancada) e vai
passar a consumir esta API numa próxima etapa.

![CI](https://github.com/lucasouzadev/minha-bancada-api/actions/workflows/ci.yml/badge.svg)

## Stack

| | |
|---|---|
| Linguagem | Java 21 |
| Framework | Spring Boot 4.2 (Web MVC, Data JPA, Validation, Actuator) |
| Banco | PostgreSQL, com migrations no Flyway |
| Cliente HTTP | `RestClient` do Spring |
| Documentação | OpenAPI / Swagger UI (springdoc) |
| Testes | JUnit 5, AssertJ, Mockito, MockMvc, `MockRestServiceServer` e PostgreSQL embutido |
| CI | GitHub Actions |

## Como rodar

Precisa de Java 21 e Docker (só para o banco).

```bash
docker compose up -d          # sobe o PostgreSQL na porta 5432
./mvnw spring-boot:run        # sobe a API em http://localhost:8080
```

- Documentação interativa: http://localhost:8080/docs
- Saúde da aplicação: http://localhost:8080/actuator/health

As variáveis `DB_URL`, `DB_USER`, `DB_PASSWORD`, `TCGDEX_URL`, `PRICES_CRON` e `CORS_ORIGINS`
trocam as configurações padrão (veja `src/main/resources/application.yml`).

### Testes

```bash
./mvnw verify
```

Os testes de integração sobem um PostgreSQL de verdade, embutido, sem precisar de Docker.
O Flyway roda as mesmas migrations de produção, então o esquema testado é o mesmo que vai ao ar.

## Exemplo de uso

```bash
# procurar uma carta no catálogo
curl "http://localhost:8080/api/catalog/search?name=charizard"

# criar uma caixa de deck
curl -X POST http://localhost:8080/api/deck-boxes -H 'Content-Type: application/json' -d '{
  "slug": "deck-fogo", "name": "Deck de Fogo", "widthMm": 80, "heightMm": 95, "depthMm": 70,
  "finish": "SATIN", "openMode": "BOOK", "innerColor": "#aa2200", "tags": ["fogo"], "published": true
}'

# colocar uma carta na coleção (o id é o da TCGdex)
curl -X POST http://localhost:8080/api/collection -H 'Content-Type: application/json' -d '{
  "cardId": "sv3pt5-6", "quantity": 2, "condition": "NEAR_MINT", "language": "pt", "finish": "HOLO"
}'

# guardar essa carta na caixa
curl -X PUT http://localhost:8080/api/deck-boxes/deck-fogo/cards/{itemId}

# buscar os preços agora (sem esperar a rotina diária) e ver o valor da caixa
curl -X POST http://localhost:8080/api/prices/refresh
curl http://localhost:8080/api/deck-boxes/deck-fogo/value
```

## Endpoints

| Método | Caminho | O que faz |
|---|---|---|
| GET | `/api/catalog/search?name=` | Busca cartas na TCGdex pelo nome |
| GET | `/api/catalog/{cardId}` | Dados de uma carta (busca na TCGdex na primeira vez e guarda) |
| GET | `/api/collection` | Lista a coleção. Filtros: `deckBoxId`, `loose=true` (só as soltas) |
| POST | `/api/collection` | Adiciona um lote de cópias |
| GET, PUT, DELETE | `/api/collection/{id}` | Lê, altera ou remove um lote |
| GET | `/api/collection/value` | Valor da coleção inteira |
| GET, POST | `/api/deck-boxes` | Lista (`published=true` para só as publicadas) ou cria caixas |
| GET, PUT, DELETE | `/api/deck-boxes/{slug}` | Lê, altera ou apaga uma caixa |
| GET | `/api/deck-boxes/{slug}/cards` | Cartas guardadas na caixa |
| PUT, DELETE | `/api/deck-boxes/{slug}/cards/{itemId}` | Guarda ou tira uma carta da caixa |
| GET | `/api/deck-boxes/{slug}/value` | Valor da caixa |
| GET | `/api/cards/{cardId}/prices?from=&to=` | Histórico de preços (padrão: últimos 90 dias) |
| POST | `/api/prices/refresh` | Roda a busca de preços na hora |

Os erros seguem o formato Problem Details (RFC 9457), com mensagens em português. Erros de
validação trazem o campo `campos` com o problema de cada campo.

## Arquitetura

Organizada por funcionalidade, não por camada técnica: cada pacote tem a entidade, o repositório,
o serviço e o controller da sua parte.

```
io.github.lucasouzadev.minhabancada
├── catalog     cartas do catálogo e o cliente da TCGdex
├── collection  a coleção: lotes de cópias, com estado, idioma e acabamento
├── deckbox     as caixas de deck do mostruário
├── pricing     leitura dos preços, histórico e a rotina diária
├── valuation   cálculo do valor de um conjunto de cartas
├── config      cliente HTTP, CORS e relógio
└── web         tratamento de erros
```

### Modelo de dados

```
catalog_card 1───* collection_item *───0..1 deck_box 1───* deck_box_tag
     │
     └──────1───* price_snapshot
```

- **catalog_card**: cópia local das cartas que aparecem na coleção, para não depender da TCGdex a cada leitura.
- **collection_item**: um lote de cópias iguais (mesma carta, estado, idioma e acabamento). Pode estar numa caixa ou solto.
- **deck_box**: a caixa do mostruário. Herda do `Drop` do minha_bancada as medidas em milímetros,
  o acabamento (fosco, acetinado, brilhante), a forma de abrir (tampa ou livro) e as cores internas.
  A lista de itens do `Drop` virou as cartas guardadas.
- **price_snapshot**: um preço por carta, fonte, acabamento e dia. Rodar a busca duas vezes no mesmo
  dia atualiza o valor em vez de duplicar (há uma restrição única no banco para isso).

## Preços

A fonte é a [TCGdex](https://tcgdex.dev), uma API pública e gratuita, sem chave. Cada carta vem
com preços de dois mercados:

| Fonte | Moeda | Campo usado |
|---|---|---|
| Cardmarket (Europa) | EUR | `trend` (ou `avg`) para normal e holo; `trend-holo` para reverse holo |
| TCGplayer (EUA) | USD | `marketPrice` (ou `midPrice`) da variante `normal`, `holofoil` ou `reverse-holofoil` |

Cada fonte tem a sua moeda, então o valor da coleção vem com um total por fonte. Somar euro com
dólar sem câmbio daria um número sem sentido. Cópias sem preço numa fonte entram como zero e são
contadas em `unpricedCopies`, para o front poder avisar.

A rotina diária (`DailyPriceJob`) roda às 6h de Brasília e só busca as cartas que estão na coleção.
Cada carta é gravada na sua própria transação: se a TCGdex falhar numa, as outras seguem e o
resultado informa quantas falharam.

Os preços são referência de mercado, não preço de venda garantido.

## Decisões

- **PostgreSQL + Flyway em vez de `ddl-auto`**: o esquema fica versionado e o Hibernate só valida (`ddl-auto: validate`).
- **PostgreSQL embutido nos testes**: testa no mesmo banco de produção sem exigir Docker de quem clona o projeto.
- **DTOs (records) nas respostas**: as entidades não saem da API, e o `open-in-view` fica desligado.
  Os serviços montam as respostas dentro da transação.
- **`Clock` injetado**: os testes controlam a data e simulam vários dias de preço.
- **TCGdex isolada num cliente próprio**: os testes de integração trocam o cliente por um mock e
  não dependem da rede; o cliente tem testes próprios com `MockRestServiceServer`.
- **Um usuário só, sem login, por enquanto**: o foco desta etapa é o domínio. Autenticação vem depois.

## Próximos passos

- Front: cópia do minha_bancada consumindo esta API, com as caixas no mostruário 3D e as cartas dentro.
- Login (Spring Security) e coleção por usuário.
- Arte das faces da caixa (hoje só medidas e cores).
- Conversão para real, para mostrar o valor da coleção em BRL.
- Trocas entre colecionadores.
