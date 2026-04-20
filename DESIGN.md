# IssueMap — 설계 문서 (MVP)

> 이슈를 입체적으로 조망하는 "라이브 에세이" 기반 시사 팔로업 서비스.

---

## 1. 개요

### 1.1 제품 비전

단순 뉴스 큐레이션/요약이 아니라, **하나의 이슈를 한 편의 분석 에세이로 계속 살아있게 유지**하는 서비스. 독자는 이슈 페이지에 들어가면 "잘 정리된 분석 글 한 편"을 읽는 경험을 한다.

### 1.2 서비스 구성 (전체 비전)

한 이슈 페이지는 네 블록으로 구성된다.

1. **① 라이브 에세이** — 축(dimension)별로 서술된 본문 + 각 단락 아래에 시간순으로 쌓이는 업데이트 스택
2. **② 종합 분석** — 별도 섹션. 이번 주 전문가·평론가들의 시각을 직조한 평론
3. **③ 도미노 시나리오** — 앞으로의 전개 시나리오 3~4개 (가능성 포함)
4. **④ 팔로우업 다이제스트** — 사용자가 팔로우한 이슈의 변화 알림(메일/푸시)

### 1.3 MVP 범위

- **① 라이브 에세이 + 관리자 검수 큐**만 구현
- ②③④는 이후 단계

MVP의 핵심 검증 지점:
- AI가 원문 근거에 충실한 업데이트 드래프트를 생성하는가
- 관리자가 합리적 시간 안에 검수·승인할 수 있는가
- 독자가 "읽을거리"로 체감하는가

---

## 2. 목표와 비목표

### 2.1 목표 (MVP)

- 이슈 1~3개를 사람 손을 최소화하며 운영할 수 있다
- AI 드래프트의 모든 주장은 원문 출처와 인용문으로 역추적 가능하다
- 관리자는 1건당 2~3분 안에 검수할 수 있다
- 독자 페이지는 "에세이"로 읽히며, 업데이트 히스토리가 명료하다

### 2.2 비목표 (MVP에서 제외)

- 일반 사용자 가입·개인화
- 알림(메일/푸시) 발송
- 종합 분석·시나리오 블록
- 결제·구독
- 완전 자동 퍼블리시 (반드시 사람 검수 게이트 통과)

---

## 3. 사용자 플로우

### 3.1 독자 (Public)

```
이슈 리스트 → 이슈 상세 페이지
                ├─ 라이브 에세이 본문 (축별 섹션)
                │   └─ 각 섹션 아래 업데이트 스택
                └─ 사이드: 축 인덱스 + 마지막 업데이트 시각
```

### 3.2 관리자 (Admin)

```
로그인 → 대시보드 (큐 적체량, 최근 활동)
       ├─ 검수 큐
       │   └─ 카드 승인 / 수정 / 반려
       ├─ 이슈 관리 (리스트 + 생성)
       │   └─ 이슈 파이프라인 상세 (/admin/issues/:id)
       │        ├─ 파이프라인 진행 타임라인 (6단계)
       │        ├─ AI 축 제안 패널
       │        │   ├─ "AI 축 제안 실행" 버튼
       │        │   ├─ PENDING 카드 — 승인 / 반려 / 반려 사유
       │        │   ├─ 수동 축 추가
       │        │   └─ "축 확정" / "확정 해제" 토글 (게이트)
       │        └─ "본문 리라이트 트리거" / "업데이트 스캔 트리거"
       │            └─ 축 확정 이전엔 비활성화
       ├─ 소스 관리 (RSS, 유튜브, 블로그 화이트리스트)
       └─ 원문 기사 리스트 (크롤된 것들)
```

### 3.3 이슈 파이프라인 단계

하나의 이슈는 생성 직후부터 독자 페이지에 노출되기까지 다음 단계를 거친다. 관리자 상세 페이지 상단 타임라인에 시각화된다.

```
AXIS_PROPOSAL   — AI가 최근 원문을 바탕으로 축 후보 제안
AXIS_FINALIZE   — 승인된 축 ≥ 1 → 관리자가 "축 확정" 버튼으로 잠금
CLASSIFICATION  — 원문↔이슈 매칭 (article_issue_link 생성)
ESSAY_BASE      — 축별 본문 초안 생성 및 published essay_base 존재
REVIEW          — 검수 대기 review_item 존재
LIVE            — 퍼블리시된 본문 + 검수 적체 0
```

