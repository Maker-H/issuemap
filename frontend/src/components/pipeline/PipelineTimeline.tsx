import type { PipelineStage, PipelineStatus } from '../../types';

interface Step {
  key: PipelineStage;
  label: string;
  detail: (s: PipelineStatus) => string;
}

const STEPS: Step[] = [
  {
    key: 'AXIS_PROPOSAL',
    label: '축 제안',
    detail: (s) =>
      `승인 ${s.axes.approvedCount} · 대기 ${s.axes.pendingCount} · 반려 ${s.axes.rejectedCount}`,
  },
  {
    key: 'AXIS_FINALIZE',
    label: '축 확정',
    detail: (s) => (s.axes.finalizedAt ? `확정됨 (${s.axes.finalizedAt.slice(0, 10)})` : '미확정'),
  },
  {
    key: 'CLASSIFICATION',
    label: '기사 분류',
    detail: (s) =>
      `이슈 연결 ${s.articles.linkedToIssue} / 총 ${s.articles.totalArticles}건`,
  },
  {
    key: 'ESSAY_BASE',
    label: '본문 초안',
    detail: (s) =>
      s.essayBase.version == null
        ? '없음'
        : `v${s.essayBase.version} (${s.essayBase.status})`,
  },
  {
    key: 'REVIEW',
    label: '검수 큐',
    detail: (s) => `대기 ${s.review.pendingCount}건`,
  },
  {
    key: 'LIVE',
    label: '퍼블리시',
    detail: () => '공개 페이지에 반영',
  },
];

const STAGE_ORDER: PipelineStage[] = STEPS.map((s) => s.key);

export default function PipelineTimeline({ status }: { status: PipelineStatus }) {
  const currentIdx = STAGE_ORDER.indexOf(status.currentStage);

  return (
    <ol className="border rounded bg-white p-4 grid grid-cols-1 md:grid-cols-6 gap-3">
      {STEPS.map((step, idx) => {
        const state =
          idx < currentIdx ? 'done' : idx === currentIdx ? 'current' : 'pending';
        const color =
          state === 'done'
            ? 'bg-emerald-50 border-emerald-300 text-emerald-800'
            : state === 'current'
              ? 'bg-accent/10 border-accent text-accent'
              : 'bg-gray-50 border-gray-200 text-gray-500';
        return (
          <li key={step.key} className={`border rounded p-3 ${color}`}>
            <div className="text-xs font-medium opacity-70">STEP {idx + 1}</div>
            <div className="text-sm font-semibold">{step.label}</div>
            <div className="text-xs mt-1">{step.detail(status)}</div>
            {state === 'current' && (
              <div className="text-[11px] mt-2 font-medium uppercase tracking-wider">
                진행 중
              </div>
            )}
          </li>
        );
      })}
    </ol>
  );
}
