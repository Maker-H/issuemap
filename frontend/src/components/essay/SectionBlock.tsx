import ReactMarkdown from 'react-markdown';
import remarkGfm from 'remark-gfm';
import type { Axis, EssaySection } from '../../types';
import UpdateStack from './UpdateStack';

export default function SectionBlock({ section, axis }: { section: EssaySection; axis?: Axis }) {
  return (
    <section id={`axis-${section.axisId}`} className="scroll-mt-24">
      {axis && <h2>{axis.name}</h2>}
      <ReactMarkdown remarkPlugins={[remarkGfm]}>{section.bodyMarkdown}</ReactMarkdown>

      {section.citations.length > 0 && (
        <div className="mt-4 text-xs text-ink-500 border-t border-ink-300/60 pt-3 space-y-1">
          {section.citations.map((c, idx) => (
            <div key={idx}>
              <span className="font-medium">[{c.footnoteKey ?? idx + 1}]</span>{' '}
              {c.url ? (
                <a href={c.url} target="_blank" rel="noreferrer" className="hover:text-accent underline">
                  {c.sourceName ?? c.url}
                </a>
              ) : (
                c.sourceName
              )}{' '}
              — &ldquo;{c.quote}&rdquo;
            </div>
          ))}
        </div>
      )}

      {section.updates.length > 0 && <UpdateStack updates={section.updates} />}
    </section>
  );
}
