import { Link, useParams } from 'react-router-dom';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import {
  getIssueAdmin,
  getPipelineStatus,
  triggerBaseRewrite,
  triggerUpdateScan,
} from '../../api/admin-issues';
import PipelineTimeline from '../../components/pipeline/PipelineTimeline';
import AxisProposalPanel from '../../components/pipeline/AxisProposalPanel';

export default function IssueDetailAdminPage() {
  const { id } = useParams<{ id: string }>();
  const issueId = Number(id);
  const qc = useQueryClient();

  const issueQ = useQuery({
    queryKey: ['issue', issueId],
    queryFn: () => getIssueAdmin(issueId),
    enabled: !!issueId,
  });
  const statusQ = useQuery({
    queryKey: ['pipeline-status', issueId],
    queryFn: () => getPipelineStatus(issueId),
    enabled: !!issueId,
    refetchInterval: 10_000,
  });

  const rewriteM = useMutation({
    mutationFn: () => triggerBaseRewrite(issueId),
    onSuccess: () => qc.invalidateQueries({ queryKey: ['pipeline-status', issueId] }),
  });
  const scanM = useMutation({
    mutationFn: () => triggerUpdateScan(issueId),
    onSuccess: () => qc.invalidateQueries({ queryKey: ['pipeline-status', issueId] }),
  });

  if (issueQ.isLoading || statusQ.isLoading) {
    return <p className="text-sm text-gray-500">로딩 중...</p>;
  }
  if (!issueQ.data || !statusQ.data) {
    return <p className="text-sm text-red-600">이슈를 불러오지 못했습니다.</p>;
  }

  const issue = issueQ.data;
  const status = statusQ.data;
  const finalized = issue.axesFinalizedAt != null;

  return (
    <div className="space-y-6 max-w-5xl">
      <nav className="text-sm text-gray-500">
        <Link to="/admin/issues" className="hover:underline">
          ← 이슈 목록
        </Link>
      </nav>

      <header>
        <div className="text-xs font-mono text-gray-500">/{issue.slug}</div>
        <h1 className="text-2xl font-serif">{issue.title}</h1>
        {issue.description && (
          <p className="text-sm text-gray-600 mt-1">{issue.description}</p>
        )}
      </header>

      <PipelineTimeline status={status} />

      <AxisProposalPanel issue={issue} />

      <section className="border-t pt-6 space-y-3">
        <h2 className="text-lg font-semibold">파이프라인 트리거</h2>
        <p className="text-sm text-gray-600">
          축 확정 이후에만 실행 가능합니다. 현재 구현은 큐잉까지만 — 실제 LLM 파이프라인은
          서비스 스켈레톤.
        </p>
        <div className="flex gap-2">
          <button
            onClick={() => rewriteM.mutate()}
            disabled={!finalized || rewriteM.isPending}
            className="px-3 py-1.5 rounded bg-ink text-white text-sm disabled:opacity-40"
          >
            본문 리라이트 트리거
          </button>
          <button
            onClick={() => scanM.mutate()}
            disabled={!finalized || scanM.isPending}
            className="px-3 py-1.5 rounded border text-sm disabled:opacity-40"
          >
            업데이트 스캔 트리거
          </button>
        </div>
        {(rewriteM.isError || scanM.isError) && (
          <div className="text-xs text-red-600">
            {((rewriteM.error || scanM.error) as Error)?.message}
          </div>
        )}
      </section>
    </div>
  );
}
