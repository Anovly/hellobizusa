# HelloBizUSA

A local-business directory with an AI guide, owner portal, admin portal and website-development services.

| Part | Technology |
|---|---|
| Web app (`frontend/`) | React 19, Vite, Bootstrap 5, Bootstrap Icons, plain CSS and JavaScript |
| API (`backend/`) | Java 21, Spring Boot 3.4, Spring AI 1.0, Spring Data JPA / Hibernate, Spring Security (JWT), Spring Modulith, Flyway |
| Database | PostgreSQL 16 + pgvector (Neon in staging and production) |
| AI | OpenAI `gpt-4o-mini` + `text-embedding-3-small` through Spring AI (RAG, structured output, chat memory, advisors, tools) |
| Hosting | Cloudflare Pages (web), Cloudflare Containers + Worker (API), Cloudflare R2 (photos and videos), Neon (database) |
| CI/CD | GitHub Actions: tests on every push, staging on `main`, production on a GitHub Release |

---

## 1. What's inside

```
hellobizusa-app/
├─ backend/                Spring Boot API (one app, eight modules)
│  ├─ src/main/java/com/hellobizusa/
│  │  ├─ shared/           security (JWT), storage (disk / R2), errors, rate limiter, event contracts
│  │  ├─ identity/         owner + admin accounts, email/phone codes, plans, plan switching
│  │  ├─ directory/        businesses, photos/video, coupons, admin review, outreach call list, CSV import
│  │  ├─ reviews/          1–5 star ratings (one per device, stars shown from 3 ratings)
│  │  ├─ assistant/        AI guide: RAG over listings, chat memory, structured answers, AI Listing Builder
│  │  ├─ webdev/           website packages + AI business-analyst intake
│  │  ├─ requests/         numbered requests (HB-2026-00001), messages, "Completed" with a link
│  │  ├─ notifications/    admin alerts + emails, contact form, free AI Visibility Score requests
│  │  └─ insights/         business metrics (registered businesses, ratings, open requests)
│  ├─ src/main/resources/
│  │  ├─ application.yml   all settings (env variables for anything secret or per-environment)
│  │  ├─ db/migration/     Flyway SQL (V1–V7; V7 = 74 seed listings)
│  │  └─ prompts/          system prompts for the AI guide and the business analyst
│  ├─ src/test/            unit tests, module-boundary test, Testcontainers integration test
│  └─ Dockerfile
├─ frontend/               React app (Vite)
├─ deploy/cloudflare/      Worker + Container config that runs the API on Cloudflare
├─ .github/workflows/      CI, deploy-staging, deploy-production
├─ docs/                   seed-listings.csv, bulk-import-template.csv
├─ compose.yaml            local Postgres+pgvector and Mailpit (test inbox)
└─ .env.example            every environment variable, explained
```

### "Microservices inside one app" (modular monolith)
Each folder under `com.hellobizusa` is a **module** with its own database schema (`identity`, `directory`, `reviews`,
`assistant`, `webdev`, `requests`, `notifications`). Modules talk to each other only through a small public API
interface (`DirectoryApi`, `IdentityApi`, ...) or through **events** (`shared/events/Events.java`) that are stored
in Postgres until handled (Spring Modulith event publication registry), so nothing is lost on a crash.
`ModularityTests` fails the build if one module reaches into another's internals. When you want real
microservices later, a module becomes its own Spring Boot app, and its events go over a message broker instead of in memory.

