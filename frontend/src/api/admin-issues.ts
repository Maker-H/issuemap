import { api } from './client';
import type { Axis, Issue } from '../types';

export async function listIssuesAdmin(): Promise<Issue[]> {
  const { data } = await api.get('/admin/issues');
  return data;
}

export async function createIssueAdmin(payload: {
  slug: string;
  title: string;
  description?: string;
}): Promise<Issue> {
  const { data } = await api.post('/admin/issues', payload);
  return data;
}

export async function listAxes(issueId: number): Promise<Axis[]> {
  const { data } = await api.get(`/admin/issues/${issueId}/axes`);
  return data;
}

export async function addAxis(
  issueId: number,
  payload: { name: string; description?: string; orderIndex?: number },
): Promise<Axis> {
  const { data } = await api.post(`/admin/issues/${issueId}/axes`, payload);
  return data;
}

export async function triggerBaseRewrite(issueId: number) {
  await api.post(`/admin/issues/${issueId}/trigger-base-rewrite`);
}

export async function triggerUpdateScan(issueId: number) {
  await api.post(`/admin/issues/${issueId}/trigger-update-scan`);
}
