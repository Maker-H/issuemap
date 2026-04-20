import { api } from './client';
import type { ReviewItem, ReviewStatus, ReviewContentType } from '../types';

export async function listReviewQueue(
  status: ReviewStatus = 'PENDING',
  contentType?: ReviewContentType,
): Promise<ReviewItem[]> {
  const { data } = await api.get('/admin/review-items', {
    params: { status, contentType },
  });
  return data;
}

export async function approveReview(id: number, note?: string) {
  await api.post(`/admin/review-items/${id}/approve`, { note });
}

export async function editReview(id: number, bodyMarkdown: string, note?: string) {
  await api.post(`/admin/review-items/${id}/edit`, { bodyMarkdown, note });
}

export async function rejectReview(id: number, note?: string) {
  await api.post(`/admin/review-items/${id}/reject`, { note });
}
