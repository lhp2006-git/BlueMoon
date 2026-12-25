import { apiClient } from '@/services/apiClient';
import type { ApiResponse } from '@/types/api';

export type VehicleType = 'CAR' | 'MOTORBIKE' | 'BICYCLE' | 'ELECTRIC_BIKE';
export type VehicleStatus = 'PENDING' | 'ACTIVE' | 'REJECTED' | 'INACTIVE';
export type ParkingSlotStatus = 'AVAILABLE' | 'OCCUPIED' | 'MAINTENANCE' | 'INACTIVE';
export type ParkingAssignmentStatus = 'ACTIVE' | 'ENDED' | 'CANCELLED';

export interface VehicleResponse {
  vehicleId: number;
  residentId: number;
  residentName: string;
  vehicleType: VehicleType;
  licensePlate: string;
  brandModel: string | null;
  status: VehicleStatus;
  createdAt: string;
  updatedAt: string;
}

export interface CreateVehicleRequest {
  residentId?: number;
  vehicleType: VehicleType;
  licensePlate: string;
  brandModel?: string;
}

export interface ParkingSlotResponse {
  parkingSlotId: number;
  buildingId: number;
  buildingCode: string;
  slotCode: string;
  floorOrZone: string;
  vehicleTypeSupported: VehicleType;
  status: ParkingSlotStatus;
  createdAt: string;
}

export interface CreateParkingSlotRequest {
  buildingId: number;
  slotCode: string;
  floorOrZone: string;
  vehicleTypeSupported: VehicleType;
}

export interface ParkingAssignmentResponse {
  assignmentId: number;
  vehicleId: number;
  licensePlate: string;
  vehicleType: VehicleType;
  parkingSlotId: number;
  slotCode: string;
  floorOrZone: string;
  validFrom: string;
  validTo: string | null;
  status: ParkingAssignmentStatus;
  approvedByUserId: number;
  createdAt: string;
}

export interface CreateParkingAssignmentRequest {
  vehicleId: number;
  parkingSlotId: number;
  validFrom: string;
  validTo?: string | null;
}

export const parkingService = {
  async listMyVehicles(): Promise<VehicleResponse[]> {
    const res = await apiClient.get<ApiResponse<VehicleResponse[]>>('/api/vehicles/my');
    return res.data.data;
  },

  async listAllVehicles(status?: VehicleStatus): Promise<VehicleResponse[]> {
    const res = await apiClient.get<ApiResponse<VehicleResponse[]>>('/api/vehicles', {
      params: status ? { status } : undefined,
    });
    return res.data.data;
  },

  async registerVehicle(payload: CreateVehicleRequest): Promise<VehicleResponse> {
    const res = await apiClient.post<ApiResponse<VehicleResponse>>('/api/vehicles', payload);
    return res.data.data;
  },

  async listSlots(buildingId?: number, status?: ParkingSlotStatus): Promise<ParkingSlotResponse[]> {
    const res = await apiClient.get<ApiResponse<ParkingSlotResponse[]>>('/api/parking-slots', {
      params: { buildingId, status },
    });
    return res.data.data;
  },

  async createSlot(payload: CreateParkingSlotRequest): Promise<ParkingSlotResponse> {
    const res = await apiClient.post<ApiResponse<ParkingSlotResponse>>('/api/parking-slots', payload);
    return res.data.data;
  },

  async listAssignments(status?: ParkingAssignmentStatus): Promise<ParkingAssignmentResponse[]> {
    const res = await apiClient.get<ApiResponse<ParkingAssignmentResponse[]>>('/api/parking-assignments', {
      params: status ? { status } : undefined,
    });
    return res.data.data;
  },

  async createAssignment(payload: CreateParkingAssignmentRequest): Promise<ParkingAssignmentResponse> {
    const res = await apiClient.post<ApiResponse<ParkingAssignmentResponse>>('/api/parking-assignments', payload);
    return res.data.data;
  },

  async endAssignment(id: number): Promise<ParkingAssignmentResponse> {
    const res = await apiClient.patch<ApiResponse<ParkingAssignmentResponse>>(`/api/parking-assignments/${id}/end`);
    return res.data.data;
  },
};
