import { apiClient } from '@/services/apiClient';
import type { ApiResponse, PageQueryParams, PageResponse } from '@/types/api';
import type { AdminUser, RoleCode } from '@/types/domain';

export interface CreateUserInput {
  email: string;
  password: string;
  fullName: string;
  phone?: string | null;
}

export interface AssignBuildingRoleInput {
  buildingId: number;
  roleCode: 'MANAGER' | 'ACCOUNTANT';
}

export const userAdminService = {
  async list(params?: PageQueryParams): Promise<PageResponse<AdminUser>> {
    const response = await apiClient.get<ApiResponse<PageResponse<AdminUser>>>('/api/admin/users', {
      params,
    });
    return response.data.data;
  },

  async create(payload: CreateUserInput): Promise<AdminUser> {
    const response = await apiClient.post<ApiResponse<AdminUser>>('/api/admin/users', payload);
    return response.data.data;
  },

  async assignRole(userId: number, roleCode: RoleCode): Promise<void> {
    await apiClient.post(`/api/admin/users/${userId}/roles`, { roleCode });
  },

  async assignBuildingRole(userId: number, payload: AssignBuildingRoleInput): Promise<void> {
    await apiClient.post(`/api/admin/users/${userId}/building-roles`, payload);
  },

  async lock(userId: number): Promise<AdminUser> {
    const response = await apiClient.patch<ApiResponse<AdminUser>>(`/api/admin/users/${userId}/lock`);
    return response.data.data;
  },

  async unlock(userId: number): Promise<AdminUser> {
    const response = await apiClient.patch<ApiResponse<AdminUser>>(`/api/admin/users/${userId}/unlock`);
    return response.data.data;
  },
};
