/* eslint-disable react-refresh/only-export-components */
import { createContext, useCallback, useContext, useEffect, useMemo, useState } from 'react';
import type { ReactNode } from 'react';
import { login as loginApi } from '@/api/authService';
import type { AuthUser } from '@/types/auth';

const STORAGE_KEY = 'op_admin_auth';

interface AuthContextValue {
  user: AuthUser | null;
  token: string | null;
  login: (username: string, password: string) => Promise<void>;
  logout: () => void;
}

const AuthContext = createContext<AuthContextValue | null>(null);

interface StoredAuth {
  token: string;
  user: AuthUser;
}

function readStoredAuth(): StoredAuth | null {
  const raw = localStorage.getItem(STORAGE_KEY);
  if (!raw) return null;
  try {
    const parsed = JSON.parse(raw) as Partial<StoredAuth>;
    if (
      typeof parsed.token === 'string' &&
      parsed.user &&
      typeof parsed.user === 'object' &&
      typeof parsed.user.username === 'string'
    ) {
      return { token: parsed.token, user: parsed.user as AuthUser };
    }
  } catch {
    localStorage.removeItem(STORAGE_KEY);
  }
  return null;
}

export function AuthProvider({ children }: { children: ReactNode }) {
  const [stored, setStored] = useState<StoredAuth | null>(() => readStoredAuth());

  const login = useCallback(async (username: string, password: string) => {
    const result = await loginApi(username, password);
    const next: StoredAuth = { token: result.token, user: result.user };
    localStorage.setItem(STORAGE_KEY, JSON.stringify(next));
    setStored(next);
  }, []);

  const logout = useCallback(() => {
    localStorage.removeItem(STORAGE_KEY);
    setStored(null);
  }, []);

  useEffect(() => {
    if (!stored) localStorage.removeItem(STORAGE_KEY);
  }, [stored]);

  const value = useMemo<AuthContextValue>(
    () => ({ user: stored?.user ?? null, token: stored?.token ?? null, login, logout }),
    [stored, login, logout],
  );

  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>;
}

export function useAuth(): AuthContextValue {
  const ctx = useContext(AuthContext);
  if (!ctx) throw new Error('useAuth 必须在 AuthProvider 内使用');
  return ctx;
}
