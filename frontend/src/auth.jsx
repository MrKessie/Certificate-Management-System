import { createContext, useCallback, useContext, useEffect, useState } from 'react';
import { request } from './api/client';
import { api } from './api/endpoints';

const AuthContext = createContext(null);

// user: undefined while loading, null when signed out, otherwise { userId, fullName, role }
export function AuthProvider({ children }) {
  const [user, setUser] = useState(undefined);

  const refresh = useCallback(async () => {
    try {
      const info = await request(api.userInfo); // empty (204) when nobody is signed in
      setUser(info?.role ? { ...info, isAdmin: info.role === 'ROLE_ADMIN' } : null);
    } catch {
      setUser(null);
    }
  }, []);

  useEffect(() => {
    refresh();
    const onUnauthorized = () => setUser(null);
    window.addEventListener('cms:unauthorized', onUnauthorized);
    return () => window.removeEventListener('cms:unauthorized', onUnauthorized);
  }, [refresh]);

  const login = useCallback(async (userId, password) => {
    const body = new URLSearchParams({ userId, password });
    await request(api.login, {
      method: 'POST',
      body,
      headers: { 'Content-Type': 'application/x-www-form-urlencoded' },
    });
    await refresh();
  }, [refresh]);

  const logout = useCallback(async () => {
    try {
      await request(api.logout, { method: 'POST' });
    } finally {
      setUser(null);
    }
  }, []);

  return <AuthContext.Provider value={{ user, login, logout, refresh }}>{children}</AuthContext.Provider>;
}

export function useAuth() {
  return useContext(AuthContext);
}

export function homeFor(user) {
  return user?.isAdmin ? '/admin/dashboard' : '/client/dashboard';
}
