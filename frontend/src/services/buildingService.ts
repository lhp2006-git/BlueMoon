import { apiClient } from '@/services/apiClient';
import type { ApiResponse, PageQueryParams, PageResponse } from '@/types/api';
import type {
  Building,
  BuildingStaff,
  BuildingStatistics,
  BuildingStatus,
} from '@/types/domain';

export interface BuildingQueryParams extends PageQueryParams {
  keyword?: string;
  status?: BuildingStatus;
}

export interface CreateBuildingInput {
  buildingCode: string;
  buildingName: string;
  address: string;
}

export interface UpdateBuildingInput {
  buildingCode: string;
  buildingName: string;
  address: string;
  status: BuildingStatus;
}

export const buildingService = {
  async list(params?: BuildingQueryParams): Promise<PageResponse<Building>> {
    const response = await apiClient.get<ApiResponse<PageResponse<Building>>>('/api/buildings', {
      params,
    });
    return response.data.data;
  },

  async getById(buildingId: number): Promise<Building> {
    const response = await apiClient.get<ApiResponse<Building>>(`/api/buildings/${buildingId}`);
    return response.data.data;
  },

  async getStatistics(buildingId: number): Promise<BuildingStatistics> {
    const response = await apiClient.get<ApiResponse<BuildingStatistics>>(
      `/api/buildings/${buildingId}/statistics`
    );
    return response.data.data;
  },

  async listStaff(buildingId: number): Promise<BuildingStaff[]> {
    const response = await apiClient.get<ApiResponse<BuildingStaff[]>>(
      `/api/buildings/${buildingId}/staff`
    );
    return response.data.data;
  },

  async create(payload: CreateBuildingInput): Promise<Building> {
    const response = await apiClient.post<ApiResponse<Building>>('/api/buildings', payload);
    return response.data.data;
  },

  async update(buildingId: number, payload: UpdateBuildingInput): Promise<Building> {
    const response = await apiClient.put<ApiResponse<Building>>(
      `/api/buildings/${buildingId}`,
      payload
    );
    return response.data.data;
  },
};
