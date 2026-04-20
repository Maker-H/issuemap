import { useState } from 'react';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import {
  addAxis,
  approveAxisProposal,
  finalizeAxes,
  listAxes,
  listAxisProposals,
  rejectAxisProposal,
  runAxisProposal,
  unlockAxes,
} from '../../api/admin-issues';
import type { AxisProposal, Issue } from '../../types';

interface Props {
  issue: Issue;
}

export default function AxisProposalPanel({ issue }: Props) {
  const qc = useQueryClient();
  const issueId = issue.id;

  const proposalsQ = useQuery({
    queryKey: ['axis-proposals', issueId],
    queryFn: () => listAxisProposals(issueId),
  });
  const axesQ = useQuery({
    queryKey: ['axes', issueId],
    queryFn: () => listAxes(issueId),
  });

  const invalidate = () => {
    qc.invalidateQueries({ queryKey: ['axis-proposals', issueId] });
    qc.invalidateQueries({ queryKey: ['axes', issueId] });
    qc.invalidateQueries({ queryKey: ['pipeline-status', issueId] });
    qc.invalidateQueries({ queryKey: ['issue', issueId] });
  };

  const runM = useMutation({ mutationFn: () => runAxisProposal(issueId), onSuccess: invalidate });
  const approveM = useMutation({
    mutationFn: (id: number) => approveAxisProposal(id),
    onSuccess: invalidate,
  });
  const rejectM = useMutation({
    mutationFn: ({ id, note }: { id: number; note?: string }) => rejectAxisProposal(id, note),
    onSuccess: invalidate,
  });
  const finalizeM = useMutation({ mutationFn: () => finalizeAxes(issueId), onSuccess: invalidate });
  const unlockM = useMutation({ mutationFn: () => unlockAxes(issueId), onSuccess: invalidate });

  const manualM = useMutation({
    mutationFn: (payload: { name: string; description?: string }) => addAxis(issueId, payload),
    onSuccess: invalidate,
  });

  const [manualName, setManualName] = useState('');
  const [manualDesc, setManualDesc] = useState('');

  const pending = (proposalsQ.data ?? []).filter((p) => p.status === 'PENDING');
  const approved = (proposalsQ.data ?? []).filter((p) => p.status === 'APPROVED');
  const rejected = (proposalsQ.data ?? []).filter((p) => p.status === 'REJECTED');
  const allAxes = axesQ.data ?? [];
  const finalized = issue.axesFinalizedAt != null;

  return (
    <section className="space-y-6">
      <header className="flex items-center justify-between">
        <div>
          <h2 className="text-lg font-semibold">축 (Axis)</h2>
          <p className="text-sm text-gray-600">
            AI가 이슈와 최근 기사를 분석해 축을 제안합니다. 승인한 축만 본문 생성에 쓰입니다.
          </p>
        </div>
        <div className="flex gap-2">
          {!finalized && (
            <button
              onClick={() => runM.mutate()}
              disabled={runM.isPending}
              className="px-3 py-1.5 rounded bg-accent text-white text-sm disabled:opacity-50"
            >
              {runM.isPending ? 'AI 호출 중...' : 'AI 축 제안 실행'}
            </button>
          )}
          {finalized ? (
            <button
              onClick={() => unlockM.mutate()}
              className="px-3 py-1.5 rounded border text-sm"
            >
              확정 해제
            </button>
          ) : (
            <button
              onClick={() => finalizeM.mutate()}
              disabled={allAxes.length === 0 || finalizeM.isPending}
              className="px-3 py-1.5 rounded bg-emerald-600 text-white text-sm disabled:opacity-50"
            >
              축 확정하고 다음 단계로
            </button>
          )}
        </div>
      </header>

      {runM.isError && (
        <div className="text-sm text-red-600 bg-red-50 border border-red-200 rounded p-3">
          {(runM.error as Error).message}
        </div>
      )}

      {finalized && (
        <div className="text-sm bg-emerald-50 border border-emerald-200 text-emerald-800 rounded p-3">
          축이 {new Date(issue.axesFinalizedAt!).toLocaleString()}에 확정됐습니다. 이제 분류·본문
          생성 파이프라인이 돌 수 있습니다.
        </div>
      )}

      {/* 대기 중 제안 */}
      <div>
        <h3 className="text-sm font-medium mb-2">대기 중 제안 ({pending.length})</h3>
        {pending.length === 0 ? (
          <p className="text-sm text-gray-500">대기 중인 제안이 없습니다.</p>
        ) : (
          <ul className="space-y-2">
            {pending.map((p) => (
              <ProposalCard
                key={p.id}
                p={p}
                disabled={finalized}
                onApprove={() => approveM.mutate(p.id)}
                onReject={(note) => rejectM.mutate({ id: p.id, note })}
              />
            ))}
          </ul>
        )}
      </div>

      {/* 승인된 축 목록 */}
      <div>
        <h3 className="text-sm font-medium mb-2">승인된 축 ({allAxes.length})</h3>
        {allAxes.length === 0 ? (
          <p className="text-sm text-gray-500">아직 승인된 축이 없습니다.</p>
        ) : (
          <ul className="divide-y border rounded bg-white">
            {allAxes.map((a, i) => (
              <li key={a.id} className="px-3 py-2 flex gap-3">
                <span className="text-xs text-gray-400 mt-0.5 w-5">{i + 1}</span>
                <div className="flex-1">
                  <div className="font-medium text-sm">{a.name}</div>
                  {a.description && (
                    <div className="text-xs text-gray-600 mt-0.5">{a.description}</div>
                  )}
                </div>
              </li>
            ))}
          </ul>
        )}
      </div>

      {/* 수동 추가 */}
      {!finalized && (
        <div>
          <h3 className="text-sm font-medium mb-2">축 직접 추가</h3>
          <form
            onSubmit={(e) => {
              e.preventDefault();
              if (!manualName.trim()) return;
              manualM.mutate(
                { name: manualName.trim(), description: manualDesc.trim() || undefined },
                {
                  onSuccess: () => {
                    setManualName('');
                    setManualDesc('');
                  },
                },
              );
            }}
            className="grid grid-cols-1 md:grid-cols-[1fr_2fr_auto] gap-2"
          >
            <input
              className="border rounded px-2 py-1.5 text-sm"
              placeholder="축 이름"
              value={manualName}
              onChange={(e) => setManualName(e.target.value)}
            />
            <input
              className="border rounded px-2 py-1.5 text-sm"
              placeholder="설명 (선택)"
              value={manualDesc}
              onChange={(e) => setManualDesc(e.target.value)}
            />
            <button
              type="submit"
              disabled={manualM.isPending}
              className="px-3 py-1.5 rounded bg-ink text-white text-sm disabled:opacity-50"
            >
              추가
            </button>
          </form>
        </div>
      )}

      {rejected.length > 0 && (
        <details className="text-sm">
          <summary className="cursor-pointer text-gray-500">
            반려된 제안 ({rejected.length}) 보기
          </summary>
          <ul className="mt-2 space-y-1 pl-4">
            {rejected.map((p) => (
              <li key={p.id} className="text-xs text-gray-500">
                <span className="line-through">{p.name}</span>
                {p.note && <span className="ml-2">— {p.note}</span>}
              </li>
            ))}
          </ul>
        </details>
      )}
    </section>
  );
}

