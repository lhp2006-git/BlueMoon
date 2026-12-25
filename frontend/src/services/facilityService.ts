import { apiClient } from '@/services/apiClient';
import type { ApiResponse, PageResponse } from '@/types/api';
import type {
  BookingStatus,
  CreateFacilityBookingRequest,
  CreateFacilityRequest,
  Facility,
  FacilityAvailabilitySlot,
  FacilityBooking,
  FacilityStatus,
  UpdateFacilityRequest,
} from '@/types/facility';

export const facilityService = {
  listFacilities: async (params?: {
    buildingId?: number;
    status?: FacilityStatus;
    page?: number;
    size?: number;
  }) => {
    const res = await apiClient.get<ApiResponse<PageResponse<Facility>>>('/api/facilities', { params });
    return res.data.data;
  },

  getFacility: async (id: number) => {
    const res = await apiClient.get<ApiResponse<Facility>>(`/api/facilities/${id}`);
    return res.data.data;
  },

  createFacility: async (payload: CreateFacilityRequest) => {
    const res = await apiClient.post<ApiResponse<Facility>>('/api/facilities', payload);
    return res.data.data;
  },

  updateFacility: async (id: number, payload: UpdateFacilityRequest) => {
    const res = await apiClient.put<ApiResponse<Facility>>(`/api/facilities/${id}`, payload);
    return res.data.data;
  },

  getAvailability: async (id: number, from: string, to: string) => {
    const res = await apiClient.get<ApiResponse<FacilityAvailabilitySlot[]>>(
      `/api/facilities/${id}/availability`,
      { params: { from, to } },
    );
    return res.data.data;
  },

  createBooking: async (payload: CreateFacilityBookingRequest) => {
    const res = await apiClient.post<ApiResponse<FacilityBooking>>('/api/facility-bookings', payload);
    return res.data.data;
  },

  listMyBookings: async (params?: { page?: number; size?: number }) => {
    const res = await apiClient.get<ApiResponse<PageResponse<FacilityBooking>>>(
      '/api/facility-bookings/my',
      { params },
    );
    return res.data.data;
  },

  listBookings: async (params?: {
    facilityId?: number;
    status?: BookingStatus;
    page?: number;
    size?: number;
  }) => {
    const res = await apiClient.get<ApiResponse<PageResponse<FacilityBooking>>>(
      '/api/facility-bookings',
      { params },
    );
    return res.data.data;
  },

  cancelBooking: async (id: number) => {
    const res = await apiClient.patch<ApiResponse<FacilityBooking>>(`/api/facility-bookings/${id}/cancel`);
    return res.data.data;
  },

  approveBooking: async (id: number) => {
    const res = await apiClient.patch<ApiResponse<FacilityBooking>>(`/api/facility-bookings/${id}/approve`);
    return res.data.data;
  },

  rejectBooking: async (id: number) => {
    const res = await apiClient.patch<ApiResponse<FacilityBooking>>(`/api/facility-bookings/${id}/reject`);
    return res.data.data;
  },
};
