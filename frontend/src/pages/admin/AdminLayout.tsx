import { NavLink, Outlet, useNavigate } from 'react-router-dom';
import { useAuth } from '../../hooks/useAuth';

export default function AdminLayout() {
  const { user, logout } = useAuth();
  const navigate = useNavigate();

  const linkCls = ({ isActive }: { isActive: boolean }) =>
    `block px-3 py-2 rounded text-sm ${isActive ? 'bg-accent/10 text-accent font-medium' : 'text-ink-700 hover:bg-ink-300/20'}`;

  return (
    <div className="min-h-screen grid grid-cols-[240px_1fr]">
      <aside className="border-r border-ink-300/60 bg-white p-4 flex flex-col">
        <h1 className="text-lg font-bold mb-6">IssueMap Admin</h1>
        <nav className="space-y-1 flex-1">
          <NavLink to="/admin" end className={linkCls}>대시보드</NavLink>
          <NavLink to="/admin/review" className={linkCls}>검수 큐</NavLink>
          <NavLink to="/admin/issues" className={linkCls}>이슈 관리</NavLink>
          <NavLink to="/admin/sources" className={linkCls}>소스 관리</NavLink>
        </nav>
        <div className="border-t border-ink-300/60 pt-3 mt-3 text-xs text-ink-500">
          {user?.name}
          <button
            className="block mt-2 text-accent hover:underline"
            onClick={() => {
              logout();
              navigate('/admin/login');
            }}
          >
            로그아웃
          </button>
        </div>
      </aside>
      <main className="p-8 overflow-x-auto">
        <Outlet />
      </main>
    </div>
  );
}
