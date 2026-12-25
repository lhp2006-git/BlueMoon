import { apiClient } from '@/services/apiClient';
import type { ApiResponse, PageQueryParams, PageResponse } from '@/types/api';
import type { FeeCalculationMethod, FeeType } from '@/types/domain';

export interface FeeTypeQueryParams extends PageQueryParams {
  buildingId?: number;
  includeGlobal?: boolean;
  calculationMethod?: FeeCalculationMethod;
  isActive?: boolean;
  effectiveDate?: string;
}

export interface CreateFeeTypeInput {
  buildingId?: number | null;
  feeName: string;
  description?: string | null;
  calculationMethod: FeeCalculationMethod;
  unitPrice: number;
  effectiveFrom: string;
  effectiveTo?: string | null;
}

export interface UpdateFeeTypeInput {
  feeName: string;
  description?: string | null;
  calculationMethod: FeeCalculationMethod;
  unitPrice: number;
  effectiveFrom: string;
  effectiveTo?: string | null;
  isActive: boolean;
}

export const feeTypeService = {
  async list(params?: FeeTypeQueryParams): Promise<PageResponse<FeeType>> {
    const response = await apiClient.get<ApiResponse<PageResponse<FeeType>>>('/api/fee-types', {
      params,
    });
    return response.data.data;
  },

  async create(payload: CreateFeeTypeInput): Promise<FeeType> {
    const response = await apiClient.post<ApiResponse<FeeType>>('/api/fee-types', payload);
    return response.data.data;
  },

  async update(feeTypeId: number, payload: UpdateFeeTypeInput): Promise<FeeType> {
    const response = await apiClient.put<ApiResponse<FeeType>>(
      `/api/fee-types/${feeTypeId}`,
      payload
    );
    return response.data.data;
  },
};
