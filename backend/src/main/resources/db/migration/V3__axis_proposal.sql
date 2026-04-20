-- V3: AI 축 제안 + 축 확정 게이트
-- axis_proposal: AI가 뽑아낸 축 후보. 사람이 승인하면 axis 테이블로 전사된다.
-- issue.axes_finalized_at: 이 시각 이후부터 분류·에세이 생성 파이프라인이 돌 수 있음.

ALTER TABLE issue ADD COLUMN axes_finalized_at TIMESTAMPTZ;

CREATE TABLE axis_proposal (
    id BIGSERIAL PRIMARY KEY,
    issue_id BIGINT NOT NULL REFERENCES issue(id) ON DELETE CASCADE,
    name VARCHAR(255) NOT NULL,
    description TEXT,
    reason TEXT NOT NULL,
    priority INT NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'PENDING',
    ai_model VARCHAR(100),
    ai_run_id BIGINT REFERENCES llm_generation_log(id),
    approved_axis_id BIGINT REFERENCES axis(id),
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    decided_at TIMESTAMPTZ,
    decided_by BIGINT REFERENCES admin_user(id),
    note TEXT
);

CREATE INDEX idx_axis_proposal_issue_status ON axis_proposal(issue_id, status);
CREATE INDEX idx_axis_proposal_issue_priority ON axis_proposal(issue_id, priority);