---

## 4. 시스템 아키텍처

### 4.1 컴포넌트 구성

```mermaid
flowchart LR
    subgraph External
        RSS[RSS Feeds]
        YT[YouTube API]
        BLOG[Blog URLs]
        LLM1[Claude API]
        LLM2[OpenAI API]
    end

    subgraph Backend[Spring Boot]
        Ingest[Ingestion Scheduler]
        Classify[Issue Classifier]
        Detect[Change Detector]
        Draft[Draft Generator]
        API[REST API]
        LlmRouter[LLM Router]
    end

    subgraph Storage
        PG[(PostgreSQL)]
    end

    subgraph Frontend[React SPA]
        Public[Public Pages]
        Admin[Admin Pages]
    end

    RSS --> Ingest
    YT --> Ingest
    BLOG --> Ingest
    Ingest --> PG
    PG --> Classify
    Classify --> LlmRouter
    Classify --> PG
    PG --> Detect
    Detect --> LlmRouter
    Detect --> Draft
    Draft --> LlmRouter
    Draft --> PG
    LlmRouter --> LLM1
    LlmRouter --> LLM2
    PG --> API
    API --> Public
    API --> Admin
    Admin --> API
```

### 4.2 핵심 원칙

- **Source of truth는 DB**. LLM은 일시적 처리기.
- **모든 생성물은 Citation(인용) 필수**. 근거 없는 문장은 저장되지 않음.
- **퍼블리시 전 사람 검수 게이트**. 드래프트와 퍼블리시는 분리된 상태.
- **LLM Provider는 추상화 계층 뒤에**. Claude/OpenAI 전환이 설정 한 줄 변경으로 가능.

---

## 5. 데이터 모델

### 5.1 ERD

```mermaid
erDiagram
    admin_user ||--o{ review_action : performs
    admin_user ||--o{ axis_proposal : decides

    issue ||--o{ axis : contains
    issue ||--o{ axis_proposal : candidates
    issue ||--o{ essay_base : has_versions
    issue ||--o{ article_issue_link : linked_from
    issue }o--o{ source : watches

    axis_proposal }o--o| axis : approved_to

    source ||--o{ raw_article : ingests
    raw_article ||--o{ article_issue_link : relevant_to
    raw_article ||--o{ citation : cited_by

    essay_base ||--o{ essay_base_section : has
    essay_base_section }o--|| axis : organized_by
    essay_base_section ||--o{ essay_update : receives
    essay_base_section ||--o{ citation : cites

    essay_update ||--o{ citation : cites

    review_item ||--o{ review_action : audited_by
    llm_generation_log }o--|| review_item : produced
    llm_generation_log }o--|| axis_proposal : produced
```

### 5.2 주요 엔티티

| 엔티티 | 설명 |
|---|---|
| `admin_user` | 관리자 계정. 역할/이메일/해시 비밀번호 |
| `issue` | 추적 중인 이슈. slug, title, description, status(active/archived), **`axes_finalized_at`** (NULL이면 축 확정 전) |
| `axis` | 이슈의 관점 축. 예: "유가", "미국 정치". order_index로 정렬 |
| `axis_proposal` | AI가 제안한 축 후보. name, description, reason, priority, status(PENDING/APPROVED/REJECTED), ai_model, ai_run_id, approved_axis_id, decided_by/decided_at/note |
| `source` | 화이트리스트 소스. type(rss/youtube/blog), 신뢰도 등급(S/A/B) |
| `raw_article` | 크롤된 원문. source_id, external_id, url, content_text, published_at |
| `article_issue_link` | 원문↔이슈 매칭 + relevance_score |
| `essay_base` | 특정 이슈의 "본문" 한 버전. version, status(draft/published/archived) |
| `essay_base_section` | 본문 내 한 단락, 축 1개에 연결. body_markdown |
| `essay_update` | 섹션 아래 쌓이는 업데이트 1건. summary_text, body_markdown, published_at |
| `citation` | 생성물 → 원문 기사 인용. quote_text, owner_type, owner_id |
| `review_item` | 검수 대기 항목. content_type(base_rewrite/update), ai_draft, confidence, flag_reasons |
| `review_action` | 감사 로그. approve/edit/reject + diff |
| `llm_generation_log` | LLM 호출 기록. provider, model, tokens, cost, latency |

