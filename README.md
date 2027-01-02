# E-Bank microservices

Spring Boot / Angular E-Bank sample with a Discord bot that can answer client questions about credit requests.

## Services and ports

| Module | Port | Purpose |
|---|---|---|
| `config-service` | 8888 | Spring Cloud Config Server (`config-repo/`) |
| `discovery-service` | 8761 | Eureka |
| `gateway-service` | 9999 | Spring Cloud Gateway (routes `/EBANK-SERVICE/**`, `/CREDIT-SERVICE/**`, `/api/discord/**`, ...) |
| `customer-service` | 8056 | Customers REST + MCP (`/mcp`) |
| `ebank-service` | 8057 | Accounts REST + MCP (`/mcp`), internal read-only statement feed |
| `releve-service` | 8061 | Monthly bank statements REST + PDF (`/statements/**`), Spring Batch job |
| `credit-service` | 8059 | Credits REST, client notifications (`/notifications`), Discord linking REST (`/api/discord/**`), MCP (`/mcp`) |
| `analytics-service` | 8060 | Kafka Streams analytics REST (`/analytics/**`) |
| `ebank-bot` | 8058 | Discord bot (JDA) + AI agent |
| `angular-frontend` | 4200 | Angular UI |
| Keycloak | 8180 | Realm `ebank-app-realm` |
| PostgreSQL `credit-db` | 5433 | `credit_db` database |
| PostgreSQL `customer-db` | 5434 | `customer_db` database |
| PostgreSQL `ebank-db` | 5435 | `ebank_db` database |
| PostgreSQL `releve-db` | 5436 | `releve_db` database |
| Kafka | 9092 | Compose service |

## Prerequisites

- Java 21+ (project targets Java 21).
- Docker Desktop running (the only Docker daemon to use).
- Node.js + npm for Angular.
- A Discord application/bot (below).

## 1. Environment variables

Copy `.env.example` to `.env` at the repository root:

```bash
cp .env.example .env
```

Fill in:

| Variable | Meaning |
|---|---|
| `OPENROUTER_API_KEY` | LLM API key used by `ebank-bot` |
| `DISCORD_BOT_TOKEN` | Discord bot token (Discord Developer Portal → Bot → Reset Token) |
| `BOT_CLIENT_ID` | Keycloak client used by the bot for client-credentials calls (default `ebank-bot`) |
| `BOT_CLIENT_SECRET` | Secret of that Keycloak client |
| `RELEVE_CLIENT_ID` | Keycloak confidential client used by `releve-service` (default `releve-service`) |
| `RELEVE_CLIENT_SECRET` | Secret of that Keycloak client |

`.env` is gitignored. Never commit real tokens or secrets. The bot loads `.env` from either the repository root or `ebank-bot/`; Docker Compose reads `.env` for its variable substitutions, including `RELEVE_CLIENT_SECRET`.

## 2. Keycloak: realm import, service roles and clients

`docker compose up -d` mounts `./keycloak` into Keycloak's import directory and starts with `--import-realm`. On a fresh Keycloak volume, `keycloak/ebank-app-realm.json` creates realm `ebank-app-realm` with roles `CLIENT`, `CONSEILLER`, `BOT`, `RELEVE_SERVICE`, the public `ebank-angular` client, and three fixed-UUID demo users:

| Username | Role | Local demo password | Name | Email |
|---|---|---|---|---|
| `client1` | `CLIENT` | `client1-demo` | Client Un | `client1@ebank.test` |
| `client2` | `CLIENT` | `client2-demo` | Client Deux | `client2@ebank.test` |
| `conseiller1` | `CONSEILLER` | `conseiller1-demo` | Conseiller Un | `conseiller1@ebank.test` |

These are synthetic local demo credentials only. The realm JSON contains no bot client secret. On a machine that already has a `keycloak_data` volume, the existing realm is kept and not re-imported, including any changed user passwords. Restarting Keycloak does not reset passwords to the values above.

If a demo login fails with `invalid_user_credentials`, reset the demo passwords through the Keycloak Admin API (or remove the `keycloak_data` volume to re-import the realm):