function ProposalCard({
  p,
  disabled,
  onApprove,
  onReject,
}: {
  p: AxisProposal;
  disabled: boolean;
  onApprove: () => void;
  onReject: (note?: string) => void;
}) {
  const [rejecting, setRejecting] = useState(false);
  const [note, setNote] = useState('');

  return (
    <li className="border rounded bg-white p-3">
      <div className="flex items-start gap-3">
        <div className="text-xs font-mono bg-gray-100 rounded px-1.5 py-0.5 mt-0.5">
          #{p.priority}
        </div>
        <div className="flex-1">
          <div className="font-semibold text-sm">{p.name}</div>
          {p.description && (
            <div className="text-xs text-gray-700 mt-0.5">{p.description}</div>
          )}
          <div className="text-xs text-gray-600 mt-2 bg-amber-50 border border-amber-100 rounded p-2">
            <span className="font-medium text-amber-800">제안 근거:</span> {p.reason}
          </div>
        </div>
        {!disabled && !rejecting && (
          <div className="flex flex-col gap-1">
            <button
              onClick={onApprove}
              className="px-2 py-1 rounded bg-emerald-600 text-white text-xs"
            >
              승인
            </button>
            <button
              onClick={() => setRejecting(true)}
              className="px-2 py-1 rounded border text-xs"
            >
              반려
            </button>
          </div>
        )}
      </div>
      {rejecting && (
        <div className="mt-2 flex gap-2">
          <input
            className="flex-1 border rounded px-2 py-1 text-xs"
            placeholder="반려 사유 (선택)"
            value={note}
            onChange={(e) => setNote(e.target.value)}
          />
          <button
            onClick={() => {
              onReject(note || undefined);
              setRejecting(false);
              setNote('');
            }}
            className="px-2 py-1 rounded bg-red-600 text-white text-xs"
          >
            반려 확정
          </button>
          <button
            onClick={() => setRejecting(false)}
            className="px-2 py-1 rounded border text-xs"
          >
            취소
          </button>
        </div>
      )}
    </li>
  );
}