### 5.3 다형성 Citation

Citation은 `owner_type` + `owner_id`로 `essay_base_section` 또는 `essay_update` 둘 다 가리킴. 단순함을 위해 FK 대신 enum + id 조합.

### 5.4 업데이트 스택 렌더링

독자 페이지에선 각 `essay_base_section`에 대해 `essay_update`를 `published_at DESC`로 정렬해 아래 표시. `status = 'published'`인 것만 노출.

### 5.5 본문 리라이트

기존 `essay_base`를 `status=archived`로 내리고 새 버전을 `draft → published`로 승급. 이전 버전의 `essay_update`는 **새 버전으로 자동 이관되지 않음** (새 본문은 그것들을 흡수한 결과이므로). 다만 감사용으로 이전 버전은 조회 가능해야 함.

---

## 6. API 설계

### 6.1 Public API

```
GET  /api/issues                     이슈 리스트 (active만)
GET  /api/issues/{slug}              이슈 상세 (published essay_base + sections + updates)
GET  /api/issues/{slug}/updates      최근 업데이트만 (다이제스트용, 추후)
```

### 6.2 Admin API (인증 필요)

```
POST /api/admin/auth/login           JWT 발급

# 이슈
GET    /api/admin/issues
POST   /api/admin/issues
GET    /api/admin/issues/{id}
PATCH  /api/admin/issues/{id}
DELETE /api/admin/issues/{id}
POST   /api/admin/issues/{id}/trigger-base-rewrite     # 축 확정 필요
POST   /api/admin/issues/{id}/trigger-update-scan      # 축 확정 필요
GET    /api/admin/issues/{id}/pipeline-status          # 6단계 현재 위치 + 집계

# 축
GET    /api/admin/issues/{id}/axes
POST   /api/admin/issues/{id}/axes                     # 수동 추가 (AxisProposalService 경유)
PATCH  /api/admin/axes/{id}
DELETE /api/admin/axes/{id}

# AI 축 제안
POST   /api/admin/issues/{id}/axis-proposals/run       # LLM 호출 → PENDING 생성
GET    /api/admin/issues/{id}/axis-proposals           # 전체 목록(상태별)
POST   /api/admin/axis-proposals/{id}/approve          # APPROVED + Axis 생성
POST   /api/admin/axis-proposals/{id}/reject           # { note }
POST   /api/admin/issues/{id}/axes/finalize            # axes_finalized_at=NOW() 게이트
POST   /api/admin/issues/{id}/axes/unlock              # 게이트 해제

# 소스
GET    /api/admin/sources
POST   /api/admin/sources
PATCH  /api/admin/sources/{id}
DELETE /api/admin/sources/{id}

# 원문 기사
GET    /api/admin/raw-articles?issueId=&sourceId=&from=

# 검수 큐
GET    /api/admin/review-queue?status=pending&contentType=
GET    /api/admin/review-items/{id}
POST   /api/admin/review-items/{id}/approve
POST   /api/admin/review-items/{id}/edit     { body_markdown, note }
POST   /api/admin/review-items/{id}/reject   { note }

# 모니터링
GET    /api/admin/stats/llm-cost?from=&to=
GET    /api/admin/stats/queue-health
```

### 6.3 응답 구조 예시

`GET /api/issues/{slug}`:
```json
{
  "issue": { "id": 1, "slug": "iran-2026", "title": "이란 사태 2026", "description": "..." },
  "axes": [{"id": 11, "name": "유가", "orderIndex": 1}, ...],
  "essayBase": {
    "id": 101,
    "version": 3,
    "publishedAt": "2026-04-15T09:00:00Z",
    "sections": [
      {
        "id": 1001,
        "axisId": 11,
        "bodyMarkdown": "...",
        "citations": [{"rawArticleId": 9001, "quote": "...", "url": "...", "sourceName": "Reuters"}],
        "updates": [
          {
            "id": 5001,
            "summary": "이스라엘, 제한적 보복",
            "bodyMarkdown": "...",
            "publishedAt": "2026-04-16T22:00:00Z",
            "citations": [...]
          }
        ]
      }
    ]
  },
  "lastUpdatedAt": "2026-04-18T08:00:00Z"
}
```

---

## 7. 데이터 파이프라인

### 7.0 축 제안 (Axis Proposal)

