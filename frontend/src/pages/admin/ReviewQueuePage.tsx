import { useQuery, useQueryClient } from '@tanstack/react-query';
import { listReviewQueue } from '../../api/admin-review';
import ReviewCard from '../../components/review/ReviewCard';

export default function ReviewQueuePage() {
  const qc = useQueryClient();
  const { data, isLoading } = useQuery({
    queryKey: ['admin', 'review', 'PENDING'],
    queryFn: () => listReviewQueue('PENDING'),
  });

  return (
    <div className="space-y-6">
      <header className="flex items-center justify-between">
        <h1 className="text-2xl font-bold">검수 큐</h1>
        <span className="text-sm text-ink-500">{data?.length ?? 0}건 대기</span>
      </header>

      {isLoading && <p className="text-ink-500">불러오는 중…</p>}

      <div className="space-y-4">
        {data?.map((item) => (
          <ReviewCard
            key={item.id}
            item={item}
            onResolved={() => qc.invalidateQueries({ queryKey: ['admin', 'review'] })}
          />
        ))}
      </div>

      {data && data.length === 0 && (
        <p className="text-ink-500 border border-ink-300/60 p-10 rounded text-center">
          대기 중인 항목이 없습니다.
        </p>
      )}
    </div>
  );
}
