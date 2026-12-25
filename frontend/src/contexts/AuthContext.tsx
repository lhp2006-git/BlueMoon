import { createContext, useCallback, useEffect, useMemo, useState, type ReactNode } from 'react';
import { authService } from '@/services/authService';
import {
  getStoredToken,
  getTokenExpiresAt,
  isStoredTokenExpired,
  setStoredToken,
} from '@/services/apiClient';
import type { CurrentUser, LoginPayload, RoleCode } from '@/types/domain';

export interface AuthContextValue {
  user: CurrentUser | null;
  isAuthenticated: boolean;
  isLoading: boolean;
  sessionExpired: boolean;
  login: (payload: LoginPayload) => Promise<void>;
  logout: () => Promise<void>;
  refreshProfile: () => Promise<CurrentUser>;
  clearSessionExpired: () => void;
  hasAnyRole: (roles: RoleCode[]) => boolean;
}

export const AuthContext = createContext<AuthContextValue | null>(null);

export function AuthProvider({ children }: { children: ReactNode }) {
  const [user, setUser] = useState<CurrentUser | null>(null);
  const [isLoading, setIsLoading] = useState<boolean>(true);
  const [sessionExpired, setSessionExpired] = useState<boolean>(false);

  const bootstrap = useCallback(async () => {
    const token = getStoredToken();
    if (!token) {
      setUser(null);
      setIsLoading(false);
      return;
    }
    if (isStoredTokenExpired()) {
      setStoredToken(null);
      setUser(null);
      setSessionExpired(true);
      setIsLoading(false);
      return;
    }
    try {
      const current = await authService.getCurrentUser();
      setUser(current);
      setSessionExpired(false);
    } catch {
      setStoredToken(null);
      setUser(null);
      setSessionExpired(true);
    } finally {
      setIsLoading(false);
    }
  }, []);

  useEffect(() => {
    void bootstrap();

    const handleSessionExpired = () => {
      setStoredToken(null);
      setUser(null);
      setSessionExpired(true);
    };

    window.addEventListener('bluemoon:session-expired', handleSessionExpired);
    return () => {
      window.removeEventListener('bluemoon:session-expired', handleSessionExpired);
    };
  }, [bootstrap]);

  // Proactive timer when token expires while user is idle on a page
  useEffect(() => {
    if (!user) {
      return;
    }
    const expiresAt = getTokenExpiresAt();
    if (!expiresAt) {
      return;
    }
    const remainingMs = expiresAt - Date.now();
    if (remainingMs <= 0) {
      setStoredToken(null);
      setUser(null);
      setSessionExpired(true);
      return;
    }
    const timer = window.setTimeout(() => {
      setStoredToken(null);
      setUser(null);
      setSessionExpired(true);
    }, remainingMs);

    return () => window.clearTimeout(timer);
  }, [user]);

  const login = useCallback(async (payload: LoginPayload) => {
    await authService.login(payload);
    // Always fetch authoritative user profile & roles from GET /api/auth/me
    const authoritativeUser = await authService.getCurrentUser();
    setUser(authoritativeUser);
    setSessionExpired(false);
  }, []);

  const logout = useCallback(async () => {
    await authService.logout();
    setUser(null);
    setSessionExpired(false);
  }, []);

  const refreshProfile = useCallback(async () => {
    const current = await authService.getCurrentUser();
    setUser(current);
    return current;
  }, []);

  const clearSessionExpired = useCallback(() => {
    setSessionExpired(false);
  }, []);

  const hasAnyRole = useCallback(
    (roles: RoleCode[]) => {
      if (!user) {
        return false;
      }
      const userRoles = new Set<RoleCode>([
        ...(user.roles ?? []),
        ...(user.buildingRoles ?? []).map((br) => br.roleCode),
      ]);
      return roles.some((role) => userRoles.has(role));
    },
    [user]
  );

  const value = useMemo<AuthContextValue>(
    () => ({
      user,
      isAuthenticated: user !== null,
      isLoading,
      sessionExpired,
      login,
      logout,
      refreshProfile,
      clearSessionExpired,
      hasAnyRole,
    }),
    [
      user,
      isLoading,
      sessionExpired,
      login,
      logout,
      refreshProfile,
      clearSessionExpired,
      hasAnyRole,
    ]
  );

  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>;
}