```bash
ADMIN_TOKEN=$(curl -sf -X POST http://localhost:8180/realms/master/protocol/openid-connect/token \
  -H 'Content-Type: application/x-www-form-urlencoded' \
  --data-urlencode 'client_id=admin-cli' \
  --data-urlencode 'username=admin' \
  --data-urlencode 'password=admin' \
  --data-urlencode 'grant_type=password' \
  | python3 -c 'import json,sys; print(json.load(sys.stdin)["access_token"])')

for spec in \
  'bf5a5512-f992-46bb-8288-73a0960597d2:client1-demo' \
  '91a14946-9489-4dea-af0e-1945820e2454:client2-demo' \
  'a9d8960b-70e1-4eb1-b3e4-3fb49214bd0a:conseiller1-demo'; do
  id=${spec%%:*}
  password=${spec#*:}
  curl -sf -X PUT "http://localhost:8180/admin/realms/ebank-app-realm/users/$id/reset-password" \
    -H "Authorization: Bearer $ADMIN_TOKEN" \
    -H 'Content-Type: application/json' \
    -d "{\"type\":\"password\",\"value\":\"$password\",\"temporary\":false}"
done
```

The reset above sets `client1`/`client2`/`conseiller1` back to the documented local demo passwords. Keycloak only stores password hashes, so previously changed passwords cannot be recovered. Log in with the username or email and type the password manually (browser autofill may keep an old password). A Keycloak user that is not linked to a customer can still authenticate, but customer/account/statement calls return `404`; link the user to a customer as described in section 6.

After Keycloak is ready, create/update the confidential bot client with the script:

```bash
set -a; source .env; set +a
KEYCLOAK_URL=http://localhost:8180 \
KEYCLOAK_REALM=ebank-app-realm \
KEYCLOAK_ADMIN=admin \
KEYCLOAK_ADMIN_PASSWORD=admin \
./keycloak/setup-bot-client.sh
```

The script is idempotent and:

- ensures realm role `BOT` exists;
- creates/updates confidential client `BOT_CLIENT_ID` (`ebank-bot` by default) with service accounts/client-credentials enabled and standard/direct-access flows disabled;
- assigns `BOT` to the client's service account;
- uses `BOT_CLIENT_SECRET` from the environment (updates the client secret when provided). If no secret is provided on first creation, it generates one and prints it; put that value in `.env` as `BOT_CLIENT_SECRET`.

Existing clients (`ebank-angular`, etc.) and existing roles (`CLIENT`, `CONSEILLER`) are not modified.

Create/update the confidential `releve-service` client the same way:

```bash
set -a; source .env; set +a
KEYCLOAK_URL=http://localhost:8180 \
KEYCLOAK_REALM=ebank-app-realm \
KEYCLOAK_ADMIN=admin \
KEYCLOAK_ADMIN_PASSWORD=admin \
./keycloak/setup-releve-client.sh
```

The script is idempotent and:

- ensures realm role `RELEVE_SERVICE` exists;
- creates/updates confidential client `RELEVE_CLIENT_ID` (`releve-service` by default) with service accounts/client-credentials enabled, standard/direct-access flows disabled, and no browser/redirect flows;
- assigns `RELEVE_SERVICE` to the client's service account so its client-credentials token can call the internal Ebank statement endpoints;
- uses `RELEVE_CLIENT_SECRET` from the environment (updates the secret when provided). If omitted on first creation it generates one and prints it; put it in `.env` as `RELEVE_CLIENT_SECRET`.

## 3. Create the Discord bot

