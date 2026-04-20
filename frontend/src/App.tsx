import { Navigate, Route, Routes } from 'react-router-dom';
import IssueListPage from './pages/IssueListPage';
import IssueDetailPage from './pages/IssueDetailPage';
import LoginPage from './pages/admin/LoginPage';
import AdminLayout from './pages/admin/AdminLayout';
import DashboardPage from './pages/admin/DashboardPage';
import ReviewQueuePage from './pages/admin/ReviewQueuePage';
import IssueManagePage from './pages/admin/IssueManagePage';
import IssueDetailAdminPage from './pages/admin/IssueDetailAdminPage';
import SourceManagePage from './pages/admin/SourceManagePage';
import { useAuth } from './hooks/useAuth';

function RequireAuth({ children }: { children: React.ReactNode }) {
  const { token } = useAuth();
  if (!token) return <Navigate to="/admin/login" replace />;
  return <>{children}</>;
}

export default function App() {
  return (
    <Routes>
      <Route path="/" element={<IssueListPage />} />
      <Route path="/issues/:slug" element={<IssueDetailPage />} />

      <Route path="/admin/login" element={<LoginPage />} />
      <Route
        path="/admin"
        element={
          <RequireAuth>
            <AdminLayout />
          </RequireAuth>
        }
      >
        <Route index element={<DashboardPage />} />
        <Route path="review" element={<ReviewQueuePage />} />
        <Route path="issues" element={<IssueManagePage />} />
        <Route path="issues/:id" element={<IssueDetailAdminPage />} />
        <Route path="sources" element={<SourceManagePage />} />
      </Route>

      <Route path="*" element={<Navigate to="/" replace />} />
    </Routes>
  );
}
