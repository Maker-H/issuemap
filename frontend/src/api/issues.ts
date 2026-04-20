import { api } from './client';
import type { IssueDetail, IssueSummary } from '../types';

export async function listIssues(): Promise<IssueSummary[]> {
  const { data } = await api.get('/issues');
  return data;
}

export async function getIssueDetail(slug: string): Promise<IssueDetail> {
  const { data } = await api.get(`/issues/${slug}`);
  return data;
}