이슈가 막 생성된 직후에는 축(axis)이 없다. 축은 이슈 전체 서술의 뼈대이므로, 신중하게 정해야 한다. 이 단계를 사람이 완전히 수동으로 채우는 대신, **AI가 제안 → 사람이 승인/반려/보완**하는 워크플로로 연다.

트리거: 관리자 상세 페이지에서 "AI 축 제안 실행" 버튼.

동작:
1. 해당 이슈의 제목/설명 + 최근 30건의 `raw_article`(헤드라인 + 요지) 로드
2. `prompts/axis_propose.txt` 프롬프트를 채워 LLM 호출 (task=`axis-propose`)
3. LLM 응답(JSON 배열 `[{name, description, reason, priority}]`)을 파싱
   - 마크다운 fence 제거, Jackson으로 readTree, priority 정수·중복 검증
   - priority 오름차순 정렬
4. 각 요소를 `axis_proposal` 테이블에 `status=PENDING`으로 저장. `ai_model`, `ai_run_id(llm_generation_log.id)` 기록
5. 프론트 제안 패널에 카드 렌더:
   - 우선순위 뱃지 + 제목 + 설명 + "뽑은 이유"(amber 박스)
   - [승인] / [반려(사유 입력)] 버튼
6. 승인 시:
   - 다음 `order_index`로 `axis` 행 생성
   - `axis_proposal.status=APPROVED`, `approved_axis_id` 세팅, `decided_by/at` 기록
7. 반려 시:
   - `status=REJECTED`, `note` 기록 (나중에 분석용)
8. 관리자가 추가 축이 필요하면 **수동 추가** 폼으로 직접 `Axis` 생성 (제안 테이블을 건너뛰고 APPROVED 상태로 바로 만듦)
9. 승인된 축 ≥ 1 시 "축 확정" 버튼 활성 → 누르면 `issue.axes_finalized_at = NOW()` 세팅. 이후 본문 리라이트/업데이트 스캔 트리거가 열린다. 필요하면 "확정 해제"로 언락 가능.

게이트 의미:
- `axes_finalized_at == NULL` → 뼈대 확정 전. 다운스트림 LLM 파이프라인(분류/드래프트/리라이트) 실행 금지. Controller에서 `400 axes_not_finalized` 반환.
- `axes_finalized_at != NULL` → 다운스트림 실행 허용.

### 7.1 인제스천 (Ingestion)

스케줄 주기: 소스 type별로 분리.
- RSS: 15분
- YouTube: 1시간 (Data API + 자막)
- Blog: 1시간 (Jsoup)

동작:
1. 소스 목록에서 `is_active=true` 로드
2. 각 소스 fetch → 신규 external_id만 `raw_article` 저장
3. `last_crawled_at` 업데이트

### 7.2 이슈 분류 (Classification)

트리거: 신규 `raw_article` 생성 시 이벤트.

동작:
1. 활성 이슈 리스트 + 각 이슈의 축 설명 로드
2. LLM 프롬프트: "이 기사는 이슈 A/B/C 중 어디에 해당하는가? 관련도 점수 0~1."
3. threshold(예: 0.6) 이상이면 `article_issue_link` 생성

### 7.3 업데이트 감지 (Update Detection)

주기: 이슈별 30분~1시간.

동작:
1. 해당 이슈의 마지막 업데이트 시각 이후 들어온 article_issue_link 수집
2. 현재 published essay_base의 섹션별 요지 로드
3. LLM 프롬프트: "이 새 기사가 이 섹션의 기존 서술을 유의미하게 변화시키는 새 사실을 담고 있는가? 어느 섹션에 해당? 업데이트 초안을 작성하라. 단, 모든 주장 문장에 원문 인용을 붙여라."
4. 초안을 `review_item` 테이블에 적재 (`content_type=update`, `ai_confidence_score`, `flag_reasons`)
5. 자동 플래그 규칙:
   - 신뢰도 < 0.7 → 플래그
   - 인물 인용 포함 → 플래그 (명예훼손 리스크)
   - 전쟁/사망 키워드 포함 → 플래그

### 7.4 본문 리라이트 (Base Rewrite)

트리거: 관리자 버튼 (수동).

