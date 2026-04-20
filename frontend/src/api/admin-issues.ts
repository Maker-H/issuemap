import { api } from './client';
import type { Axis, AxisProposal, Issue, PipelineStatus } from '../types';

export async function listIssuesAdmin(): Promise<Issue[]> {
  const { data } = await api.get('/admin/issues');
  return data;
}

export async function getIssueAdmin(issueId: number): Promise<Issue> {
  const { data } = await api.get(`/admin/issues/${issueId}`);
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

// Axis proposals ------------------------------------------------------

export async function listAxisProposals(issueId: number): Promise<AxisProposal[]> {
  const { data } = await api.get(`/admin/issues/${issueId}/axis-proposals`);
  return data;
}

export async function runAxisProposal(issueId: number): Promise<AxisProposal[]> {
  const { data } = await api.post(`/admin/issues/${issueId}/axis-proposals/run`);
  return data;
}

export async function approveAxisProposal(proposalId: number): Promise<Axis> {
  const { data } = await api.post(`/admin/axis-proposals/${proposalId}/approve`);
  return data;
}

export async function rejectAxisProposal(
  proposalId: number,
  note?: string,
): Promise<void> {
  await api.post(`/admin/axis-proposals/${proposalId}/reject`, { note });
}

export async function finalizeAxes(issueId: number): Promise<Issue> {
  const { data } = await api.post(`/admin/issues/${issueId}/axes/finalize`);
  return data;
}

export async function unlockAxes(issueId: number): Promise<Issue> {
  const { data } = await api.post(`/admin/issues/${issueId}/axes/unlock`);
  return data;
}

// Pipeline ------------------------------------------------------------

export async function getPipelineStatus(issueId: number): Promise<PipelineStatus> {
  const { data } = await api.get(`/admin/issues/${issueId}/pipeline-status`);
  return data;
}

// Generation triggers ------------------------------------------------

export async function triggerBaseRewrite(issueId: number) {
  await api.post(`/admin/issues/${issueId}/trigger-base-rewrite`);
}

export async function triggerUpdateScan(issueId: number) {
  await api.post(`/admin/issues/${issueId}/trigger-update-scan`);
}
