# IssueMap

이슈를 입체적으로 조망하는 "라이브 에세이" 기반 시사 팔로업 서비스.
설계 문서: [`DESIGN.md`](./DESIGN.md)

## 프로젝트 구조

```
.
├── DESIGN.md              # 시스템 설계 전체 (아키텍처, ERD, API, 파이프라인)
├── docker-compose.yml     # 개발용 Postgres + Adminer
├── .env.example           # 환경변수 템플릿
├── backend/               # Spring Boot 3.3 + Java 21
└── frontend/              # React 18 + Vite + TypeScript + Tailwind
```

## 빠른 시작 (로컬 개발)

### 0. 사전 준비

- JDK 21
- Node.js 20+
- **Gradle 8.5+** (`gradle -v`로 확인)
- Postgres 16 (Docker 쓰거나 네이티브 설치)

Gradle 없으면:
- Windows: [Scoop](https://scoop.sh) `scoop install gradle`, 또는 [Chocolatey](https://chocolatey.org) `choco install gradle`
- Mac: `brew install gradle`
- SDKMAN 쓰면 OS 상관 없이: `sdk install gradle 8.10.2`

### 1. DB 기동

**Docker로:**

```bash
docker compose up -d postgres
```

Adminer UI: http://localhost:8081 (서버 `postgres`, DB·계정 모두 `issuemap`)

**네이티브 Postgres로** (Docker 없을 때):

Postgres 16 설치 후 DB·유저 생성:

```sql
CREATE USER issuemap WITH PASSWORD 'issuemap';
CREATE DATABASE issuemap OWNER issuemap;
GRANT ALL PRIVILEGES ON DATABASE issuemap TO issuemap;
```

### 2. 환경변수

```bash
cp .env.example .env
# CLAUDE_API_KEY / OPENAI_API_KEY 중 최소 하나는 채워두기 (없어도 앱은 뜨지만 LLM 호출 실패)
```

### 3. 백엔드 기동

```bash
cd backend

# (한 번만) 프로젝트용 wrapper 생성 — 이후 팀원은 gradlew만 쓰면 됨
gradle wrapper --gradle-version 8.10.2

# 실행
./gradlew bootRun          # Linux / Mac
# gradlew.bat bootRun      # Windows PowerShell/CMD
#
# wrapper 안 만들고 전역 gradle로도 가능:
# gradle bootRun

# 최초 기동 시 Flyway가 V1/V2 마이그레이션을 돌려 기본 관리자 계정을 만듭니다.
# email: admin@issuemap.local / password: admin1234
```

API 서버: http://localhost:8080

### 4. 프론트엔드 기동

```bash
cd frontend
npm install
npm run dev
```

UI: http://localhost:5173
- `/` — 이슈 목록 (공개)
- `/issues/{slug}` — 라이브 에세이
- `/admin/login` — 관리자 로그인
- `/admin` — 대시보드
- `/admin/review` — 검수 큐
- `/admin/issues` — 이슈 리스트 + 생성
- `/admin/issues/{id}` — **이슈 파이프라인 상세** (AI 축 제안 + 승인/반려/확정, 6단계 타임라인, 트리거 버튼)
- `/admin/sources` — 소스 관리

Vite는 `/api` 요청을 `http://localhost:8080`으로 프록시합니다.

### 5. 이슈 운영 흐름 (관리자)

1. `/admin/issues` 에서 이슈 생성 (`slug`, `title`, `description`)
2. 생성한 이슈의 "파이프라인 열기 →" 클릭
3. RSS 크롤러가 최근 원문을 적재할 때까지 기다림 (15분 스케줄 또는 수동 트리거)
4. **"AI 축 제안 실행"** — LLM이 최근 원문을 바탕으로 축 후보 3~6개를 제안
5. 제안된 축을 승인 / 반려(+사유) / 필요하면 수동으로 추가
6. 승인된 축 ≥ 1이면 **"축 확정하고 다음 단계로"** 클릭 → `axes_finalized_at` 세팅
7. 본문 리라이트 / 업데이트 스캔 트리거 활성화 (현재 큐잉까지만 구현, LLM 파이프라인은 스켈레톤)
8. 검수 큐에서 드래프트를 승인 / 수정 / 반려 → 퍼블리시

## MVP 범위

현재 구현 스캐폴드는 DESIGN.md의 **① 라이브 에세이 + 관리자 검수 큐**를 대상으로 합니다.

- [x] DB 스키마 (Flyway V1 / V2 / **V3: `axis_proposal` + `issue.axes_finalized_at`**)
- [x] 엔티티 · 리포지토리 (`AxisProposal` 포함)
- [x] LLM 추상화 (Claude + OpenAI + Router + 로깅, task-routing에 `axis-propose` 포함)
- [x] 관리자 인증 (JWT)
- [x] 관리자 API: 이슈 · 소스 · 축 · 검수 큐
- [x] **AI 축 제안 파이프라인** — `POST /api/admin/issues/{id}/axis-proposals/run`, approve/reject, 수동 축 추가
- [x] **축 확정 게이트** — `axes_finalized_at`이 NULL이면 다운스트림 트리거 400 차단
- [x] **파이프라인 상태 집계** — `GET /api/admin/issues/{id}/pipeline-status` (6단계)
- [x] **프론트: 이슈 파이프라인 상세 페이지** (Timeline + AxisProposalPanel, 10초 polling)
- [x] 공개 API: 이슈 목록 / 상세
- [x] RSS 인제스처 (실제 동작) + 스케줄러
- [x] 프론트엔드: 공개 에세이 페이지 + 관리자 전체
- [ ] 이슈 분류 서비스 (LLM 호출 + 파싱) — 스켈레톤만
- [ ] 업데이트 감지·드래프트 생성 — 스켈레톤만
- [ ] 본문 리라이트 — 스켈레톤만 (트리거 → 큐잉 응답까지 구현)
- [ ] 자동 플래그 규칙 — 필드만 준비

다음 작업 순서는 `DESIGN.md §15`를 따르세요.

## 주요 설계 의사결정

- **LLM 추상화**: `LlmProvider` 인터페이스 + Claude/OpenAI 구현 + `LlmRouter`에서 태스크별 라우팅 + 실패 시 다른 ready 프로바이더로 폴백. 모든 호출은 `llm_generation_log`에 적재.
- **축 = 이슈의 뼈대, 먼저 확정**: 이슈마다 축(axis)이 서술의 구조를 정한다. AI가 제안 → 사람이 승인/반려/보완 → "축 확정" 게이트를 통과해야 다운스트림(분류/드래프트/리라이트)이 돌아간다. 게이트는 `issue.axes_finalized_at` 타임스탬프로 구현.
- **업데이트는 덮어쓰기가 아니라 Append**: `essay_base_section` 본문은 리라이트 트리거로만 바뀌고, 그 사이 변화는 `essay_update` 행으로 섹션 아래 쌓임.
- **인용 강제**: 생성 프롬프트에 footnote 강제. `citation` 테이블이 polymorphic(`owner_type` + `owner_id`)하게 섹션/업데이트 둘 다 참조.
- **사람 검수 게이트**: 모든 생성물은 `review_item`으로 들어갔다가 사람이 승인해야 퍼블리시 상태가 됨.
- **파이프라인 가시성**: 이슈 하나가 지금 어느 단계인지 (`AXIS_PROPOSAL → AXIS_FINALIZE → CLASSIFICATION → ESSAY_BASE → REVIEW → LIVE`) `GET /pipeline-status`로 집계해서 관리자 상세 페이지 상단에 타임라인으로 노출.

## 운영

프로덕션 배포는 MVP 이후 — DESIGN.md 로드맵 참고.
