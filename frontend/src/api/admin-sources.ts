import { api } from './client';
import type { Source, SourceType } from '../types';

export async function listSources(): Promise<Source[]> {
  const { data } = await api.get('/admin/sources');
  return data;
}

export async function createSource(payload: {
  type: SourceType;
  name: string;
  url: string;
  externalRef?: string;
  credibilityTier?: string;
  language?: string;
  isActive?: boolean;
}): Promise<Source> {
  const { data } = await api.post('/admin/sources', payload);
  return data;
}

export async function deleteSource(id: number) {
  await api.delete(`/admin/sources/${id}`);
}