동작:
1. 현재 published essay_base + 지난 X주 article_issue_link + 기존 essay_update 전부 로드
2. LLM 프롬프트: "기존 본문을 축별로 다시 작성하라. 새 사건들을 반영하되, 단순 나열이 아니라 서술로 녹여내라. 모든 주장에 인용 필수."
3. 새 버전 `essay_base`를 `draft`로 저장, `review_item`(`content_type=base_rewrite`) 생성

### 7.5 검수 (Review)

관리자 동작:
- **Approve**: `essay_update.status=published` 또는 `essay_base.status=published` (+ 이전 버전 archived)
- **Edit**: 관리자 마크다운 수정 후 승인. diff를 `review_action`에 기록
- **Reject**: 드래프트 폐기, 사유 기록

### 7.6 상태 머신

```
raw_article: fetched
article_issue_link: auto-detected (score 기반)

axis_proposal: PENDING → APPROVED (→ Axis 생성)
                       → REJECTED (dead end, note 기록)

issue.axes_finalized_at: NULL → timestamp (축 확정 게이트)

essay_base:  draft → published → archived
essay_update: draft → published → archived
             │
             └─ rejected (dead end)

review_item: pending → approved / rejected / edited_approved
```

### 7.7 파이프라인 상태 집계 (Pipeline Status)

`GET /api/admin/issues/{id}/pipeline-status`는 프론트 타임라인용 집계 DTO를 반환한다. 관리자 상세 페이지는 10초 polling으로 이를 읽어 6단계 진행도를 그린다.

계산 로직 (`PipelineStatusService`):
- `sources` — 이 이슈가 참조할 수 있는 활성 소스 수
- `articles` — `article_issue_link` 개수 (이슈에 매칭된 원문)
- `axes` — `APPROVED` 축 수 + `PENDING` 제안 수 + `axesFinalizedAt`
- `essayBase` — 최신 published 버전 번호 (없으면 NULL)
- `review` — `pending` 상태 `review_item` 수

현재 스테이지 결정:
```
if axisApproved == 0                 → AXIS_PROPOSAL
else if axesFinalizedAt == null      → AXIS_FINALIZE
else if articleLinked == 0           → CLASSIFICATION
else if essayVersion == null         → ESSAY_BASE
else if reviewPending > 0            → REVIEW
else                                 → LIVE
```

---

## 8. LLM 추상화 계층

### 8.1 설계

```
LlmProvider (interface)
  ├─ ClaudeProvider
  └─ OpenAiProvider

LlmRouter  — provider 선택, fallback, 로깅
LlmRequest / LlmResponse — provider 독립 모델
PromptTemplate — 프롬프트 버전 관리
```

### 8.2 설정 (application.yml)

```yaml
llm:
  default-provider: claude
  providers:
    claude:
      enabled: true
      api-key: ${CLAUDE_API_KEY:}
      base-url: https://api.anthropic.com/v1
      default-model: claude-sonnet-4-6
    openai:
      enabled: true
      api-key: ${OPENAI_API_KEY:}
      base-url: https://api.openai.com/v1
      default-model: gpt-4o
  task-routing:
    axis-propose: claude
    classify: claude
    update-draft: claude
    base-rewrite: claude
```

### 8.3 프롬프트 관리

MVP에서는 코드 리소스(`src/main/resources/prompts/*.txt`)로 관리. 추후 DB 기반 `llm_prompt_template` 로 이관 + A/B 테스트.

### 8.4 인용 강제

모든 생성 프롬프트에 "출력 마크다운의 각 주장 문장 끝에 `[^n]` 각주를 붙이고, 본문 말미에 `[^n]: raw_article_id=X quote="..."` 형태로 출처를 명시하라"고 지시. 파서가 각주를 뽑아 `citation`으로 적재. 각주 없는 문장이 있으면 자동 플래그.

---

## 9. 기술 스택

### 9.1 Backend

- Java 21
- Spring Boot 3.3
- Spring Web, Spring Data JPA, Spring Security
- Flyway (마이그레이션)
- PostgreSQL 16 driver
- Jackson
- Rome (RSS 파싱)
- Jsoup (HTML 파싱)
- Quartz 또는 Spring `@Scheduled`
- Spring WebClient (LLM API 호출)
- MapStruct (DTO 매핑, 선택)

### 9.2 Frontend

- Vite + React 18 + TypeScript
- React Router v6
- TanStack Query (서버 상태)
- Tailwind CSS
- shadcn/ui (선택, 관리자 화면에 유용)
- Axios

