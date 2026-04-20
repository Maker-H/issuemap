import type { Axis } from '../../types';

export default function AxisSidebar({ axes }: { axes: Axis[] }) {
  return (
    <nav aria-label="이 글이 다루는 축">
      <h3 className="text-xs uppercase tracking-wider text-ink-500 mb-3">이 글이 다루는 축</h3>
      <ul className="space-y-2 text-sm">
        {axes.map((a) => (
          <li key={a.id}>
            <a href={`#axis-${a.id}`} className="text-ink-700 hover:text-accent">
              {a.name}
            </a>
          </li>
        ))}
      </ul>
    </nav>
  );
}
