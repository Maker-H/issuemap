import ReactMarkdown from 'react-markdown';
import remarkGfm from 'remark-gfm';
import type { Axis, EssayBase } from '../../types';
import SectionBlock from './SectionBlock';

export default function EssayBody({ essay, axes }: { essay: EssayBase; axes: Axis[] }) {
  const axisById = new Map(axes.map((a) => [a.id, a]));

  return (
    <article className="prose-essay">
      {essay.introMarkdown && (
        <ReactMarkdown remarkPlugins={[remarkGfm]}>{essay.introMarkdown}</ReactMarkdown>
      )}
      {essay.sections.map((section) => (
        <SectionBlock key={section.id} section={section} axis={axisById.get(section.axisId)} />
      ))}
    </article>
  );
}
