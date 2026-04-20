import { useQuery } from '@tanstack/react-query';
import { Link, useParams } from 'react-router-dom';
import { getIssueDetail } from '../api/issues';
import AxisSidebar from '../components/essay/AxisSidebar';
import EssayBody from '../components/essay/EssayBody';

export default function IssueDetailPage() {
  const { slug } = useParams<{ slug: string }>();
  const { data, isLoading, error } = useQuery({
    queryKey: ['issue', slug],
    queryFn: () => getIssueDetail(slug!),
    enabled: !!slug,
  });

  if (isLoading) return <div className="p-10 text-ink-500">불러오는 중…</div>;
  if (error || !data) return <div className="p-10 text-red-600">이슈를 불러오지 못했습니다.</div>;

  return (
    <div className="min-h-screen">
      <nav className="border-b border-ink-300/60 bg-white/80 backdrop-blur">
        <div className="max-w-6xl mx-auto px-6 py-4 flex items-center justify-between">
          <Link to="/" className="text-sm text-ink-500 hover:text-accent">← 이슈 목록</Link>
          <span className="text-xs text-ink-500">
            마지막 업데이트: {new Date(data.lastUpdatedAt).toLocaleString('ko-KR')}
          </span>
        </div>
      </nav>

      <div className="max-w-6xl mx-auto px-6 py-10 flex gap-10">
        <aside className="hidden md:block w-56 shrink-0">
          <div className="sticky top-10">
            <AxisSidebar axes={data.axes} />
          </div>
        </aside>

        <main className="flex-1 min-w-0">
          <header className="mb-8">
            <h1 className="text-4xl font-serif font-bold leading-tight">{data.title}</h1>
            {data.description && (
              <p className="mt-3 text-ink-500 leading-relaxed">{data.description}</p>
            )}
          </header>

          {data.essayBase ? (
            <EssayBody essay={data.essayBase} axes={data.axes} />
          ) : (
            <p className="text-ink-500">아직 발행된 본문이 없습니다.</p>
          )}
        </main>
      </div>
    </div>
  );
}
