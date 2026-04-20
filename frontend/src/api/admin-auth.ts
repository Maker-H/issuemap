import { api } from './client';

export interface LoginResponse {
  accessToken: string;
  user: { id: number; email: string; name: string; role: string };
}

export async function login(email: string, password: string): Promise<LoginResponse> {
  const { data } = await api.post('/admin/auth/login', { email, password });
  return data;
}