### 9.3 DB

- PostgreSQL 16
- JSONB 사용: `flag_reasons`, `review_action.diff`, `llm_generation_log.metadata`
- 전문 검색: `tsvector` on `raw_article.content_text` (추후 벡터 검색 필요 시 pgvector)

### 9.4 Dev/Ops

- Docker Compose (Postgres + 개발용 adminer)
- `application-local.yml`, `application-prod.yml` 분리
- 환경변수로 시크릿 (`CLAUDE_API_KEY`, `OPENAI_API_KEY`)

---

## 10. 모듈/패키지 구조

### 10.1 Backend

```
com.issuemap
├── IssueMapApplication
├── config/                  # Security, WebClient, Scheduling
├── common/                  # 공통 예외, 응답 래퍼, 페이징
├── domain/
│   ├── admin/               # AdminUser
│   ├── issue/               # Issue, Axis
│   ├── source/              # Source, RawArticle, ArticleIssueLink
│   ├── essay/               # EssayBase, EssayBaseSection, EssayUpdate, Citation
│   ├── review/              # ReviewItem, ReviewAction
│   └── llm/                 # LlmGenerationLog
├── application/             # 서비스 계층 (트랜잭션 경계)
│   ├── pipeline/            # AxisProposalService, PipelineStatusService, PipelineStatusDto
│   ├── ingestion/
│   ├── classification/
│   ├── generation/
│   └── review/
├── infrastructure/
│   ├── llm/                 # LlmProvider, Claude/OpenAi 구현, LlmRouter
│   ├── ingest/              # RssFetcher, YoutubeFetcher, BlogFetcher
│   └── persistence/         # JPA repositories
└── web/
    ├── public/              # 공개 API 컨트롤러
    └── admin/               # 관리자 API 컨트롤러
```

### 10.2 Frontend

```
src/
├── main.tsx
├── App.tsx
├── routes.tsx
├── api/
│   ├── client.ts            # axios 인스턴스
│   ├── issues.ts            # public API
│   ├── admin-issues.ts
│   ├── admin-review.ts
│   └── admin-sources.ts
├── pages/
│   ├── IssueListPage.tsx
│   ├── IssueDetailPage.tsx
│   └── admin/
│       ├── LoginPage.tsx
│       ├── DashboardPage.tsx
│       ├── ReviewQueuePage.tsx
│       ├── IssueManagePage.tsx
│       ├── IssueDetailAdminPage.tsx     # 이슈별 파이프라인 상세
│       └── SourceManagePage.tsx
├── components/
│   ├── essay/
│   │   ├── EssayBody.tsx
│   │   ├── SectionBlock.tsx
│   │   ├── UpdateStack.tsx
│   │   └── AxisSidebar.tsx
│   ├── pipeline/
│   │   ├── PipelineTimeline.tsx         # 6단계 진행 타임라인
│   │   └── AxisProposalPanel.tsx        # AI 축 제안 + 승인/반려/수동추가/확정
│   └── review/
│       ├── ReviewCard.tsx
│       └── CitationList.tsx
├── hooks/
├── lib/                     # markdown renderer 등
└── styles/globals.css
```

---

## 11. 관리자 검수 큐 UX 스펙

### 11.1 카드 구성

각 `review_item`은 카드 1장.

```
┌─────────────────────────────────────────────────────────────┐
│ [update] 이란 사태 / 유가 축            신뢰도 0.82  🚩 인물인용 │
│                                                              │
│ ▶ AI 요지:                                                   │
│   "4/18 — 이란 외무장관의 '상황 종료' 발언으로 단기 유가 진정"    │
│                                                              │
│ ▶ 본문 (preview):                                           │
│   [마크다운 렌더 3~4줄, 나머지 펼치기]                         │
│                                                              │
│ ▶ 근거 원문 (3건):                                           │
│   · Reuters "..." [pop-up 전문]                             │
│   · 시사IN 칼럼 "..."                                        │
│   · Al Jazeera "..."                                         │
│                                                              │
│ [✓ 승인]  [✎ 수정]  [✗ 반려]                                 │
└─────────────────────────────────────────────────────────────┘
```

### 11.2 수정 모드

인라인 마크다운 에디터(Monaco 또는 CodeMirror 경량) + 오른쪽에 원문 근거 고정. 수정 후 승인 시 diff를 `review_action.diff`에 저장.

