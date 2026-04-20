import { FormEvent, useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { login } from '../../api/admin-auth';
import { useAuth } from '../../hooks/useAuth';

export default function LoginPage() {
  const { setAuth } = useAuth();
  const navigate = useNavigate();
  const [email, setEmail] = useState('admin@issuemap.local');
  const [password, setPassword] = useState('');
  const [err, setErr] = useState<string | null>(null);
  const [busy, setBusy] = useState(false);

  async function onSubmit(e: FormEvent) {
    e.preventDefault();
    setErr(null);
    setBusy(true);
    try {
      const resp = await login(email, password);
      setAuth(resp.accessToken, resp.user);
      navigate('/admin');
    } catch (e: any) {
      setErr(e.response?.data?.error ?? '로그인 실패');
    } finally {
      setBusy(false);
    }
  }

  return (
    <div className="min-h-screen flex items-center justify-center px-4">
      <form onSubmit={onSubmit} className="w-full max-w-sm space-y-4 bg-white border border-ink-300/60 p-8 rounded">
        <h1 className="text-xl font-bold">관리자 로그인</h1>
        <label className="block">
          <span className="text-sm text-ink-700">이메일</span>
          <input
            type="email"
            className="mt-1 w-full border border-ink-300 rounded px-3 py-2"
            value={email}
            onChange={(e) => setEmail(e.target.value)}
            required
          />
        </label>
        <label className="block">
          <span className="text-sm text-ink-700">비밀번호</span>
          <input
            type="password"
            className="mt-1 w-full border border-ink-300 rounded px-3 py-2"
            value={password}
            onChange={(e) => setPassword(e.target.value)}
            required
          />
        </label>
        {err && <p className="text-red-600 text-sm">{err}</p>}
        <button
          type="submit"
          disabled={busy}
          className="w-full bg-accent text-white py-2 rounded hover:opacity-90 disabled:opacity-50"
        >
          {busy ? '로그인 중…' : '로그인'}
        </button>
      </form>
    </div>
  );
}
