import { apiClient } from '@/services/apiClient';
import type { ApiResponse, PageResponse } from '@/types/api';

export const PARCEL_STATUSES = ['RECEIVED', 'READY_FOR_PICKUP', 'HANDED_OVER', 'RETURNED', 'EXCEPTION'] as const;
export type ParcelStatus = (typeof PARCEL_STATUSES)[number];
export const PARCEL_REASONS = ['DAMAGED', 'UNCLAIMED', 'WRONG_ADDRESS', 'OTHER'] as const;
export type ParcelReason = (typeof PARCEL_REASONS)[number];
export interface Parcel {
  id: number;
  apartmentId: number;
  apartmentCode: string;
  buildingId: number;
  carrier: string | null;
  trackingCode: string | null;
  status: ParcelStatus;
  receivedAt: string;
  handedOverAt: string | null;
  handedOverBy: number | null;
  events: Array<{ type: string; occurredAt: string; actorUserId: number | null; reason: ParcelReason | null }>;
}
export interface ParcelQuery {
  apartmentCode?: string;
  trackingCode?: string;
  status?: ParcelStatus;
  page?: number;
  size?: number;
}
export const parcelService = {
  async list(params: ParcelQuery, myOnly: boolean) {
    const r = await apiClient.get<ApiResponse<PageResponse<Parcel>>>(
      myOnly ? '/api/parcels/my-apartment' : '/api/parcels', { params });
    return r.data.data;
  },
  async get(id: number) {
    const r = await apiClient.get<ApiResponse<Parcel>>(`/api/parcels/${id}`);
    return r.data.data;
  },
  async create(input: { apartmentId: number; carrier?: string; trackingCode?: string }) {
    const r = await apiClient.post<ApiResponse<Parcel>>('/api/parcels', input);
    return r.data.data;
  },
  async status(id: number, status: ParcelStatus, reason?: ParcelReason) {
    const r = await apiClient.patch<ApiResponse<Parcel>>(`/api/parcels/${id}/status`, { status, reason });
    return r.data.data;
  },
  async handover(id: number) {
    const r = await apiClient.post<ApiResponse<Parcel>>(`/api/parcels/${id}/handover`);
    return r.data.data;
  },
};
