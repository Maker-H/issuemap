import { FormEvent, useState } from 'react';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import {
  createIssueAdmin,
  listIssuesAdmin,
  triggerBaseRewrite,
  triggerUpdateScan,
} from '../../api/admin-issues';

export default function IssueManagePage() {
  const qc = useQueryClient();
  const { data: issues } = useQuery({ queryKey: ['admin', 'issues'], queryFn: listIssuesAdmin });

  const create = useMutation({
    mutationFn: createIssueAdmin,
    onSuccess: () => qc.invalidateQueries({ queryKey: ['admin', 'issues'] }),
  });

  const [slug, setSlug] = useState('');
  const [title, setTitle] = useState('');
  const [description, setDescription] = useState('');

  function onCreate(e: FormEvent) {
    e.preventDefault();
    create.mutate({ slug, title, description });
    setSlug('');
    setTitle('');
    setDescription('');
  }

  return (
    <div className="space-y-8">
      <h1 className="text-2xl font-bold">이슈 관리</h1>

      <form onSubmit={onCreate} className="bg-white border border-ink-300/60 rounded p-4 space-y-3">
        <div className="grid grid-cols-2 gap-3">
          <input
            placeholder="slug (ex. iran-2026)"
            className="border border-ink-300 rounded px-3 py-2"
            value={slug}
            onChange={(e) => setSlug(e.target.value)}
            required
          />
          <input
            placeholder="제목"
            className="border border-ink-300 rounded px-3 py-2"
            value={title}
            onChange={(e) => setTitle(e.target.value)}
            required
          />
        </div>
        <textarea
          placeholder="설명"
          className="w-full border border-ink-300 rounded px-3 py-2 h-20"
          value={description}
          onChange={(e) => setDescription(e.target.value)}
        />
        <button
          type="submit"
          disabled={create.isPending}
          className="px-4 py-2 bg-accent text-white rounded disabled:opacity-50"
        >
          이슈 추가
        </button>
      </form>

      <table className="w-full text-sm">
        <thead className="text-left text-ink-500 text-xs uppercase tracking-wider">
          <tr>
            <th className="py-2">Slug</th>
            <th>제목</th>
            <th>상태</th>
            <th>수정</th>
            <th>액션</th>
          </tr>
        </thead>
        <tbody className="divide-y divide-ink-300/60">
          {issues?.map((i) => (
            <tr key={i.id}>
              <td className="py-2 font-mono text-xs">{i.slug}</td>
              <td>{i.title}</td>
              <td>{i.status}</td>
              <td>{new Date(i.updatedAt).toLocaleDateString('ko-KR')}</td>
              <td className="space-x-2">
                <button
                  onClick={() => triggerUpdateScan(i.id)}
                  className="px-2 py-1 border border-ink-300 rounded text-xs"
                >
                  업데이트 스캔
                </button>
                <button
                  onClick={() => triggerBaseRewrite(i.id)}
                  className="px-2 py-1 border border-accent text-accent rounded text-xs"
                >
                  본문 리라이트
                </button>
              </td>
            </tr>
          ))}
        </tbody>
      </table>
    </div>
  );
}
