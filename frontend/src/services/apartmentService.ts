import { apiClient } from '@/services/apiClient';
import type { ApiResponse, PageQueryParams, PageResponse } from '@/types/api';
import type {
  Apartment,
  ApartmentOwnership,
  ApartmentResident,
  ApartmentStatus,
  RelationType,
  ResidencyStatus,
} from '@/types/domain';

export interface ApartmentQueryParams extends PageQueryParams {
  buildingId?: number;
  apartmentCode?: string;
  floorNumber?: number;
  status?: ApartmentStatus;
}

export interface ApartmentFormInput {
  apartmentCode: string;
  floorNumber: number;
  areaM2: number;
  bedroomCount: number;
}

export interface CreateOwnershipInput {
  residentId: number;
  ownershipShare: number;
  validFrom: string;
  validTo?: string | null;
}

export interface UpdateOwnershipInput {
  ownershipShare: number;
  validFrom: string;
  validTo?: string | null;
}

export interface CreateApartmentResidentInput {
  residentId: number;
  contractId?: number | null;
  relationType: RelationType;
  moveInDate: string;
  moveOutDate?: string | null;
  residentStatus?: ResidencyStatus;
}

export const apartmentService = {
  async list(params?: ApartmentQueryParams): Promise<PageResponse<Apartment>> {
    const response = await apiClient.get<ApiResponse<PageResponse<Apartment>>>('/api/apartments', {
      params,
    });
    return response.data.data;
  },

  async listByBuilding(
    buildingId: number,
    params?: Omit<ApartmentQueryParams, 'buildingId'>
  ): Promise<PageResponse<Apartment>> {
    const response = await apiClient.get<ApiResponse<PageResponse<Apartment>>>(
      `/api/buildings/${buildingId}/apartments`,
      { params }
    );
    return response.data.data;
  },

  async getById(apartmentId: number): Promise<Apartment> {
    const response = await apiClient.get<ApiResponse<Apartment>>(`/api/apartments/${apartmentId}`);
    return response.data.data;
  },

  async create(buildingId: number, payload: ApartmentFormInput): Promise<Apartment> {
    const response = await apiClient.post<ApiResponse<Apartment>>(
      `/api/buildings/${buildingId}/apartments`,
      payload
    );
    return response.data.data;
  },

  async update(apartmentId: number, payload: ApartmentFormInput): Promise<Apartment> {
    const response = await apiClient.put<ApiResponse<Apartment>>(
      `/api/apartments/${apartmentId}`,
      payload
    );
    return response.data.data;
  },

  async updateStatus(apartmentId: number, status: ApartmentStatus): Promise<Apartment> {
    const response = await apiClient.patch<ApiResponse<Apartment>>(
      `/api/apartments/${apartmentId}/status`,
      { status }
    );
    return response.data.data;
  },

  async listOwnerships(
    apartmentId: number,
    params?: PageQueryParams & { activeOnly?: boolean }
  ): Promise<PageResponse<ApartmentOwnership>> {
    const response = await apiClient.get<ApiResponse<PageResponse<ApartmentOwnership>>>(
      `/api/apartments/${apartmentId}/ownerships`,
      { params }
    );
    return response.data.data;
  },

  async createOwnership(
    apartmentId: number,
    payload: CreateOwnershipInput
  ): Promise<ApartmentOwnership> {
    const response = await apiClient.post<ApiResponse<ApartmentOwnership>>(
      `/api/apartments/${apartmentId}/ownerships`,
      payload
    );
    return response.data.data;
  },

  async updateOwnership(
    apartmentId: number,
    ownershipId: number,
    payload: UpdateOwnershipInput
  ): Promise<ApartmentOwnership> {
    const response = await apiClient.put<ApiResponse<ApartmentOwnership>>(
      `/api/apartments/${apartmentId}/ownerships/${ownershipId}`,
      payload
    );
    return response.data.data;
  },

  async listResidents(
    apartmentId: number,
    params?: PageQueryParams & { status?: ResidencyStatus; relationType?: RelationType }
  ): Promise<PageResponse<ApartmentResident>> {
    const response = await apiClient.get<ApiResponse<PageResponse<ApartmentResident>>>(
      `/api/apartments/${apartmentId}/residents`,
      { params }
    );
    return response.data.data;
  },

  async addResident(
    apartmentId: number,
    payload: CreateApartmentResidentInput
  ): Promise<ApartmentResident> {
    const response = await apiClient.post<ApiResponse<ApartmentResident>>(
      `/api/apartments/${apartmentId}/residents`,
      payload
    );
    return response.data.data;
  },

  async moveOutResident(
    apartmentId: number,
    apartmentResidentId: number,
    moveOutDate: string
  ): Promise<ApartmentResident> {
    const response = await apiClient.patch<ApiResponse<ApartmentResident>>(
      `/api/apartments/${apartmentId}/residents/${apartmentResidentId}/move-out`,
      { moveOutDate }
    );
    return response.data.data;
  },
};
