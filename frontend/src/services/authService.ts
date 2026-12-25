import { apiClient, setStoredToken } from '@/services/apiClient';
import type { ApiResponse } from '@/types/api';
import type {
  ChangePasswordPayload,
  CurrentUser,
  LoginPayload,
  LoginResult,
} from '@/types/domain';

export const authService = {
  async login(payload: LoginPayload): Promise<LoginResult> {
    const response = await apiClient.post<ApiResponse<LoginResult>>('/api/auth/login', payload);
    const result = response.data.data;
    setStoredToken(result.accessToken, result.expiresInMs);
    return result;
  },

  async getCurrentUser(): Promise<CurrentUser> {
    const response = await apiClient.get<ApiResponse<CurrentUser>>('/api/auth/me');
    return response.data.data;
  },

  async changePassword(payload: ChangePasswordPayload): Promise<void> {
    await apiClient.post<ApiResponse<null>>('/api/auth/change-password', payload);
  },

  async logout(): Promise<void> {
    try {
      await apiClient.post('/api/auth/logout');
    } finally {
      setStoredToken(null);
    }
  },
};
