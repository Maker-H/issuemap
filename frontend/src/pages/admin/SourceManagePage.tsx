import { FormEvent, useState } from 'react';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { createSource, deleteSource, listSources } from '../../api/admin-sources';
import type { SourceType } from '../../types';

export default function SourceManagePage() {
  const qc = useQueryClient();
  const { data: sources } = useQuery({ queryKey: ['admin', 'sources'], queryFn: listSources });

  const create = useMutation({
    mutationFn: createSource,
    onSuccess: () => qc.invalidateQueries({ queryKey: ['admin', 'sources'] }),
  });
  const del = useMutation({
    mutationFn: deleteSource,
    onSuccess: () => qc.invalidateQueries({ queryKey: ['admin', 'sources'] }),
  });

  const [type, setType] = useState<SourceType>('RSS');
  const [name, setName] = useState('');
  const [url, setUrl] = useState('');
  const [tier, setTier] = useState('B');

  function onCreate(e: FormEvent) {
    e.preventDefault();
    create.mutate({ type, name, url, credibilityTier: tier });
    setName('');
    setUrl('');
  }

  return (
    <div className="space-y-8">
      <h1 className="text-2xl font-bold">소스 관리</h1>

      <form onSubmit={onCreate} className="bg-white border border-ink-300/60 rounded p-4 grid grid-cols-5 gap-3">
        <select
          value={type}
          onChange={(e) => setType(e.target.value as SourceType)}
          className="border border-ink-300 rounded px-2 py-2"
        >
          <option value="RSS">RSS</option>
          <option value="YOUTUBE">YouTube</option>
          <option value="BLOG">Blog</option>
        </select>
        <input
          placeholder="이름"
          className="border border-ink-300 rounded px-3 py-2 col-span-1"
          value={name}
          onChange={(e) => setName(e.target.value)}
          required
        />
        <input
          placeholder="URL / feed"
          className="border border-ink-300 rounded px-3 py-2 col-span-2"
          value={url}
          onChange={(e) => setUrl(e.target.value)}
          required
        />
        <select
          value={tier}
          onChange={(e) => setTier(e.target.value)}
          className="border border-ink-300 rounded px-2 py-2"
        >
          <option value="S">S</option>
          <option value="A">A</option>
          <option value="B">B</option>
        </select>
        <button type="submit" className="col-span-5 bg-accent text-white rounded py-2">
          소스 추가
        </button>
      </form>

      <table className="w-full text-sm">
        <thead className="text-left text-ink-500 text-xs uppercase tracking-wider">
          <tr>
            <th className="py-2">타입</th>
            <th>이름</th>
            <th>URL</th>
            <th>등급</th>
            <th>활성</th>
            <th>마지막 크롤</th>
            <th></th>
          </tr>
        </thead>
        <tbody className="divide-y divide-ink-300/60">
          {sources?.map((s) => (
            <tr key={s.id}>
              <td className="py-2">{s.type}</td>
              <td>{s.name}</td>
              <td className="max-w-xs truncate">
                <a href={s.url} target="_blank" rel="noreferrer" className="hover:text-accent underline">
                  {s.url}
                </a>
              </td>
              <td>{s.credibilityTier}</td>
              <td>{s.isActive ? '✓' : '—'}</td>
              <td className="text-xs text-ink-500">
                {s.lastCrawledAt ? new Date(s.lastCrawledAt).toLocaleString('ko-KR') : '—'}
              </td>
              <td>
                <button
                  onClick={() => del.mutate(s.id)}
                  className="text-red-700 text-xs hover:underline"
                >
                  삭제
                </button>
              </td>
            </tr>
          ))}
        </tbody>
      </table>
    </div>
  );
}
