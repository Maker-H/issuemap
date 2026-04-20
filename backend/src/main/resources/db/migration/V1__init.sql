-- =========================================================================
-- IssueMap V1 initial schema
-- PostgreSQL 16+
-- =========================================================================

-- Admin users ---------------------------------------------------------------
CREATE TABLE admin_user (
    id              BIGSERIAL PRIMARY KEY,
    email           VARCHAR(255) NOT NULL UNIQUE,
    password_hash   VARCHAR(255) NOT NULL,
    name            VARCHAR(100) NOT NULL,
    role            VARCHAR(32)  NOT NULL DEFAULT 'ADMIN',
    created_at      TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    updated_at      TIMESTAMPTZ  NOT NULL DEFAULT NOW()
);

-- Issues --------------------------------------------------------------------
CREATE TABLE issue (
    id              BIGSERIAL PRIMARY KEY,
    slug            VARCHAR(120) NOT NULL UNIQUE,
    title           VARCHAR(255) NOT NULL,
    description     TEXT,
    status          VARCHAR(32)  NOT NULL DEFAULT 'ACTIVE', -- ACTIVE / ARCHIVED
    created_at      TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    updated_at      TIMESTAMPTZ  NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_issue_status ON issue(status);

-- Axes (dimensions per issue) ----------------------------------------------
CREATE TABLE axis (
    id              BIGSERIAL PRIMARY KEY,
    issue_id        BIGINT NOT NULL REFERENCES issue(id) ON DELETE CASCADE,
    name            VARCHAR(120) NOT NULL,
    description     TEXT,
    order_index     INT NOT NULL DEFAULT 0,
    created_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    UNIQUE(issue_id, name)
);

CREATE INDEX idx_axis_issue ON axis(issue_id);

-- Sources -------------------------------------------------------------------
CREATE TABLE source (
    id                BIGSERIAL PRIMARY KEY,
    type              VARCHAR(16) NOT NULL,              -- RSS / YOUTUBE / BLOG
    name              VARCHAR(255) NOT NULL,
    url               TEXT NOT NULL,                     -- feed URL / channel URL / blog URL
    external_ref      VARCHAR(255),                      -- channel id, etc.
    credibility_tier  VARCHAR(2)  NOT NULL DEFAULT 'B',  -- S / A / B
    language          VARCHAR(8)  NOT NULL DEFAULT 'ko',
    is_active         BOOLEAN NOT NULL DEFAULT TRUE,
    last_crawled_at   TIMESTAMPTZ,
    last_error        TEXT,
    created_at        TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at        TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_source_active ON source(is_active);

-- Raw articles --------------------------------------------------------------
CREATE TABLE raw_article (
    id              BIGSERIAL PRIMARY KEY,
    source_id       BIGINT NOT NULL REFERENCES source(id) ON DELETE CASCADE,
    external_id     VARCHAR(512) NOT NULL,   -- GUID / video id / URL hash
    url             TEXT NOT NULL,
    title           TEXT NOT NULL,
    author          VARCHAR(255),
    content_text    TEXT,
    language        VARCHAR(8),
    published_at    TIMESTAMPTZ,
    fetched_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    UNIQUE(source_id, external_id)
);

CREATE INDEX idx_raw_article_published ON raw_article(published_at DESC);
CREATE INDEX idx_raw_article_source    ON raw_article(source_id);

-- Article ↔ Issue linking --------------------------------------------------
CREATE TABLE article_issue_link (
    id                 BIGSERIAL PRIMARY KEY,
    raw_article_id     BIGINT NOT NULL REFERENCES raw_article(id) ON DELETE CASCADE,
    issue_id           BIGINT NOT NULL REFERENCES issue(id) ON DELETE CASCADE,
    relevance_score    NUMERIC(4,3) NOT NULL,   -- 0.000 ~ 1.000
    classified_at      TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    classifier_version VARCHAR(64),
    UNIQUE(raw_article_id, issue_id)
);

CREATE INDEX idx_ail_issue_score ON article_issue_link(issue_id, relevance_score DESC);

-- Essay base (living essay versions) ---------------------------------------
CREATE TABLE essay_base (
    id              BIGSERIAL PRIMARY KEY,
    issue_id        BIGINT NOT NULL REFERENCES issue(id) ON DELETE CASCADE,
    version         INT NOT NULL,
    status          VARCHAR(16) NOT NULL DEFAULT 'DRAFT', -- DRAFT / PUBLISHED / ARCHIVED
    intro_markdown  TEXT,
    created_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    published_at    TIMESTAMPTZ,
    archived_at     TIMESTAMPTZ,
    UNIQUE(issue_id, version)
);

CREATE INDEX idx_essay_base_issue_status ON essay_base(issue_id, status);

-- Essay base sections (one per axis per version) ---------------------------
CREATE TABLE essay_base_section (
    id              BIGSERIAL PRIMARY KEY,
    essay_base_id   BIGINT NOT NULL REFERENCES essay_base(id) ON DELETE CASCADE,
    axis_id         BIGINT NOT NULL REFERENCES axis(id) ON DELETE RESTRICT,
    order_index     INT NOT NULL DEFAULT 0,
    body_markdown   TEXT NOT NULL,
    created_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    UNIQUE(essay_base_id, axis_id)
);

CREATE INDEX idx_section_base ON essay_base_section(essay_base_id);

-- Essay updates (append-stack below each section) --------------------------
CREATE TABLE essay_update (
    id                     BIGSERIAL PRIMARY KEY,
    essay_base_section_id  BIGINT NOT NULL REFERENCES essay_base_section(id) ON DELETE CASCADE,
    status                 VARCHAR(16) NOT NULL DEFAULT 'DRAFT', -- DRAFT / PUBLISHED / REJECTED / ARCHIVED
    summary_text           VARCHAR(512) NOT NULL,
    body_markdown          TEXT NOT NULL,
    event_at               TIMESTAMPTZ,           -- when the development happened
    published_at           TIMESTAMPTZ,
    created_at             TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_essay_update_section_pub ON essay_update(essay_base_section_id, published_at DESC);
CREATE INDEX idx_essay_update_status      ON essay_update(status);

-- Citations (polymorphic: section OR update) -------------------------------
CREATE TABLE citation (
    id              BIGSERIAL PRIMARY KEY,
    owner_type      VARCHAR(32) NOT NULL,       -- ESSAY_BASE_SECTION / ESSAY_UPDATE
    owner_id        BIGINT      NOT NULL,
    raw_article_id  BIGINT      NOT NULL REFERENCES raw_article(id) ON DELETE RESTRICT,
    quote_text      TEXT        NOT NULL,
    footnote_key    VARCHAR(16),                -- e.g. "1", "2a"
    created_at      TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_citation_owner ON citation(owner_type, owner_id);
CREATE INDEX idx_citation_raw   ON citation(raw_article_id);

-- Review items --------------------------------------------------------------
CREATE TABLE review_item (
    id                   BIGSERIAL PRIMARY KEY,
    content_type         VARCHAR(32) NOT NULL,          -- UPDATE / BASE_REWRITE
    content_ref_id       BIGINT NOT NULL,               -- essay_update.id or essay_base.id (draft)
    issue_id             BIGINT NOT NULL REFERENCES issue(id) ON DELETE CASCADE,
    axis_id              BIGINT REFERENCES axis(id) ON DELETE SET NULL,
    ai_draft_markdown    TEXT NOT NULL,
    ai_summary           VARCHAR(512),
    ai_confidence_score  NUMERIC(4,3),
    flag_reasons         JSONB NOT NULL DEFAULT '[]',
    status               VARCHAR(16) NOT NULL DEFAULT 'PENDING', -- PENDING / APPROVED / EDITED_APPROVED / REJECTED
    assigned_to          BIGINT REFERENCES admin_user(id) ON DELETE SET NULL,
    created_at           TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    resolved_at          TIMESTAMPTZ
);

CREATE INDEX idx_review_status  ON review_item(status);
CREATE INDEX idx_review_issue   ON review_item(issue_id, status);

-- Review actions (audit log) -----------------------------------------------
CREATE TABLE review_action (
    id             BIGSERIAL PRIMARY KEY,
    review_item_id BIGINT NOT NULL REFERENCES review_item(id) ON DELETE CASCADE,
    editor_id      BIGINT REFERENCES admin_user(id) ON DELETE SET NULL,
    action         VARCHAR(32) NOT NULL,  -- APPROVE / EDIT / REJECT / COMMENT
    note           TEXT,
    diff           JSONB,
    created_at     TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_action_item ON review_action(review_item_id);

-- LLM generation log (cost/perf tracking) ----------------------------------
CREATE TABLE llm_generation_log (
    id               BIGSERIAL PRIMARY KEY,
    provider         VARCHAR(32) NOT NULL,
    model            VARCHAR(120) NOT NULL,
    task             VARCHAR(64)  NOT NULL,   -- classify / update-draft / base-rewrite / ...
    review_item_id   BIGINT REFERENCES review_item(id) ON DELETE SET NULL,
    prompt_tokens    INT,
    completion_tokens INT,
    total_tokens     INT,
    cost_usd         NUMERIC(10,6),
    latency_ms       INT,
    succeeded        BOOLEAN NOT NULL DEFAULT TRUE,
    error_message    TEXT,
    metadata         JSONB NOT NULL DEFAULT '{}',
    created_at       TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_llm_log_task_time ON llm_generation_log(task, created_at DESC);
