import { createContext, useCallback, useContext, useEffect, useState } from 'react';
import { request } from './api/client';
import { api } from './api/endpoints';

const AuthContext = createContext(null);

// user: undefined while loading, null when signed out, otherwise { userId, fullName, role }
export function AuthProvider({ children }) {
  const [user, setUser] = useState(undefined);
  // True after the user signed out on purpose: the next sign-in then starts at the dashboard,
  // not at the page the previous user had open
  const [signedOut, setSignedOut] = useState(false);

  const refresh = useCallback(async () => {
    try {
      const info = await request(api.userInfo); // empty (204) when nobody is signed in
      setUser(info?.role ? {
        ...info,
        isAdmin: info.role === 'ROLE_ADMIN',
        mustChangePassword: info.mustChangePassword === 'true',
        twoFactorEnabled: info.twoFactorEnabled === 'true',
      } : null);
    } catch {
      setUser(null);
    }
  }, []);

  useEffect(() => {
    refresh();
    const onUnauthorized = () => setUser(null);
    window.addEventListener('cms:unauthorized', onUnauthorized);
    window.addEventListener('cms:must-change-password', refresh);
    return () => {
      window.removeEventListener('cms:unauthorized', onUnauthorized);
      window.removeEventListener('cms:must-change-password', refresh);
    };
  }, [refresh]);

  /** Returns { twoFactor: true } when the account needs a code from an authenticator app next. */
  const login = useCallback(async (userId, password) => {
    const body = new URLSearchParams({ userId, password });
    const result = await request(api.login, {
      method: 'POST',
      body,
      headers: { 'Content-Type': 'application/x-www-form-urlencoded' },
    });
    if (result?.twoFactor) return { twoFactor: true };
    setSignedOut(false);
    await refresh();
    return {};
  }, [refresh]);

  const verifyTwoFactor = useCallback(async (code) => {
    const body = new URLSearchParams({ code });
    await request(api.account.twoFactorVerify, {
      method: 'POST',
      body,
      headers: { 'Content-Type': 'application/x-www-form-urlencoded' },
    });
    setSignedOut(false);
    await refresh();
  }, [refresh]);

  const logout = useCallback(async () => {
    try {
      await request(api.logout, { method: 'POST' });
    } finally {
      setSignedOut(true);
      setUser(null);
    }
  }, []);

  return <AuthContext.Provider value={{ user, signedOut, login, verifyTwoFactor, logout, refresh }}>{children}</AuthContext.Provider>;
}

export function useAuth() {
  return useContext(AuthContext);
}

export function homeFor(user) {
  return user?.isAdmin ? '/admin/dashboard' : '/client/dashboard';
}
