import axios, { AxiosError, InternalAxiosRequestConfig } from 'axios';
import { ENV } from '@/utils/env';
import type { ApiResponse } from '@/types/api';

const TOKEN_STORAGE_KEY = 'bluemoon_access_token';
const TOKEN_EXPIRES_AT_KEY = 'bluemoon_token_expires_at';

export function getStoredToken(): string | null {
  return sessionStorage.getItem(TOKEN_STORAGE_KEY);
}

export function getTokenExpiresAt(): number | null {
  const raw = sessionStorage.getItem(TOKEN_EXPIRES_AT_KEY);
  if (!raw) {
    return null;
  }
  const parsed = Number(raw);
  return Number.isFinite(parsed) ? parsed : null;
}

export function isStoredTokenExpired(): boolean {
  const expiresAt = getTokenExpiresAt();
  if (expiresAt === null) {
    return false;
  }
  return Date.now() >= expiresAt;
}

export function setStoredToken(token: string | null, expiresInMs?: number): void {
  if (token) {
    sessionStorage.setItem(TOKEN_STORAGE_KEY, token);
    if (typeof expiresInMs === 'number' && expiresInMs > 0) {
      sessionStorage.setItem(TOKEN_EXPIRES_AT_KEY, String(Date.now() + expiresInMs));
    }
  } else {
    sessionStorage.removeItem(TOKEN_STORAGE_KEY);
    sessionStorage.removeItem(TOKEN_EXPIRES_AT_KEY);
  }
}

export class ApiClientError extends Error {
  public readonly status: number;
  public readonly code: string;
  public readonly fieldErrors?: Array<{ field: string; message: string }>;

  constructor(
    message: string,
    status: number,
    code = 'API_ERROR',
    fieldErrors?: Array<{ field: string; message: string }>
  ) {
    super(message);
    this.name = 'ApiClientError';
    this.status = status;
    this.code = code;
    this.fieldErrors = fieldErrors;
  }
}

export const apiClient = axios.create({
  baseURL: ENV.API_BASE_URL,
  timeout: 15000,
  withCredentials: true,
  headers: {
    'Content-Type': 'application/json',
  },
});

apiClient.interceptors.request.use((config: InternalAxiosRequestConfig) => {
  const url = config.url ?? '';
  const isLoginRequest = url.includes('/api/auth/login');
  const token = getStoredToken();

  if (token && !isLoginRequest) {
    if (isStoredTokenExpired()) {
      setStoredToken(null);
      window.dispatchEvent(new CustomEvent('bluemoon:session-expired'));
      return Promise.reject(
        new ApiClientError('Phiên đăng nhập đã hết hạn. Vui lòng đăng nhập lại.', 401, 'TOKEN_EXPIRED')
      );
    }
    if (config.headers) {
      config.headers.Authorization = `Bearer ${token}`;
    }
  }
  return config;
});

apiClient.interceptors.response.use(
  (response) => response,
  (error: AxiosError<ApiResponse<unknown>>) => {
    const status = error.response?.status ?? 0;
    const body = error.response?.data;
    const requestUrl = error.config?.url ?? '';
    const isLoginRequest = requestUrl.includes('/api/auth/login');

    if (status === 401 && !isLoginRequest && getStoredToken() !== null) {
      setStoredToken(null);
      window.dispatchEvent(new CustomEvent('bluemoon:session-expired'));
    }

    const message =
      body?.message ??
      (status === 0
        ? 'Không thể kết nối tới máy chủ. Vui lòng kiểm tra Backend API.'
        : error.message || 'Đã xảy ra lỗi không xác định');

    return Promise.reject(
      new ApiClientError(message, status, body?.code ?? 'HTTP_ERROR', body?.errors)
    );
  }
);
