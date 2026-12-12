# minha-bancada-api

[![CI](https://github.com/lucasouzadev/minha-bancada-api/actions/workflows/ci.yml/badge.svg)](https://github.com/lucasouzadev/minha-bancada-api/actions/workflows/ci.yml)
[![Licença: MIT](https://img.shields.io/badge/licen%C3%A7a-MIT-blue.svg)](LICENSE)
![Java 21](https://img.shields.io/badge/Java-21-orange)
![Spring Boot](https://img.shields.io/badge/Spring%20Boot-4-6db33f)

API em Java e Spring Boot para quem coleciona cartas Pokémon: você cadastra as cartas que tem,
guarda os decks em caixas, e a API busca o preço de cada carta todo dia e monta o histórico.
Assim dá para saber quanto vale a coleção inteira, ou só uma caixa, e como esse valor mudou.

Este é o servidor do projeto **minha_bancada**. O front (o mostruário 3D, com as caixas na
prateleira) está em [minha_bancada](https://github.com/lucasouzadev/minha_bancada)
([ao vivo](https://caixas-3d.vercel.app)) e consome esta API.

> **In English:** a Spring Boot REST API for a Pokémon TCG collection: cards, deck boxes, daily
> prices pulled from TCGdex and a value history per card, box and collection. Java 21,
> PostgreSQL with Flyway migrations, OpenAPI docs, problem-details errors (RFC 9457), an admin
> key guarding the write routes, and an integration suite that runs against a real embedded
> PostgreSQL. Interactive docs are served at `/docs`.

## Experimente e explore

- **Quero usar:** abra a [Minha Bancada](https://caixas-3d.vercel.app) ou a [coleção de demonstração](https://caixas-3d.vercel.app/?demo=1) do frontend candidato (o modo demo depende da publicação da PR web correspondente).
- **Quero avaliar o Java:** comece pelo [guia de engenharia](docs/ENGINEERING.md), com decisões, fluxo de dados e testes para inspecionar.
- **Quero rodar ou contribuir:** siga [Como rodar](#como-rodar) e o [guia de contribuição](CONTRIBUTING.md).
- **Quero conferir o estágio real:** veja [MVP status](docs/MVP_STATUS.md), que distingue implementação, testes e publicação.

## Stack

| | |
|---|---|
| Linguagem | Java 21 |
| Framework | Spring Boot 4.2 (Web MVC, Data JPA, Validation, Actuator) |
| Banco | PostgreSQL, com migrations no Flyway |
| Cliente HTTP | `RestClient` do Spring |
| Documentação | OpenAPI / Swagger UI (springdoc) |
| Deploy | Docker, Render e Neon (planos grátis) |
| Testes | JUnit 5, AssertJ, Mockito, MockMvc, `MockRestServiceServer` e PostgreSQL embutido |
| CI | GitHub Actions |

## Como rodar

Precisa de Java 21 e Docker (só para o banco).

```bash
docker compose up -d                      # sobe o PostgreSQL na porta 5432
ADMIN_KEY=dev ./mvnw spring-boot:run      # sobe a API em http://localhost:8080
```

`ADMIN_KEY` é a chave das rotas que gravam (veja [Chave de admin](#chave-de-admin)). Sem ela a
API sobe só para leitura.

- Documentação interativa: http://localhost:8080/docs
- Saúde da aplicação: http://localhost:8080/actuator/health

### Variáveis de ambiente

| Variável | Padrão | Para que serve |
|---|---|---|
| `DB_URL` | `jdbc:postgresql://localhost:5432/minha_bancada` | Endereço JDBC do banco |
| `DB_USER`, `DB_PASSWORD` | `minha_bancada` | Usuário e senha do banco |
| `DB_POOL_SIZE` | `5` | Conexões abertas com o banco |
| `ADMIN_KEY` | vazia (só leitura) | Chave das rotas que gravam |
| `PORT` | `8080` | Porta HTTP |
| `CORS_ORIGINS` | vazia | Endereços extras do front que podem chamar a API (separados por vírgula, `*` como curinga). O front local (`localhost:5173` e `4173`), `caixas-3d.vercel.app` e as prévias da Vercel já vêm liberados |
| `PRICES_CRON` | `0 0 6 * * *` | Horário da rotina de preços (`-` desliga) |
| `TCGDEX_URL` | `https://api.tcgdex.net/v2` | Endereço da TCGdex |

### Rodar com Docker

```bash
docker build -t minha-bancada-api .
docker run -p 8080:8080 -e ADMIN_KEY=dev \
  -e DB_URL=jdbc:postgresql://host.docker.internal:5432/minha_bancada minha-bancada-api
```

### Testes

```bash
./mvnw verify
```

Os testes de integração sobem um PostgreSQL de verdade, embutido, sem precisar de Docker.
O Flyway roda as mesmas migrations de produção, então o esquema testado é o mesmo que vai ao ar.

## Chave de admin

Sem chave, a leitura retorna apenas **caixas publicadas, cartas soltas e cartas em caixas publicadas**, sempre sem notas privadas. Um rascunho não pode ser lido por slug/ID nem incluído nos totais públicos. Cartas soltas são públicas; para guardar uma carta fora da vitrine, coloque-a em uma caixa não publicada.

A chave válida também habilita as leituras completas do editor (rascunhos e notas). Enviar chave inválida em uma leitura responde `401`. A API envia `Cache-Control: no-store`; um frontend deve guardar apenas dados públicos em seu cache de vitrine.

Gravar (`POST`, `PUT`, `PATCH` e `DELETE` em `/api/**`, incluindo
`POST /api/prices/refresh`) pede a chave de admin no cabeçalho `X-Admin-Key`:

- sem a chave, ou com a chave errada: `401`;
- se o servidor estiver sem `ADMIN_KEY`: `503`, a gravação fica desligada.

No `/docs`, o botão **Authorize** guarda a chave para testar as rotas que gravam.
É uma proteção simples para um único dono. O MVP é uma coleção de um único dono. Login e coleções por usuário pertencem à evolução posterior.

## Exemplo de uso

Use um banco de desenvolvimento descartável e inicie a API com `ADMIN_KEY=dev`.
O exemplo usa `curl` e `jq`. O ID de catálogo é da TCGdex e requer acesso à rede.

```bash
export ADMIN_KEY=dev
BASE=http://localhost:8080

curl -fsS "$BASE/api/catalog/swsh3-136"

curl -fsS -X POST -H "X-Admin-Key: $ADMIN_KEY" \
  -H 'Content-Type: application/json' "$BASE/api/deck-boxes" -d '{
  "slug": "deck-exemplo", "name": "Deck de exemplo", "widthMm": 80, "heightMm": 95,
  "depthMm": 70, "finish": "SATIN", "openMode": "BOOK", "published": true
}'

ITEM_ID=$(curl -fsS -X POST -H "X-Admin-Key: $ADMIN_KEY" \
  -H 'Content-Type: application/json' "$BASE/api/collection" -d '{
  "cardId": "swsh3-136", "quantity": 2, "condition": "NEAR_MINT", "language": "en", "finish": "NORMAL"
}' | jq -er .id)

curl -fsS -X PUT -H "X-Admin-Key: $ADMIN_KEY" "$BASE/api/deck-boxes/deck-exemplo/cards/$ITEM_ID"
curl -fsS -X POST -H "X-Admin-Key: $ADMIN_KEY" "$BASE/api/prices/refresh"
curl -fsS "$BASE/api/deck-boxes/deck-exemplo/value"
curl -fsS "$BASE/api/cards/swsh3-136/prices"
```

O refresh retorna quantas cartas foram atualizadas, ficaram sem preço ou falharam.
A consulta de valor mantém as fontes e moedas separadas. Para repetir o exemplo,
use uma nova caixa ou um banco de desenvolvimento vazio.

## Endpoints

| Método | Caminho | O que faz |
|---|---|---|
| GET | `/api/catalog/search?name=` | Busca cartas na TCGdex pelo nome |
| GET | `/api/catalog/{cardId}` | Dados de uma carta (busca na TCGdex na primeira vez e guarda) |
| GET | `/api/collection` | Lista a coleção. Filtros: `deckBoxId`, `loose=true` (só as soltas) |
| POST | `/api/collection` | Adiciona um lote de cópias |
| GET, PUT, DELETE | `/api/collection/{id}` | Lê, altera ou remove um lote |
| GET | `/api/collection/value` | Valor da coleção inteira |
| GET, POST | `/api/deck-boxes` | Lista caixas públicas (admin pode ler rascunhos) ou cria caixas |
| GET, PUT, DELETE | `/api/deck-boxes/{slug}` | Lê, altera ou apaga uma caixa |
| GET | `/api/deck-boxes/{slug}/cards` | Cartas guardadas na caixa |
| PUT, DELETE | `/api/deck-boxes/{slug}/cards/{itemId}` | Guarda ou tira uma carta da caixa |
| GET | `/api/deck-boxes/{slug}/value` | Valor da caixa |
| GET | `/api/cards/{cardId}/prices?from=&to=` | Histórico de preços (padrão: últimos 90 dias) |
| POST | `/api/prices/refresh` | Roda a busca de preços na hora |
| POST | `/api/admin/check` | Confere a chave de admin (204 se certa, 401 se não) |

Os erros seguem o formato Problem Details (RFC 9457), com mensagens em português. Erros de
validação trazem o campo `campos` com o problema de cada campo.

## Publicar

A instância usada pelo front roda numa VPS, em Docker, com o mesmo `Dockerfile` deste repositório; a imagem funciona em qualquer host que rode contêineres e só precisa das variáveis de ambiente da tabela acima.

O caminho gratuito sugerido: a API no [Render](https://render.com) (Docker, plano grátis) e o
banco no [Neon](https://neon.tech) (PostgreSQL, plano grátis).

1. **Banco no Neon**: crie um projeto e pegue os dados de conexão. A API usa o formato JDBC,
   com usuário e senha separados:
   - `DB_URL` = `jdbc:postgresql://HOST/BANCO?sslmode=require`
   - `DB_USER` e `DB_PASSWORD` = o usuário e a senha do Neon

   As tabelas são criadas pelo Flyway na primeira subida.
2. **API no Render**: crie um *Web Service* a partir deste repositório, com runtime Docker e plano
   Free (ou use o `render.yaml` como Blueprint). Configure as variáveis acima, mais `ADMIN_KEY`
   com uma chave longa e aleatória, e o health check em `/actuator/health`. Cada push na `main`
   publica de novo.
3. **Preços todo dia**: o Render grátis dorme depois de uns 15 minutos sem visitas, então a rotina
   das 6h dentro da API pode não acontecer. A Action [Preços do dia](.github/workflows/prices.yml)
   acorda a API às 6h de Brasília e chama `POST /api/prices/refresh`. Ela precisa de dois secrets
   no repositório (*Settings > Secrets and variables > Actions*):
   - `API_URL`: o endereço do serviço no Render, sem barra no fim
   - `ADMIN_KEY`: a mesma chave configurada no Render

   Também dá para rodar na hora em *Actions > Preços do dia > Run workflow*.

4. **Sem espera para acordar** (opcional): o primeiro acesso depois de a API dormir demora (a JVM
   sobe do zero). A Action [Manter acordada](.github/workflows/keep-alive.yml) chama
   `/actuator/health/liveness` a cada 10 minutos, das 7h à meia-noite de Brasília, com o mesmo secret
   `API_URL`. Essa rota não consulta o banco, então o Neon continua dormindo quando ninguém usa.
   Ela só roda com a variável do repositório `KEEP_ALIVE=sim`, porque as 750 horas grátis do Render
   são da conta inteira: acordada 17h por dia, esta API gasta umas 530 delas, e se acabarem o Render
   pausa todos os serviços grátis da conta até o mês seguinte. O agendamento do GitHub pode atrasar e
   para depois de 60 dias sem commits. Para garantir de vez, só o plano pago do Render, que não dorme.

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
├── security    chave de admin das rotas que gravam
├── config      cliente HTTP, CORS, OpenAPI e relógio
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
- **Partida rápida no Docker (CDS + JIT leve)**: o plano grátis do Render tem pouquíssima CPU e a API levava
  ~2 min para subir. A imagem extrai o jar, faz uma rodada de treino sem banco que grava as classes
  carregadas (`app.jsa`, Class Data Sharing) e roda com `-XX:TieredStopAtLevel=1`. Num núcleo, a partida
  caiu de ~13 s para ~4 s.
- **PostgreSQL embutido nos testes**: testa no mesmo banco de produção sem exigir Docker de quem clona o projeto.
- **DTOs (records) nas respostas**: as entidades não saem da API, e o `open-in-view` fica desligado.
  Os serviços montam as respostas dentro da transação.
- **`Clock` injetado**: os testes controlam a data e simulam vários dias de preço.
- **TCGdex isolada num cliente próprio**: os testes de integração trocam o cliente por um mock e
  não dependem da rede; o cliente tem testes próprios com `MockRestServiceServer`.
- **Um usuário só, com chave de admin em vez de login, por enquanto**: o foco desta etapa é o
  domínio. A chave impede que qualquer um grave na API publicada; autenticação de verdade vem depois.
- **Sem chave configurada, só leitura**: esquecer a `ADMIN_KEY` deixa a API fechada para gravação,
  não aberta.

## Próximos passos

- ~~Front consumindo esta API~~ (feito: [minha_bancada](https://github.com/lucasouzadev/minha_bancada)).
- Domínio próprio e HTTPS gerenciado para a instância de produção.
- Login (Spring Security) e coleção por usuário.
- Arte das faces da caixa (hoje só medidas e cores).
- Conversão para real, para mostrar o valor da coleção em BRL.
- Trocas entre colecionadores.

## Autoria

Projeto pessoal de **Lucas Souza**, desenvolvido com apoio de IA. As decisões, os limites e as evidências de validação ficam documentados no repositório para que outras pessoas possam avaliar e reproduzir o trabalho.

## Licença

[MIT](LICENSE) © 2026 Lucas Souza.
