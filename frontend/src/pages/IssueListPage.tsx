import { useQuery } from '@tanstack/react-query';
import { Link } from 'react-router-dom';
import { listIssues } from '../api/issues';

export default function IssueListPage() {
  const { data, isLoading, error } = useQuery({ queryKey: ['issues'], queryFn: listIssues });

  return (
    <div className="max-w-essay mx-auto px-6 py-16">
      <header className="mb-12">
        <h1 className="text-3xl font-serif font-bold">IssueMap</h1>
        <p className="mt-2 text-ink-500">이슈를 입체적으로 조망하는 라이브 에세이.</p>
      </header>

      {isLoading && <p className="text-ink-500">불러오는 중…</p>}
      {error && <p className="text-red-600">이슈를 불러오지 못했습니다.</p>}

      <ul className="space-y-6">
        {data?.map((issue) => (
          <li key={issue.id} className="border-b border-ink-300/60 pb-6">
            <Link to={`/issues/${issue.slug}`} className="group block">
              <h2 className="text-xl font-bold group-hover:text-accent">{issue.title}</h2>
              {issue.description && (
                <p className="mt-2 text-ink-700 leading-relaxed">{issue.description}</p>
              )}
              <p className="mt-2 text-xs text-ink-500">
                마지막 업데이트: {new Date(issue.updatedAt).toLocaleString('ko-KR')}
              </p>
            </Link>
          </li>
        ))}
      </ul>

      {data && data.length === 0 && (
        <p className="text-ink-500">아직 등록된 이슈가 없습니다.</p>
      )}
    </div>
  );
}