1. Go to the [Discord Developer Portal](https://discord.com/developers/applications) → **New Application**.
2. Open **Bot** → **Reset Token** and put the token in `.env` as `DISCORD_BOT_TOKEN`.
3. On the **Bot** page, enable **Message Content Intent** (Privileged Gateway Intents). The bot requests `GUILD_MESSAGES`, `DIRECT_MESSAGES` and `MESSAGE_CONTENT`.
4. Open **OAuth2 → URL Generator**: select scopes `bot` and `applications.commands`, and permissions **Send Messages** and **Read Message History**. Open the generated URL and invite the bot to your server.
5. On startup `ebank-bot` registers the global slash command `/link` with a required string option `code`. Global commands can take a few minutes to appear in Discord.

## 4. Start the system

### Everything in Docker Compose

```bash
# builds and starts config-service, discovery-service, gateway-service,
# customer-service, ebank-service, releve-service, credit-service, analytics-service,
# ebank-bot, angular-frontend, plus keycloak, credit-db, customer-db, ebank-db,
# releve-db and kafka
docker compose up -d --build

# check health
docker compose ps
```

The services read their centralized defaults from `config-repo/` through `config-service`; Compose environment variables override container hostnames (`config-service`, `discovery-service`, `keycloak`, `credit-db`, `customer-db`, `ebank-db`, `releve-db`, `kafka`). Kafka is reachable on `localhost:9092` from the host and `kafka:19092` from containers. The frontend is served at http://localhost:4200 by nginx.

Run the Keycloak bot-client and releve-client scripts once Keycloak answers on 8180 (see section 2), then make sure `RELEVE_CLIENT_SECRET` is in `.env` and recreate `releve-service` if needed. On a fresh Keycloak volume, `ebank-bot` keeps retrying until the bot client exists, or you can run `docker compose up -d ebank-bot` after the script.

### Bank statements service (`releve-service`)

`releve-service` owns its PostgreSQL database `releve-db` (`releve_db`, host port `5436`, database/user `releve`) and runs on port `8061`. It is configured by `config-repo/releve-service.properties` and the `RELEVE_*` environment variables. It reads Ebank data only through the internal read-only endpoints `GET /internal/statements/accounts` and `GET /internal/statements/accounts/{accountId}`, which require role `RELEVE_SERVICE`. Ebank computes the opening/closing balance and month operations in one `REPEATABLE_READ` read-only transaction, using `Africa/Casablanca` month boundaries (`[start, next month start)`). The service uses its Keycloak client-credentials token for Ebank Feign calls, while calls to `customer-service /customers/me` forward the logged-in user's JWT.

### Locally (without building images)

```bash
# 1. Infrastructure (Docker Desktop)
docker compose up -d keycloak credit-db customer-db ebank-db releve-db kafka
# optional: start config-service and enable the config client on each service
# (cd config-service && ./mvnw spring-boot:run; export SPRING_CLOUD_CONFIG_ENABLED=true)

# 2. Backend (start in this order; discovery and gateway first)
cd discovery-service && ./mvnw spring-boot:run
cd gateway-service   && ./mvnw spring-boot:run
cd credit-service    && ./mvnw spring-boot:run
cd customer-service  && ./mvnw spring-boot:run
cd ebank-service     && ./mvnw spring-boot:run
cd releve-service    && ./mvnw spring-boot:run
cd analytics-service && ./mvnw spring-boot:run
cd ebank-bot         && ./mvnw spring-boot:run

# 3. Frontend
cd angular-frontend && npm install && npm start
```

`ebank-bot` connects to the three MCP servers (`customer-service` 8056, `ebank-service` 8057, `credit-service` 8059) eagerly at startup and authenticates with its Keycloak client-credentials token, so those services and Keycloak must be up and `BOT_CLIENT_SECRET` configured before starting the bot.

For a clean local Keycloak start after removing the realm volume, Keycloak re-imports `keycloak/ebank-app-realm.json`; re-run `keycloak/setup-bot-client.sh` and `keycloak/setup-releve-client.sh` to create the service clients. Locally, run `releve-service` with `RELEVE_CLIENT_ID=releve-service` and `RELEVE_CLIENT_SECRET` exported (or in `.env`), and `RELEVE_KEYCLOAK_TOKEN_URL=http://localhost:8180/realms/ebank-app-realm/protocol/openid-connect/token` (the default).

### Triggering statements and checking the Angular page

1. Get a `CONSEILLER` token for `conseiller1` (`conseiller1-demo`) and trigger the demo month `2026-11` through the gateway:

```bash
TOKEN=$(curl -sf -X POST http://localhost:8180/realms/ebank-app-realm/protocol/openid-connect/token \
  -H 'Content-Type: application/x-www-form-urlencoded' \
  --data-urlencode 'client_id=ebank-angular' \
  --data-urlencode 'username=conseiller1' \
  --data-urlencode 'password=conseiller1-demo' \
  --data-urlencode 'grant_type=password' \
  | python3 -c 'import json,sys; print(json.load(sys.stdin)["access_token"])')

curl -sS -X POST "http://localhost:9999/RELEVE-SERVICE/statements/jobs?month=2026-11" \
  -H "Authorization: Bearer $TOKEN"
```

The response contains the batch `executionId`, `month` and `COMPLETED` status. Only past months in `yyyy-MM` format are accepted (current and future months return 400). Each account with at least one operation in the Casablanca month gets one statement row plus its operation lines; accounts with no operation in that month get none.

2. Log in to http://localhost:4200 as `client1` (`client1-demo`) or `client2` (`client2-demo`) and open **Mes relevés** in the navbar. Statements are grouped by account and month. The seeded demo data for `2026-11` is:

| Client | Demo account ID | Opening | Total credits | Total debits | Closing |
|---|---|---|---|---|---|
| `client1` | `10000000-0000-4000-8000-000000000001` | `620.00` | `250.00` | `120.75` | `749.25` |
| `client2` | `10000000-0000-4000-8000-000000000002` | `950.00` | `300.00` | `125.75` | `1124.25` |

Click **Voir** on a month to see the opening/closing balances, totals and operation lines; the detail panel has **Télécharger le PDF**. The demo accounts have operations before, during and after November 2026 so the opening/closing formula is visible. Existing seeded accounts (which have no operations) keep their balances and produce no statement for `2026-11`.

3. API endpoints exposed through the gateway:

| Method | Gateway path | Role | Purpose |
|---|---|---|---|
| `POST` | `/RELEVE-SERVICE/statements/jobs?month=yyyy-MM` | `CONSEILLER` | Run the statement batch for a past month |
| `GET` | `/RELEVE-SERVICE/statements` | `CLIENT` | List the logged-in client's statements (identity from JWT only) |
| `GET` | `/RELEVE-SERVICE/statements/{id}` | `CLIENT` | Statement detail with operations; another client's statement returns 403 |
| `GET` | `/RELEVE-SERVICE/statements/{id}/pdf` | `CLIENT` | Download the statement PDF (also 403 for another client) |

Rerunning the job for the same month (repeat the `POST` above) starts a new job execution with a unique `runId`; statements whose `(account_id, month)` already exist are left untouched, and any missing statement for that month is created. A concurrent run for the same month is rejected with `409 Conflict`. A failed execution can be restarted from Spring Batch metadata without duplicating already written statements.

## 5. Test Discord linking

1. Open http://localhost:4200 and sign in as a `CLIENT` user (for example `client1`).
2. On **Accounts**, click **Link Discord**. The backend returns a random one-time code valid for **5 minutes**.
3. In Discord, run `/link code:<code>`. The reply is ephemeral (only visible to you). The Discord user id is taken from the Discord interaction, never typed by the user or chosen by the model.
4. Reload **Accounts** to see the linked Discord ID. Click **Unlink Discord** to remove the link.
5. Ask the bot a question in Discord (for example about your credit requests). Unlinked users get instructions to link from Angular and no client tools are exposed.

Link codes are stored only as SHA-256 hashes and consumed with a single atomic `UPDATE ... WHERE usedAt IS NULL AND expiresAt > now`, so a code cannot be used twice. Failed link attempts are limited to 5 per Discord user per 15 minutes. One Keycloak client (`sub` from the JWT) maps to one Discord account and vice versa.

## 6. Keycloak users and bank customers

- `Customer` has a unique `keycloakSub` field holding the Keycloak user `sub` (the same identifier used by credit requests).
- `customer-service` seeds two customers linked to the demo Keycloak users: customer `1` = `Client Un` / `client1@ebank.test` / `bf5a5512-f992-46bb-8288-73a0960597d2`, customer `2` = `Client Deux` / `client2@ebank.test` / `91a14946-9489-4dea-af0e-1945820e2454`. These UUIDs match the fixed user IDs in `keycloak/ebank-app-realm.json`.
- `ebank-service` seeds one `CURRENT` account for each demo client (customer ids `1` and `2`), plus two dedicated fictional statement demo accounts for `client1` (`10000000-0000-4000-8000-000000000001`) and `client2` (`10000000-0000-4000-8000-000000000002`) with operations before, during and after `2026-11`. Existing accounts are not given any operations.
- A `CONSEILLER` links or changes an existing customer's Keycloak link with `PUT /CUSTOMER-SERVICE/customers/{id}/keycloak-sub` and body `{"keycloakSub":"<sub>"}`. Customer creation (`POST /customers`) also accepts `keycloakSub` for a `CONSEILLER`. Customer creation ignores any supplied `id`; the MCP create tool also ignores `keycloakSub` and any supplied `id`.
- A `CLIENT` reads their linked customer with `GET /CUSTOMER-SERVICE/customers/me` (404 if not linked) and can only read their own `GET /customers/{id}`.
- `ebank-service` resolves the caller's Keycloak `sub` to the numeric customer id through `customer-service`. `GET /accounts`, `GET /accounts/{id}` and `GET /operations?accountId=...` return only the linked customer's data for a `CLIENT`; ownership is checked on each account/statement. A `CONSEILLER` still sees all accounts and operations. Account and operation creation remain `CONSEILLER`-only.
- This mapping is the prerequisite for joining numeric `customerId` accounts with `sub`-based credit requests in batch processing.

## 7. Credit decision notifications

- When an advisor accepts or refuses a credit request, `credit-service` publishes a `CreditDecisionEvent` to the Kafka topic `credit-decisions` after the decision transaction commits.
- The same service consumes the topic (`credit-notifications` consumer group) and stores one `credit_notification` row per decision event. `eventId` is unique, so duplicate event deliveries are ignored (the unique constraint also covers concurrent duplicates).
- `GET /CREDIT-SERVICE/notifications` returns only the logged-in `CLIENT`'s notifications.
- The Angular navbar shows a notification bell for `CLIENT`s. It polls every 3 seconds and deduplicates by `eventId`, so an event received multiple times still shows a single notification with the request reference, decision and reason.

## 8. Security model

- `/api/discord/link-code`, `GET /api/discord/link` and `DELETE /api/discord/link` require role `CLIENT`; the customer id is always `jwt.getSubject()`.
- `/api/discord/link` and `/api/discord/link/{discordUserId}` require role `BOT` (client-credentials token).
- `/mcp` and `/mcp/**` on `customer-service`, `ebank-service` and `credit-service` require a valid Keycloak JWT with role `BOT`. The bot's MCP client sends its cached client-credentials token in the `Authorization: Bearer ...` header; unauthenticated or non-`BOT` callers are rejected.
- Ebank internal statement endpoints `/internal/statements/**` require role `RELEVE_SERVICE` and are called only by `releve-service` with its cached client-credentials token. `releve-service` never uses that token for `customer-service`: `/customers/me` forwards the logged-in user's JWT, so client identity and isolation come from the JWT only.
- `releve-service` requires `CONSEILLER` to trigger jobs and `CLIENT` to read/list/download statements; queries derive the numeric customer id from `customer-service /customers/me` and return 403 when a `CLIENT` requests another customer's statement.
- The legacy unauthenticated `/chat` endpoint was removed; the AI agent only runs through the Discord path with the per-user tool allowlist.
- Customer listing/creation/linking, account creation and operation creation require role `CONSEILLER`. Linked `CLIENT`s can read their own customer, accounts and statements. `ebank-service` propagates the caller's JWT on Feign calls to `customer-service`.
- The bot looks up the linked client from `credit-service` on every message; there is no permanent bot-side link cache.
- The model only receives an explicit allowlist of client credit tools: `createCreditRequest`, `myCreditRequests`, `getCreditRequest`. Advisor-only and unscoped customer/account tools are not exposed.
- `customerId` is removed from the tool schema and injected in bot code from the backend lookup, so the model cannot pass another customer id.
- If the lookup returns 404 or fails, no tools are exposed and the bot replies with link instructions.
- Chat memory is keyed per Discord user and linked customer, and cleared on unlink or when the linked account changes.

## Tests

```bash
# credit-service
cd credit-service
./mvnw test

# customer-service
cd customer-service
./mvnw test

# ebank-service
cd ebank-service
./mvnw test

# releve-service
cd releve-service
./mvnw test

# ebank-bot
cd ebank-bot
./mvnw test

# Angular
cd angular-frontend
npm test -- --watch=false
```

`customer-service`, `ebank-service` and `releve-service` tests use an in-memory H2 database; `credit-service` integration tests need `credit-db` running on port 5433.

Statement-related tests cover: balance/totals calculation and per-operation `HALF_UP` rounding, `closing = opening + credits - debits` enforcement, Casablanca month boundaries and current/future month rejection, Ebank internal endpoint security and `REPEATABLE_READ` transaction, rerun idempotency (no duplicates, missing statement creation), failed run restart, concurrent run rejection (409), client isolation/403, separate service-token vs forwarded-user-JWT Feign configs, PDF content, and demo seed balances. Angular tests cover the statement service and the French **Mes relevés** page (grouping, detail totals/operations, PDF download).

Linking-related tests cover: valid code, expired code, reused code, concurrent single-use, wrong roles (CLIENT vs BOT), already-linked client/Discord account, rate limiting, unlink/lookup, customer-id injection, advisor-tool exclusion, unlinked/failed-lookup behaviour, and per-Discord-user memory clearing. Security tests cover `BOT`-only MCP access, role checks on customer/account/operation REST endpoints, Feign bearer-token propagation, bot token caching, and the MCP request customizer. Customer-mapping tests cover Keycloak `sub` linking/uniqueness, own-customer access, account filtering by resolved numeric customer id, statement ownership checks, and unlinked-client rejection. Notification tests cover event publication on decision, duplicate-event idempotency (existing event and unique-constraint race), client-only access to own notifications, and frontend deduplication of repeated events.
