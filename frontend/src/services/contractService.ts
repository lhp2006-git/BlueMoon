import { apiClient } from '@/services/apiClient';
import type { ApiResponse, PageQueryParams, PageResponse } from '@/types/api';
import type { Contract, ContractStatus } from '@/types/domain';

export interface ContractQueryParams extends PageQueryParams {
  apartmentId?: number;
  status?: ContractStatus;
  residentId?: number;
}

export interface CreateContractInput {
  apartmentId: number;
  lessorResidentId: number;
  tenantResidentId: number;
  contractNumber: string;
  startDate: string;
  endDate: string;
  monthlyRent: number;
  depositAmount: number;
  contractStatus: ContractStatus;
  notes?: string | null;
}

export interface UpdateContractInput {
  startDate: string;
  endDate: string;
  monthlyRent: number;
  depositAmount: number;
  contractStatus: ContractStatus;
  notes?: string | null;
}

export const contractService = {
  async list(params?: ContractQueryParams): Promise<PageResponse<Contract>> {
    const response = await apiClient.get<ApiResponse<PageResponse<Contract>>>('/api/contracts', {
      params,
    });
    return response.data.data;
  },

  async create(payload: CreateContractInput): Promise<Contract> {
    const response = await apiClient.post<ApiResponse<Contract>>('/api/contracts', payload);
    return response.data.data;
  },

  async update(contractId: number, payload: UpdateContractInput): Promise<Contract> {
    const response = await apiClient.put<ApiResponse<Contract>>(
      `/api/contracts/${contractId}`,
      payload
    );
    return response.data.data;
  },
};
