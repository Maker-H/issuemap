import { useState } from 'react';
import ReactMarkdown from 'react-markdown';
import remarkGfm from 'remark-gfm';
import { approveReview, editReview, rejectReview } from '../../api/admin-review';
import type { ReviewItem } from '../../types';

interface Props {
  item: ReviewItem;
  onResolved?: () => void;
}

export default function ReviewCard({ item, onResolved }: Props) {
  const [mode, setMode] = useState<'view' | 'edit'>('view');
  const [draft, setDraft] = useState(item.aiDraftMarkdown);
  const [note, setNote] = useState('');
  const [busy, setBusy] = useState(false);

  async function run(action: 'approve' | 'edit' | 'reject') {
    setBusy(true);
    try {
      if (action === 'approve') await approveReview(item.id, note || undefined);
      if (action === 'edit') await editReview(item.id, draft, note || undefined);
      if (action === 'reject') await rejectReview(item.id, note || undefined);
      onResolved?.();
    } finally {
      setBusy(false);
    }
  }

  return (
    <article className="border border-ink-300/60 bg-white rounded p-5">
      <header className="flex items-start justify-between gap-4 mb-3">
        <div>
          <span className="inline-block text-[11px] uppercase tracking-wider text-accent font-semibold">
            {item.contentType === 'UPDATE' ? '업데이트' : '본문 리라이트'}
          </span>
          <h2 className="mt-1 font-bold">{item.aiSummary ?? '(요약 없음)'}</h2>
        </div>
        <div className="flex items-center gap-3 shrink-0 text-xs text-ink-500">
          <span>신뢰도 {item.aiConfidenceScore != null ? Number(item.aiConfidenceScore).toFixed(2) : '—'}</span>
          {item.flagReasons.map((f) => (
            <span key={f} className="rounded bg-red-50 text-red-700 px-2 py-0.5">🚩 {f}</span>
          ))}
        </div>
      </header>

      <div className="text-sm leading-relaxed border-l-2 border-ink-300 pl-4 py-1">
        {mode === 'view' ? (
          <ReactMarkdown remarkPlugins={[remarkGfm]}>{item.aiDraftMarkdown}</ReactMarkdown>
        ) : (
          <textarea
            className="w-full h-64 font-mono text-[13px] p-3 border border-ink-300 rounded"
            value={draft}
            onChange={(e) => setDraft(e.target.value)}
          />
        )}
      </div>

      <div className="mt-4 flex items-center gap-2">
        <input
          type="text"
          placeholder="메모(선택)"
          className="flex-1 border border-ink-300 rounded px-3 py-1 text-sm"
          value={note}
          onChange={(e) => setNote(e.target.value)}
        />
        {mode === 'view' ? (
          <>
            <button
              disabled={busy}
              onClick={() => run('approve')}
              className="px-3 py-1 bg-green-700 text-white rounded text-sm disabled:opacity-50"
            >
              ✓ 승인
            </button>
            <button
              disabled={busy}
              onClick={() => setMode('edit')}
              className="px-3 py-1 border border-ink-300 rounded text-sm"
            >
              ✎ 수정
            </button>
            <button
              disabled={busy}
              onClick={() => run('reject')}
              className="px-3 py-1 bg-red-700 text-white rounded text-sm disabled:opacity-50"
            >
              ✗ 반려
            </button>
          </>
        ) : (
          <>
            <button
              disabled={busy}
              onClick={() => run('edit')}
              className="px-3 py-1 bg-green-700 text-white rounded text-sm disabled:opacity-50"
            >
              수정 후 승인
            </button>
            <button
              disabled={busy}
              onClick={() => {
                setDraft(item.aiDraftMarkdown);
                setMode('view');
              }}
              className="px-3 py-1 border border-ink-300 rounded text-sm"
            >
              취소
            </button>
          </>
        )}
      </div>
    </article>
  );
}