### Spring AI features used
- **ChatClient + advisors**: `HelloBizPromptAdvisor` (adds the visitor's state/city and rules to the system prompt),
  `SafeGuardAdvisor`, `MessageChatMemoryAdvisor`, `QuestionAnswerAdvisor` (RAG), `SimpleLoggerAdvisor`.
- **RAG**: every published listing is embedded into pgvector (`assistant.business_knowledge`), filtered by state.
- **Chat memory**: `JdbcChatMemoryRepository` (Postgres), last 20 messages per conversation.
- **Structured output**: answers are Java records (`BusinessAnswer`, `IntakeTurn`, `ListingDraft`), not free text.
  Recommended businesses are checked against the database, so the AI cannot invent a listing.
- **Tools**: `@Tool` directory search the model can call; optional **MCP server** (`MCP_ENABLED=true`).
- **ETL**: `JsoupDocumentReader` reads an owner's website for the AI Listing Builder (with an SSRF guard).
- **Observability**: Micrometer metrics and traces for every AI call, Prometheus endpoint, OpenTelemetry export.
- **Retries** on rate limits and timeouts (`spring.ai.retry`).

### Business rules built in
- Owners register with email + phone and confirm **both codes before** uploading, editing, sending a request,
  claiming a listing or switching plans (codes are valid for 30 minutes and are checked only on the server).
- Only **registered businesses** are published (legal name, state, registration number, entity type). No EIN is collected.
- **Passwords:** owners and admins can change their password (portal Profile / admin *My account*; owners also confirm
  email + phone codes) or use **Forgot password?** on the sign-in pages (codes to email and phone; team accounts without
  a phone use the email code). Any change signs the account out on all other devices and emails a security notice.
- Ratings are **1–5 stars only**. The count always shows; **stars appear from 3 ratings** (`MIN_REVIEWS_TO_SHOW_STARS`).
  One rating per device per business, max 20 per network per day, IP addresses stored only as hashes.
- Every owner action creates a **request number**, alerts the admins (portal bell + email to support@cofnets.com),
  and the owner sees status changes and the **"Completed" link** in their portal (plus an email).
- Listings the team adds from public sources are marked **"Listed from public sources"** with the source link and
  appear on the admin **Call list** so you can phone/email owners and invite them to claim the listing.
- Ownership labels (women-owned, Black-owned, **Habesha-owned**, ...) are only set when the owner or a public source states them.
- Pricing: website packages first (one page $997, up to 5 pages $1,497, 6–10 pages $2,997, more than 10: contact us),
  each with our own request form (saved in Postgres) and a Stripe down-payment link. "AI Front Desk" and "Pro" are commented out in
  `frontend/src/pages/Pricing.jsx`; "AI chat on your website" is in Growth.

---

## 2. Install the tools (one time)

| Tool | Why | Get it |
|---|---|---|
| Git | version control | https://git-scm.com |
| Java 21 (Temurin) | backend | https://adoptium.net (or IntelliJ: *File → Project Structure → SDK → Download JDK*) |
| IntelliJ IDEA (Community is fine) | backend IDE | https://www.jetbrains.com/idea |
| Node.js 22 LTS | frontend | https://nodejs.org |
| VS Code | frontend IDE | https://code.visualstudio.com |
| Docker Desktop | local Postgres, building the API image | https://www.docker.com/products/docker-desktop |
| Accounts | GitHub, Neon, Cloudflare, OpenAI, Stripe, an email provider (e.g. Resend), Twilio | |

---

## 3. Run it on your computer

### 3.1 Database (Docker)
```bash
cd hellobizusa-app
docker compose up -d          # Postgres 16 + pgvector on :5432, Mailpit inbox on http://localhost:8025
```
(Running the backend from IntelliJ also starts these automatically.)

### 3.2 Backend in IntelliJ
1. *File → Open* → choose the `hellobizusa-app` folder → *Trust Project* → *Load Maven Project* when asked
   (or right-click `backend/pom.xml` → *Add as Maven Project*). Let Maven download dependencies.
2. Set the project SDK to **Java 21**.
3. Copy `.env.example` to `.env` in the project root and fill in `OPENAI_API_KEY`, `ADMIN_EMAIL`, `ADMIN_PASSWORD`
   (the backend reads `.env` automatically). Use the run configuration **"HelloBizApplication (local)"** (in `.run/`).
4. Run it. On first start Flyway creates all schemas and loads the 74 seed listings, the admin account is created
   from `ADMIN_EMAIL` / `ADMIN_PASSWORD`, and the AI index is built (needs the OpenAI key).
5. Check: http://localhost:8080/api/stats · API docs: http://localhost:8080/swagger-ui.html ·
   health and metrics: http://localhost:8081/actuator/health, http://localhost:8081/actuator/prometheus

Verification codes appear in the IntelliJ console locally (`[DEV] email verification code ...`), and emails appear in
Mailpit at http://localhost:8025.

From a terminal instead: `cd backend && mvn spring-boot:run` (install Maven, or run `mvn -N wrapper:wrapper` once to add `./mvnw`).

### 3.3 Frontend in VS Code
VS Code can also run the backend: see `.vscode/launch.json` ("Full stack"), `.vscode/tasks.json` and `api.http`.

```bash
cd hellobizusa-app/frontend
npm install
npm run dev                    # http://localhost:5173  (calls the API through the Vite proxy)
```
Commit the generated `package-lock.json`. Accept the recommended VS Code extensions when asked.

### 3.4 Try the main flows
- Home → change state/city (logo becomes Hello Texas / Hello Dallas, colours change).
- Directory → Minority-owned → "Habesha-owned" chip.
- A business page → rate it (count shows, stars appear at 3 ratings).
- "Ask AI" button → ask "Ethiopian food in Phoenix".
- Website development → chat with the AI business analyst → "Send my website request".
- Register an owner → Add business (try the AI Listing Builder with a website) → codes from the console → Submit.
- `/admin/login` with your admin email → Businesses → Approve → the owner's request shows **Completed** with the link.

### 3.5 Tests
```bash
cd backend && mvn verify       # unit tests + module boundaries + integration test (needs Docker running)
cd frontend && npm run build   # production build check
```
Module diagrams are written to `backend/target/spring-modulith-docs`.

---

## 4. GitHub

```bash
cd hellobizusa-app
git init && git add . && git commit -m "HelloBizUSA first version"
git branch -M main
git remote add origin https://github.com/<your-account>/hellobizusa.git
git push -u origin main
```
Then in GitHub → *Settings → Environments* create **staging** and **production** (add yourself as a required
reviewer on production). Add repository secrets: `CLOUDFLARE_API_TOKEN` (permissions: Workers Scripts, Containers,
Pages, R2 edit) and `CLOUDFLARE_ACCOUNT_ID`.

Branch flow: work on a branch → pull request (CI runs) → merge to `main` (deploys **staging**) → check staging →
*Releases → Draft new release* `v1.0.0` (deploys **production**).

---

## 5. Neon (database for staging and production)

1. Create a project at https://console.neon.tech (region close to your users, e.g. US West or US East), database `hellobiz`.
2. The default branch `main` is **production**. Create a branch **staging** from it (*Branches → New branch*).
3. For each branch copy the **direct** connection string (turn *Connection pooling* off; Flyway and Hibernate work best
   with a direct connection) and convert it to JDBC:
   `postgresql://user:pass@ep-xxx.us-west-2.aws.neon.tech/hellobiz?sslmode=require` →
   `DATABASE_URL=jdbc:postgresql://ep-xxx.us-west-2.aws.neon.tech/hellobiz?sslmode=require`,
   `DATABASE_USERNAME=user`, `DATABASE_PASSWORD=pass`.
4. pgvector is available on every Neon plan. Flyway runs `CREATE EXTENSION IF NOT EXISTS vector` for you on first start.
5. Neon suspends idle databases after about 5 minutes; the connection pool settings in `application.yml`
   (`minimum-idle: 0`, short idle/max lifetime, 30 s connect timeout) handle the wake-up.

---

## 6. Cloudflare

### 6.1 R2 for photos and videos
1. Cloudflare dashboard → R2 → create buckets `hellobizusa-media` and `hellobizusa-media-staging`.
2. Each bucket → *Settings → Custom domain* → `media.hellobizusa.com` / `media-staging.hellobizusa.com`.
3. R2 → *Manage API tokens* → create a token with *Object Read & Write* on those buckets → note the Access Key ID,
   Secret Access Key and your Account ID.

### 6.2 The API (Cloudflare Containers)
The Worker in `deploy/cloudflare` starts the Spring Boot Docker image and forwards `/api/**` to it. Requires the
Workers Paid plan, and Docker running on the machine that deploys (GitHub Actions has it).
```bash
cd deploy/cloudflare
npm install
npx wrangler login
# secrets for each environment (repeat with --env production):
npx wrangler secret put DATABASE_URL --env staging
npx wrangler secret put DATABASE_USERNAME --env staging
npx wrangler secret put DATABASE_PASSWORD --env staging
npx wrangler secret put OPENAI_API_KEY --env staging
npx wrangler secret put JWT_SECRET --env staging          # 64 random characters: openssl rand -base64 48
npx wrangler secret put ADMIN_EMAIL --env staging
npx wrangler secret put ADMIN_PASSWORD --env staging
npx wrangler secret put SMTP_HOST --env staging           # e.g. smtp.resend.com
npx wrangler secret put SMTP_USERNAME --env staging       # e.g. resend
npx wrangler secret put SMTP_PASSWORD --env staging
npx wrangler secret put R2_ACCOUNT_ID --env staging
npx wrangler secret put R2_ACCESS_KEY_ID --env staging
npx wrangler secret put R2_SECRET_ACCESS_KEY --env staging
npx wrangler secret put TWILIO_ACCOUNT_SID --env staging
npx wrangler secret put TWILIO_AUTH_TOKEN --env staging
npx wrangler secret put TWILIO_FROM --env staging
npx wrangler secret put STRIPE_DOWNPAYMENT_UP_TO_5 --env staging   # Stripe link for the 50% down payment (also _LANDING, _UP_TO_10)
npx wrangler secret put STRIPE_LINK_VERIFIED --env staging      # and STRIPE_LINK_FEATURED, STRIPE_LINK_FEATURED_PRO
npm run deploy:staging
```
Non-secret settings (`PUBLIC_URL`, `CORS_ORIGINS`, bucket names, ...) are in `wrangler.jsonc` under `env`.
The custom domains `api-staging.hellobizusa.com` and `api.hellobizusa.com` are created on deploy when the
`hellobizusa.com` zone is in your Cloudflare account. Watch logs with `npm run tail:production`.

The JVM takes about 10–20 seconds to start when a container wakes up; `SLEEP_AFTER` keeps it warm
(15 minutes on staging, 2 hours on production). Port 8081 (actuator) is never exposed by the Worker.

### 6.3 The web app (Cloudflare Pages)
1. Pages → *Create* → *Direct upload* project named **hellobizusa** (GitHub Actions uploads to it).
2. *Custom domains*: `hellobizusa.com` + `www.hellobizusa.com` for production; `staging.hellobizusa.com` → the `staging` branch alias.
3. `public/_redirects` makes client-side routes work; `public/_headers` adds security and caching headers.
4. The build sets `VITE_API_BASE` (see the deploy workflows).

### 6.4 DNS summary
`hellobizusa.com`, `www` → Pages · `staging` → Pages branch · `api`, `api-staging` → Worker custom domains ·
`media`, `media-staging` → R2. Add SPF/DKIM records from your email provider so emails don't land in spam.

---

## 7. Payments, forms, email and SMS

- **Stripe**: create a **Payment Link** for each website down payment and each monthly plan
  (*Stripe → Payment Links*). Put them in the `STRIPE_LINK_*` secrets. Prices and links live in configuration
  (`application.yml → hellobiz.webdev.packages` and `hellobiz.plans`), not in code.
- **Forms**: the Contact and website-request forms are built in and saved in Postgres; manage them under *Admin → Messages* and *Admin → Website leads*. For each website package, create a Stripe Payment Link for the 50% down payment and set `STRIPE_DOWNPAYMENT_LANDING`, `_UP_TO_5`, `_UP_TO_10`.
- **Email**: any SMTP provider (Resend, SendGrid, Amazon SES). Admin alerts go to `ADMIN_ALERT_EMAILS` (support@cofnets.com).
- **SMS codes**: Twilio Messaging (buy a number or create a Messaging Service, complete US A2P 10DLC registration).
  Set `TWILIO_ACCOUNT_SID`, `TWILIO_AUTH_TOKEN`, `TWILIO_FROM`. Keep `LOG_VERIFICATION_CODES=false` in production.

---

## 8. Running the business

### Admin portal (`/admin/login`)
- **Dashboard**: published / waiting / open requests / owners / ratings, plus new alerts (the bell polls every minute).
- **Businesses**: review queue → check the registration number on the state registry → *Approve & publish*
  (the owner's request auto-completes with the live link) or *Reject* with a reason. *Add business* for listings you
  found yourself (source name + URL required).
- **Call list**: team-added listings with phone and website; log each call or email (contacted, verified by phone, claimed, declined).
- **CSV import**: fill `docs/bulk-import-template.csv`, *Check file* first, then *Import now*. This is the practical way
  to grow to "20 per category per city": research in a spreadsheet, keep the source URL for every row, import, then call owners.
- **Requests**: reply (optionally with a link), set *In progress* / *Needs info*, or *Mark completed* with a link
  (completing a plan change switches the plan; completing a claim gives the owner the listing).
- **Owners & plans**, **Ratings** (hide spam), **Website leads**, **AI index** (rebuild after big imports).

### Data notes
- The 74 seed listings (AZ 30, TX 12, DC 10, CO 8, WA 7, NY 4, GA 3; 17 Habesha-owned; 27 women-owned) were
  written from public sources listed on each business page. Businesses change: confirm details through the call list
  before featuring them. Ownership labels come only from sources that state them.
- Photos: only owner uploads (or photos you have permission to use). Listings without photos show a drawing for their category.
- Health practices: website briefs carry a HIPAA note (no patient details on contact forms).

---

## 9. Configuration reference
Everything is in `backend/src/main/resources/application.yml` with an environment variable for each value; see
`.env.example` for the full list. Useful knobs:

| Setting | Default | Meaning |
|---|---|---|
| `MIN_REVIEWS_TO_SHOW_STARS` | 3 | ratings needed before stars show |
| `STEP_UP_MINUTES` | 30 | how long email+phone codes stay valid |
| `hellobiz.directory.plan-limits` | Free 1 photo … Featured Pro 30 photos, 2 videos | per-plan photos, videos (15 s), coupons |
| `OPENAI_CHAT_MODEL` | gpt-4o-mini | chat model |
| `MCP_ENABLED` | false | expose directory search as an MCP server |
| `TRACING_SAMPLING` | 0.1 | share of requests traced |

---

## 10. First-compile checklist
The code was written and checked without internet access (all Java files pass a syntax check; the React app was
bundled and clicked through end-to-end against a mock API), but Maven could not download Spring here. On your
first `mvn verify`, these are the places most likely to need a small fix if a library API differs slightly:
- `assistant/internal/ListingDraftService` – `JsoupDocumentReaderConfig.builder()` options.
- `assistant/internal/AiConfig` – `QuestionAnswerAdvisor.builder(...)`, `MessageWindowChatMemory.builder()`.
- `assistant/internal/HelloBizPromptAdvisor` – `BaseAdvisor` `before`/`after` signatures (Spring AI 1.0.0).
- `assistant/internal/AssistantService` – the `QuestionAnswerAdvisor.FILTER_EXPRESSION` advisor parameter.

IntelliJ highlights these immediately. Fix, run `mvn verify` again, then push.
