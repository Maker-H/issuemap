import ReactMarkdown from 'react-markdown';
import remarkGfm from 'remark-gfm';
import type { EssayUpdate } from '../../types';

export default function UpdateStack({ updates }: { updates: EssayUpdate[] }) {
  return (
    <div className="mt-6">
      <h4 className="text-xs uppercase tracking-wider text-accent mb-3">업데이트</h4>
      {updates.map((u) => (
        <div key={u.id} className="update-item">
          <div className="text-xs text-ink-500 mb-1">
            {u.eventAt || u.publishedAt
              ? new Date(u.eventAt ?? u.publishedAt!).toLocaleDateString('ko-KR', {
                  month: 'numeric',
                  day: 'numeric',
                })
              : ''}{' '}
            <span className="font-medium text-ink-700">{u.summary}</span>
          </div>
          <ReactMarkdown remarkPlugins={[remarkGfm]}>{u.bodyMarkdown}</ReactMarkdown>
          {u.citations.length > 0 && (
            <div className="mt-2 text-[11px] text-ink-500">
              {u.citations.map((c, idx) => (
                <span key={idx} className="mr-2">
                  [{c.footnoteKey ?? idx + 1}]{' '}
                  {c.url ? (
                    <a href={c.url} target="_blank" rel="noreferrer" className="underline hover:text-accent">
                      {c.sourceName ?? '출처'}
                    </a>
                  ) : (
                    c.sourceName
                  )}
                </span>
              ))}
            </div>
          )}
        </div>
      ))}
    </div>
  );
}
