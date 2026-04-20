import { useCallback, useEffect, useState } from 'react';

const KEY = 'issuemap.accessToken';
const USER_KEY = 'issuemap.user';

export interface AuthUser {
  id: number;
  email: string;
  name: string;
  role: string;
}

export function useAuth() {
  const [token, setTokenState] = useState<string | null>(() => localStorage.getItem(KEY));
  const [user, setUserState] = useState<AuthUser | null>(() => {
    const s = localStorage.getItem(USER_KEY);
    return s ? (JSON.parse(s) as AuthUser) : null;
  });

  useEffect(() => {
    const onStorage = () => setTokenState(localStorage.getItem(KEY));
    window.addEventListener('storage', onStorage);
    return () => window.removeEventListener('storage', onStorage);
  }, []);

  const setAuth = useCallback((t: string, u: AuthUser) => {
    localStorage.setItem(KEY, t);
    localStorage.setItem(USER_KEY, JSON.stringify(u));
    setTokenState(t);
    setUserState(u);
  }, []);

  const logout = useCallback(() => {
    localStorage.removeItem(KEY);
    localStorage.removeItem(USER_KEY);
    setTokenState(null);
    setUserState(null);
  }, []);

  return { token, user, setAuth, logout };
}
