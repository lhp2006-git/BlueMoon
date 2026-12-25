import { apiClient } from '@/services/apiClient';
import type { ApiResponse, PageQueryParams, PageResponse } from '@/types/api';
import type {
  ApartmentOwnership,
  ApartmentResident,
  Resident,
  ResidentStatus,
} from '@/types/domain';

export interface ResidentQueryParams extends PageQueryParams {
  keyword?: string;
  status?: ResidentStatus;
  linkedToUser?: boolean;
}

export interface CreateResidentInput {
  userId?: number | null;
  fullName: string;
  phone?: string | null;
  email?: string | null;
  dateOfBirth?: string | null;
}

export interface UpdateResidentInput extends CreateResidentInput {
  status?: ResidentStatus;
}

export const residentService = {
  async list(params?: ResidentQueryParams): Promise<PageResponse<Resident>> {
    const response = await apiClient.get<ApiResponse<PageResponse<Resident>>>('/api/residents', {
      params,
    });
    return response.data.data;
  },

  async getById(residentId: number): Promise<Resident> {
    const response = await apiClient.get<ApiResponse<Resident>>(`/api/residents/${residentId}`);
    return response.data.data;
  },

  async create(payload: CreateResidentInput): Promise<Resident> {
    const response = await apiClient.post<ApiResponse<Resident>>('/api/residents', payload);
    return response.data.data;
  },

  async update(residentId: number, payload: UpdateResidentInput): Promise<Resident> {
    const response = await apiClient.put<ApiResponse<Resident>>(
      `/api/residents/${residentId}`,
      payload
    );
    return response.data.data;
  },

  async listOwnershipHistory(
    residentId: number,
    params?: PageQueryParams
  ): Promise<PageResponse<ApartmentOwnership>> {
    const response = await apiClient.get<ApiResponse<PageResponse<ApartmentOwnership>>>(
      `/api/residents/${residentId}/ownerships`,
      { params }
    );
    return response.data.data;
  },

  async listResidencyHistory(
    residentId: number,
    params?: PageQueryParams
  ): Promise<PageResponse<ApartmentResident>> {
    const response = await apiClient.get<ApiResponse<PageResponse<ApartmentResident>>>(
      `/api/residents/${residentId}/residencies`,
      { params }
    );
    return response.data.data;
  },
};
