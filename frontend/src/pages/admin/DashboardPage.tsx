import { useQuery } from '@tanstack/react-query';
import { listReviewQueue } from '../../api/admin-review';

export default function DashboardPage() {
  const { data: pending } = useQuery({
    queryKey: ['admin', 'review', 'PENDING'],
    queryFn: () => listReviewQueue('PENDING'),
  });

  return (
    <div className="space-y-8">
      <h1 className="text-2xl font-bold">대시보드</h1>

      <div className="grid grid-cols-1 md:grid-cols-3 gap-4">
        <div className="border border-ink-300/60 rounded p-5 bg-white">
          <div className="text-xs uppercase tracking-wider text-ink-500">검수 대기</div>
          <div className="mt-2 text-3xl font-bold">{pending?.length ?? '—'}</div>
        </div>
        <div className="border border-ink-300/60 rounded p-5 bg-white">
          <div className="text-xs uppercase tracking-wider text-ink-500">오늘의 업데이트</div>
          <div className="mt-2 text-3xl font-bold">—</div>
        </div>
        <div className="border border-ink-300/60 rounded p-5 bg-white">
          <div className="text-xs uppercase tracking-wider text-ink-500">LLM 비용 (7일)</div>
          <div className="mt-2 text-3xl font-bold">—</div>
        </div>
      </div>
    </div>
  );
}