### 11.3 플래그 규칙 (MVP)

- `ai_confidence_score < 0.7`
- 본문에 `"말했다"`, `"밝혔다"`, `"said"` 등 인용 키워드 감지
- 본문에 전쟁/사망/공격 관련 키워드 감지
- 본문의 각주가 누락된 문장 발견

플래그는 OR로 누적. 카드 우상단에 표시.

---

## 12. 보안 & 운영

### 12.1 인증

- 관리자 로그인: 이메일 + bcrypt 해시 비밀번호
- JWT (액세스 15분, 리프레시 7일)
- MVP는 관리자 1~2명, 초기엔 DB seed로 계정 생성

### 12.2 권한

- MVP: 관리자 = 단일 역할 (전체 권한)
- 이후: 에디터/관리자/읽기전용 역할 분리

### 12.3 감사 로그

- 모든 검수 액션은 `review_action`에 기록
- 모든 LLM 호출은 `llm_generation_log`에 기록 (비용/성능 추적)

### 12.4 시크릿

- `.env` 또는 OS 환경변수
- `CLAUDE_API_KEY`, `OPENAI_API_KEY`, `JWT_SECRET`, `DB_PASSWORD`

---

## 13. 로드맵

| 단계 | 범위 | 기간(예상) |
|---|---|---|
| **MVP** | 본 문서. 이슈 1~3개 운영 가능 | 6~10주 |
| v0.2 | ④ 다이제스트 (메일), 사용자 가입·팔로우 | +3주 |
| v0.3 | ② 종합 분석 블록 | +2주 |
| v0.4 | ③ 도미노 시나리오 블록 | +3주 |
| v0.5 | pgvector 기반 의미 검색, 이슈간 연결 탐색 | +3주 |
| v1.0 | 결제·구독, 유료 심층 콘텐츠 | +? |

---

## 14. 남은 질문 (Open Questions)

- **RSS/유튜브/블로그 스크래핑의 ToS/저작권** — 인용 범위, 각 플랫폼 정책 검토 필요 (특히 네이버 블로그)
- **유튜브 자막 접근 전략** — 공식 API 한계 vs. 써드파티
- **한국어 벡터 검색** — pgvector로 충분할지, 별도 임베딩 파이프라인 필요한지
- **LLM 비용 상한** — 이슈당 월 API 예산 정책
- **민감 키워드 규칙 튜닝** — 초기엔 단순 목록, 추후 학습 기반
- **독자 페이지 SEO** — SSR 필요 시 Next.js 마이그레이션 or Spring 렌더 라우트
- **이미지/동영상** — 에세이에 삽입할지, MVP에서 일단 텍스트만

---

## 15. MVP 구현 체크리스트 (작업 순서 제안)

1. [x] DB 스키마 Flyway V1 작성
2. [x] 엔티티·리포지토리 계층
3. [x] LLM 추상화 계층 (Claude + OpenAI + Router + 로깅)
4. [x] Admin 인증 (JWT)
5. [x] Admin CRUD (Issue, Axis, Source)
6. [x] Public API (Issue detail 조회)
7. [x] RSS 인제스처 + 스케줄러 (Rome 기반)
8. [x] **Flyway V3: `axis_proposal` + `issue.axes_finalized_at`**
9. [x] **AI 축 제안 파이프라인** (`AxisProposalService` + `prompts/axis_propose.txt`)
10. [x] **축 확정 게이트** (finalize / unlock + 다운스트림 트리거 차단)
11. [x] **파이프라인 상태 집계** (`PipelineStatusService` + `/pipeline-status`)
12. [x] **프론트: 이슈 파이프라인 상세 페이지** (Timeline + AxisProposalPanel)
13. [x] 검수 큐 API + Frontend (스캐폴드)
14. [x] 독자 페이지 Frontend (공개 에세이 뷰)
15. [ ] 이슈 분류 서비스 (LLM 호출 + 파싱) — 실제 구현
16. [ ] 업데이트 감지·드래프트 생성 — 실제 구현
17. [ ] 본문 리라이트 — 실제 구현
18. [ ] 자동 플래그 규칙
19. [ ] YouTube / Blog 인제스처 추가
20. [ ] 모니터링 대시보드 (큐 적체, LLM 비용)
