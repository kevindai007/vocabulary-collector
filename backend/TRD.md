# Vocabulary Collector Backend TRD (v1 & v2)

Owner: Backend Team
Date: 2026-01-05 (Updated for V2)
Status: V1 Live / V2 In-Progress

## 0. Version History (New)
- **v1.0 (2025-12)**: 基础采集、Google 登录、多端同步。 [Live]
- **v2.0 (2026-01)**: Dashboard 数据可视化、Word Card 复习模式、数据导出支持。 [In-Progress]

## 1. Overview
- **Purpose**:
  - [V1] Implement a minimal backend for extension auth & sync.
  - [V2 New] Support Dashboard analytics (stats, charts) and Word Card learning states (mastery level).
- **Success Metric**:
  - [V1] Sync within 10 seconds.
  - [V2 New] Dashboard loads statistics in < 1s; CSV Export generated without encoding errors.

## 2. Scope
- **In Scope**
  - [V1] Google Sign-in, CRUD + Sync, Azure Translator.
  - [V2 New] Analytics API (Heatmap, Source distribution), Batch Operations (for Word Card session sync), Advanced Filtering (by domain, mastery).
- **Out of Scope**
  - Native mobile clients.
  - Real-time push sync (WebSocket).
  - [Changed] Full SRS algorithm (Moved from V1 Out-scope to V2 "Basic Linear/Random Support").

## 3. Goals & Non‑Goals [V1 & V2 Common]
- **Goals**
  - Auth: Accept Google ID Token, verify, upsert user, issue internal JWT.
  - Data: Lossless capture of vocabulary fields; idempotent save with dedup.
  - Sync: Incremental fetch by `updated_at` watermark; 10s client polling meets PRD SLA.
  - **[V2 New]** Engagement: Enable review loops via word cards and visualize progress via dashboard.
- **Non‑Goals**
  - Multi-tenant orgs; admin UI.

## 4. System Architecture
- **Components Updates**:
  - [V2 New] **AnalyticsService**: Calcs stats from DB (cached where appropriate).
  - [V2 New] **ExportService** (Optional): Helper for CSV formatting if logic is complex.
- **Data Flow Updates**:
  - [V2 Mod] **Word Card Session**: Client sends batch updates (e.g., 10 words reviewed) → Server updates `times_seen`, `mastery_level`, `last_seen_at` in one transaction.

## 5. APIs (Incremental)
### Auth & User [V1]
- `POST /auth/google`: Login.
- **[V2 Mod]** `GET /auth/me`: Response extends `UserDto` to include V2 stats:
  - `mastery_rate` (calculated field).
  - `streak_days` (optional for heatmap).

### Vocabulary [V1 & V2]
- `POST /v1/vocab`: Create item. [V1]
- `PATCH /v1/vocab/{id}`: Partial update. [V1]
- **[V2 Mod]** `GET /v1/vocab`:
  - Add filters: `?domain=github.com`, `?mastery_level=0`, `?sort=times_seen,asc`.
  - Support search: `?q=keyword` (searches word/context).
- **[V2 New]** `POST /v1/vocab/batch`:
  - Body: `[{ id, mastery_level, last_seen_at, times_seen_delta }, ...]`
  - Purpose: Sync Word Card session results efficiently.
- **[V2 New]** `GET /v1/stats/heatmap`:
  - Returns: `[{ date: "2026-01-01", count: 5 }, ...]` for the last 365 days.
- **[V2 New]** `GET /v1/stats/sources`:
  - Returns: `[{ domain: "github.com", count: 120, percentage: 40 }, ...]`

## 6. Data Model (Schema Evolution)
### Users (`users`)
- [V1] `sub`, `email`, `name`, `picture_url`, `created_at`, `last_login_at`.

### Vocabulary Items (`vocab_items`)
- [V1] `id`, `word`, `normalized_word`, `source_lang`, `target_lang`, `translation`, `definition`, `context_sentence`, `url`, `page_title`, `added_at`, `updated_at`, `times_seen`.
- **[V2 New]** `domain` varchar(255):
  - Extracted from `url` (e.g., "https://github.com/..." -> "github.com").
  - Why: Needed for Dashboard Source Chart.
- **[V2 New]** `mastery_level` smallint default 0:
  - 0=New, 1=Blurry, 2=Known (User feedback from Word Card).
- **[V2 New]** `review_flag` boolean default false:
  - Optional: To mark items manually for review.

### Indexes [V2 New]
- `create index idx_vocab_user_domain on vocab_items (user_sub, domain);` (For filtering)
- `create index idx_vocab_user_times_seen on vocab_items (user_sub, times_seen);` (For "Weakest first" sort)

## 7. Database Scripts (Migration V1 -> V2)
### SQL

```sql
-- [V1 Existing] (Do not run again)
-- create table ...

-- [V2 Migration] (Run this for upgrade)
ALTER TABLE vocab_items ADD COLUMN IF NOT EXISTS domain VARCHAR(255);
ALTER TABLE vocab_items ADD COLUMN IF NOT EXISTS mastery_level SMALLINT DEFAULT 0;
ALTER TABLE vocab_items ADD COLUMN IF NOT EXISTS review_flag BOOLEAN DEFAULT FALSE;

-- Backfill domain from existing URLs (PostgreSQL specific)
-- regex to extract domain is complex, simplified example:
UPDATE vocab_items
SET domain = substring(url from 'https?://([^/]+)')
WHERE domain IS NULL AND url IS NOT NULL;

-- New Indexes for V2 Dashboard
CREATE INDEX IF NOT EXISTS idx_vocab_domain ON vocab_items(user_sub, domain);
CREATE INDEX IF NOT EXISTS idx_vocab_times_seen ON vocab_items(user_sub, times_seen);
```

## 8. Non‑Functional Requirements [V1 & V2]
- **Performance**:
  - [V1] standard auth/sync latency.
  - **[V2]** Dashboard stats should be cached or optimized (indexed) to load < 1s.
- **Compatibility**:
  - CSV Export must include UTF-8 BOM for Excel compatibility.

## 9. Configuration
- Environment Variables (Same as V1):
  - `GOOGLE_CLIENT_ID`, `JWT_SECRET`, `AZURE_TRANSLATOR_KEY`, etc.
- No new infrastructure required for V2 (uses existing Postgres/Redis).

## 15. Open Items (V2 Focus)
- [V1 Closed] ~~Basic Sync Latency.~~
- **[V2 Open] Domain Parsing Logic**: Should we parse domain on client (JS) or server (Java)?
  - Decision: Server handles it during save to ensure consistency.
- **[V2 Open] CSV Export Encoding**: Ensure UTF-8 with BOM is handled correctly in the response headers for Excel compatibility.
