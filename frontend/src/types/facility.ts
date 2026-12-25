export type FacilityStatus = 'ACTIVE' | 'INACTIVE' | 'MAINTENANCE';
export type BookingStatus = 'PENDING' | 'APPROVED' | 'REJECTED' | 'CANCELLED';

export interface Facility {
  facilityId: number;
  buildingId: number | null;
  buildingName: string | null;
  name: string;
  description: string | null;
  location: string | null;
  capacity: number;
  bookingRequired: boolean;
  status: FacilityStatus;
  createdAt: string;
  updatedAt: string;
}

export interface CreateFacilityRequest {
  buildingId?: number | null;
  name: string;
  description?: string;
  location?: string;
  capacity: number;
  bookingRequired?: boolean;
}

export interface UpdateFacilityRequest {
  buildingId?: number | null;
  name: string;
  description?: string;
  location?: string;
  capacity: number;
  bookingRequired: boolean;
  status: FacilityStatus;
}

export interface FacilityAvailabilitySlot {
  bookingId: number;
  startTime: string;
  endTime: string;
  status: BookingStatus;
}

export interface FacilityBooking {
  bookingId: number;
  facilityId: number;
  facilityName: string;
  apartmentId: number;
  apartmentCode: string;
  bookedByUserId: number;
  bookedByName: string;
  startTime: string;
  endTime: string;
  attendeeCount: number;
  status: BookingStatus;
  purpose: string | null;
  approvedByUserId: number | null;
  approvedAt: string | null;
  createdAt: string;
}

export interface CreateFacilityBookingRequest {
  facilityId: number;
  apartmentId: number;
  startTime: string;
  endTime: string;
  attendeeCount: number;
  purpose?: string;
}
