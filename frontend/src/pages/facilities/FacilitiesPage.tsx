import { useEffect, useState } from 'react';
import { CalendarDays, Check, Plus, X } from 'lucide-react';
import { useAuth } from '@/hooks/useAuth';
import { facilityService } from '@/services/facilityService';
import type {
  BookingStatus,
  Facility,
  FacilityAvailabilitySlot,
  FacilityBooking,
  FacilityStatus,
} from '@/types/facility';

type TabKey = 'catalog' | 'my-bookings' | 'manage-bookings';

const FACILITY_STATUS_BADGE: Record<FacilityStatus, string> = {
  ACTIVE: 'bg-success-bg text-success border-success/25',
  INACTIVE: 'bg-surface-muted text-body border-border',
  MAINTENANCE: 'bg-warning-bg text-warning border-warning/25',
};

const BOOKING_STATUS_BADGE: Record<BookingStatus, string> = {
  PENDING: 'bg-warning-bg text-warning border-warning/25',
  APPROVED: 'bg-success-bg text-success border-success/25',
  REJECTED: 'bg-error-bg text-error border-error/25',
  CANCELLED: 'bg-surface-muted text-body border-border',
};

export function FacilitiesPage() {
  const { hasAnyRole } = useAuth();
  const isStaff = hasAnyRole(['ADMIN', 'MANAGER']);

  const [activeTab, setActiveTab] = useState<TabKey>('catalog');
  const [facilities, setFacilities] = useState<Facility[]>([]);
  const [myBookings, setMyBookings] = useState<FacilityBooking[]>([]);
  const [allBookings, setAllBookings] = useState<FacilityBooking[]>([]);
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [successMsg, setSuccessMsg] = useState<string | null>(null);

  // Create Facility Modal
  const [showCreateFacility, setShowCreateFacility] = useState(false);
  const [facilityForm, setFacilityForm] = useState({
    buildingId: '',
    name: '',
    description: '',
    location: '',
    capacity: '20',
    bookingRequired: true,
  });

  // Booking + Availability Modal
  const [selectedFacility, setSelectedFacility] = useState<Facility | null>(null);
  const [availabilitySlots, setAvailabilitySlots] = useState<FacilityAvailabilitySlot[]>([]);
  const [bookingForm, setBookingForm] = useState({
    apartmentId: '',
    startTime: '',
    endTime: '',
    attendeeCount: '1',
    purpose: '',
  });

  const loadFacilities = async () => {
    setLoading(true);
    setError(null);
    try {
      const res = await facilityService.listFacilities({ page: 0, size: 50 });
      setFacilities(res.content);
    } catch (err: unknown) {
      setError(err instanceof Error ? err.message : 'Không thể tải danh sách tiện ích');
    } finally {
      setLoading(false);
    }
  };

  const loadMyBookings = async () => {
    setLoading(true);
    setError(null);
    try {
      const res = await facilityService.listMyBookings({ page: 0, size: 50 });
      setMyBookings(res.content);
    } catch (err: unknown) {
      setError(err instanceof Error ? err.message : 'Không thể tải lịch đặt của bạn');
    } finally {
      setLoading(false);
    }
  };

  const loadAllBookings = async () => {
    if (!isStaff) return;
    setLoading(true);
    setError(null);
    try {
      const res = await facilityService.listBookings({ page: 0, size: 50 });
      setAllBookings(res.content);
    } catch (err: unknown) {
      setError(err instanceof Error ? err.message : 'Không thể tải danh sách đặt lịch');
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    if (activeTab === 'catalog') {
      void loadFacilities();
    } else if (activeTab === 'my-bookings') {
      void loadMyBookings();
    } else if (activeTab === 'manage-bookings') {
      void loadAllBookings();
    }
  }, [activeTab]);

  const handleCreateFacility = async (e: React.FormEvent) => {
    e.preventDefault();
    setError(null);
    setSuccessMsg(null);
    try {
      await facilityService.createFacility({
        buildingId: facilityForm.buildingId ? Number(facilityForm.buildingId) : null,
        name: facilityForm.name,
        description: facilityForm.description || undefined,
        location: facilityForm.location || undefined,
        capacity: Number(facilityForm.capacity),
        bookingRequired: facilityForm.bookingRequired,
      });
      setShowCreateFacility(false);
      setFacilityForm({
        buildingId: '',
        name: '',
        description: '',
        location: '',
        capacity: '20',
        bookingRequired: true,
      });
      setSuccessMsg('Tạo tiện ích mới thành công.');
      await loadFacilities();
    } catch (err: unknown) {
      setError(err instanceof Error ? err.message : 'Không thể tạo tiện ích');
    }
  };

  const openBookingModal = async (facility: Facility) => {
    setSelectedFacility(facility);
    setError(null);
    setSuccessMsg(null);
    const now = new Date();
    const nextWeek = new Date(now.getTime() + 7 * 24 * 60 * 60 * 1000);
    try {
      const slots = await facilityService.getAvailability(
        facility.facilityId,
        now.toISOString(),
        nextWeek.toISOString(),
      );
      setAvailabilitySlots(slots);
    } catch {
      setAvailabilitySlots([]);
    }
  };

  const handleCreateBooking = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!selectedFacility) return;
    setError(null);
    setSuccessMsg(null);
    try {
      await facilityService.createBooking({
        facilityId: selectedFacility.facilityId,
        apartmentId: Number(bookingForm.apartmentId),
        startTime: new Date(bookingForm.startTime).toISOString(),
        endTime: new Date(bookingForm.endTime).toISOString(),
        attendeeCount: Number(bookingForm.attendeeCount),
        purpose: bookingForm.purpose || undefined,
      });
      setSelectedFacility(null);
      setBookingForm({
        apartmentId: '',
        startTime: '',
        endTime: '',
        attendeeCount: '1',
        purpose: '',
      });
      setSuccessMsg('Đặt lịch tiện ích thành công.');
      setActiveTab('my-bookings');
    } catch (err: unknown) {
      setError(err instanceof Error ? err.message : 'Không thể đặt lịch tiện ích');
    }
  };

  const handleCancelBooking = async (bookingId: number) => {
    setError(null);
    setSuccessMsg(null);
    try {
      await facilityService.cancelBooking(bookingId);
      setSuccessMsg('Đã hủy lịch đặt.');
      if (activeTab === 'my-bookings') {
        await loadMyBookings();
      } else {
        await loadAllBookings();
      }
    } catch (err: unknown) {
      setError(err instanceof Error ? err.message : 'Không thể hủy lịch đặt');
    }
  };

  const handleApproveBooking = async (bookingId: number) => {
    setError(null);
    setSuccessMsg(null);
    try {
      await facilityService.approveBooking(bookingId);
      setSuccessMsg('Đã duyệt lịch đặt.');
      await loadAllBookings();
    } catch (err: unknown) {
      setError(err instanceof Error ? err.message : 'Không thể duyệt lịch đặt');
    }
  };

  const handleRejectBooking = async (bookingId: number) => {
    setError(null);
    setSuccessMsg(null);
    try {
      await facilityService.rejectBooking(bookingId);
      setSuccessMsg('Đã từ chối lịch đặt.');
      await loadAllBookings();
    } catch (err: unknown) {
      setError(err instanceof Error ? err.message : 'Không thể từ chối lịch đặt');
    }
  };

  return (
    <div className="space-y-6">
      <div className="flex flex-wrap items-center justify-between gap-4">
        <div>
          <h1 className="text-2xl font-bold text-heading">Đặt lịch tiện ích chung</h1>
          <p className="text-sm text-muted">
            Tra cứu tiện ích, kiểm tra khung giờ trống và quản lý lượt đặt phòng sinh hoạt, sân thể thao.
          </p>
        </div>
        {isStaff && (
          <button
            type="button"
            onClick={() => setShowCreateFacility(true)}
            className="inline-flex items-center gap-2 rounded-lg bg-primary px-4 py-2 text-sm font-medium text-white hover:bg-primary-dark"
          >
            <Plus className="h-4 w-4" />
            Thêm tiện ích
          </button>
        )}
      </div>

      {error && (
        <div className="rounded-lg border border-error/25 bg-error-bg px-4 py-3 text-sm text-error">
          {error}
        </div>
      )}
      {successMsg && (
        <div className="rounded-lg border border-success/25 bg-success-bg px-4 py-3 text-sm text-success">
          {successMsg}
        </div>
      )}

      <div className="flex gap-2 border-b border-border">
        <button
          type="button"
          onClick={() => setActiveTab('catalog')}
          className={`border-b-2 px-4 py-2 text-sm font-medium ${
            activeTab === 'catalog'
              ? 'border-primary text-primary'
              : 'border-transparent text-body hover:text-heading'
          }`}
        >
          Danh sách tiện ích
        </button>
        <button
          type="button"
          onClick={() => setActiveTab('my-bookings')}
          className={`border-b-2 px-4 py-2 text-sm font-medium ${
            activeTab === 'my-bookings'
              ? 'border-primary text-primary'
              : 'border-transparent text-body hover:text-heading'
          }`}
        >
          Lịch đặt của tôi
        </button>
        {isStaff && (
          <button
            type="button"
            onClick={() => setActiveTab('manage-bookings')}
            className={`border-b-2 px-4 py-2 text-sm font-medium ${
              activeTab === 'manage-bookings'
                ? 'border-primary text-primary'
                : 'border-transparent text-body hover:text-heading'
            }`}
          >
            Duyệt lịch đặt
          </button>
        )}
      </div>

      {loading ? (
        <div className="rounded-xl border border-border bg-white p-8 text-center text-sm text-muted">
          Đang tải dữ liệu...
        </div>
      ) : activeTab === 'catalog' ? (
        <div className="grid gap-4 md:grid-cols-2 lg:grid-cols-3">
          {facilities.map((facility) => (
            <div
              key={facility.facilityId}
              className="flex flex-col justify-between rounded-xl border border-border bg-white p-5 shadow-sm"
            >
              <div className="space-y-2">
                <div className="flex items-start justify-between gap-2">
                  <h3 className="text-base font-semibold text-heading">{facility.name}</h3>
                  <span
                    className={`rounded-full border px-2.5 py-0.5 text-xs font-medium ${
                      FACILITY_STATUS_BADGE[facility.status]
                    }`}
                  >
                    {facility.status}
                  </span>
                </div>
                <p className="text-xs text-muted">
                  {facility.buildingName ? `Tòa nhà: ${facility.buildingName}` : 'Tiện ích toàn khu'}
                  {facility.location ? ` • ${facility.location}` : ''}
                </p>
                {facility.description && (
                  <p className="text-sm text-body">{facility.description}</p>
                )}
                <p className="text-xs font-medium text-body">
                  Sức chứa tối đa: {facility.capacity} người
                </p>
              </div>
              <div className="mt-4 pt-3 border-t border-border">
                <button
                  type="button"
                  disabled={facility.status !== 'ACTIVE'}
                  onClick={() => void openBookingModal(facility)}
                  className="inline-flex w-full items-center justify-center gap-2 rounded-lg bg-primary px-3 py-2 text-sm font-medium text-white hover:bg-primary-dark disabled:cursor-not-allowed disabled:bg-border"
                >
                  <CalendarDays className="h-4 w-4" />
                  Đặt lịch
                </button>
              </div>
            </div>
          ))}
          {facilities.length === 0 && (
            <div className="col-span-full rounded-xl border border-border bg-white p-8 text-center text-sm text-muted">
              Chưa có tiện ích nào.
            </div>
          )}
        </div>
      ) : (
        <div className="overflow-x-auto rounded-xl border border-border bg-white shadow-sm">
          <table className="w-full text-left text-sm">
            <thead className="border-b border-border bg-surface-muted text-xs uppercase text-muted">
              <tr>
                <th className="px-4 py-3">Tiện ích</th>
                <th className="px-4 py-3">Căn hộ</th>
                <th className="px-4 py-3">Thời gian</th>
                <th className="px-4 py-3">Số người</th>
                <th className="px-4 py-3">Trạng thái</th>
                <th className="px-4 py-3 text-right">Thao tác</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-border">
              {(activeTab === 'my-bookings' ? myBookings : allBookings).map((b) => (
                <tr key={b.bookingId} className="hover:bg-surface-muted">
                  <td className="px-4 py-3 font-medium text-heading">{b.facilityName}</td>
                  <td className="px-4 py-3 text-body">{b.apartmentCode}</td>
                  <td className="px-4 py-3 text-body">
                    {new Date(b.startTime).toLocaleString('vi-VN')} -{' '}
                    {new Date(b.endTime).toLocaleString('vi-VN')}
                  </td>
                  <td className="px-4 py-3 text-body">{b.attendeeCount}</td>
                  <td className="px-4 py-3">
                    <span
                      className={`rounded-full border px-2.5 py-0.5 text-xs font-medium ${
                        BOOKING_STATUS_BADGE[b.status]
                      }`}
                    >
                      {b.status}
                    </span>
                  </td>
                  <td className="px-4 py-3 text-right space-x-2">
                    {activeTab === 'manage-bookings' && b.status === 'PENDING' && (
                      <>
                        <button
                          type="button"
                          onClick={() => void handleApproveBooking(b.bookingId)}
                          className="inline-flex items-center gap-1 rounded-md bg-success px-2.5 py-1 text-xs font-medium text-white hover:bg-success/90"
                        >
                          <Check className="h-3.5 w-3.5" />
                          Duyệt
                        </button>
                        <button
                          type="button"
                          onClick={() => void handleRejectBooking(b.bookingId)}
                          className="inline-flex items-center gap-1 rounded-md bg-error px-2.5 py-1 text-xs font-medium text-white hover:bg-error/90"
                        >
                          <X className="h-3.5 w-3.5" />
                          Từ chối
                        </button>
                      </>
                    )}
                    {(b.status === 'PENDING' || b.status === 'APPROVED') && (
                      <button
                        type="button"
                        onClick={() => void handleCancelBooking(b.bookingId)}
                        className="rounded-md border border-border px-2.5 py-1 text-xs font-medium text-body hover:bg-surface-muted"
                      >
                        Hủy
                      </button>
                    )}
                  </td>
                </tr>
              ))}
              {(activeTab === 'my-bookings' ? myBookings : allBookings).length === 0 && (
                <tr>
                  <td colSpan={6} className="px-4 py-8 text-center text-muted">
                    Không có lượt đặt nào.
                  </td>
                </tr>
              )}
            </tbody>
          </table>
        </div>
      )}

      {showCreateFacility && (
        <div className="fixed inset-0 z-50 flex items-center justify-center bg-heading/50 p-4">
          <div className="w-full max-w-md rounded-xl bg-white p-6 shadow-xl">
            <h2 className="text-lg font-semibold text-heading">Thêm tiện ích mới</h2>
            <form onSubmit={handleCreateFacility} className="mt-4 space-y-3">
              <div>
                <label className="block text-xs font-medium text-body">Tên tiện ích *</label>
                <input
                  required
                  value={facilityForm.name}
                  onChange={(e) => setFacilityForm({ ...facilityForm, name: e.target.value })}
                  className="mt-1 w-full rounded-lg border border-border px-3 py-2 text-sm"
                />
              </div>
              <div className="grid grid-cols-2 gap-3">
                <div>
                  <label className="block text-xs font-medium text-body">Building ID (tùy chọn)</label>
                  <input
                    type="number"
                    value={facilityForm.buildingId}
                    onChange={(e) => setFacilityForm({ ...facilityForm, buildingId: e.target.value })}
                    className="mt-1 w-full rounded-lg border border-border px-3 py-2 text-sm"
                  />
                </div>
                <div>
                  <label className="block text-xs font-medium text-body">Sức chứa *</label>
                  <input
                    type="number"
                    min={1}
                    required
                    value={facilityForm.capacity}
                    onChange={(e) => setFacilityForm({ ...facilityForm, capacity: e.target.value })}
                    className="mt-1 w-full rounded-lg border border-border px-3 py-2 text-sm"
                  />
                </div>
              </div>
              <div>
                <label className="block text-xs font-medium text-body">Vị trí</label>
                <input
                  value={facilityForm.location}
                  onChange={(e) => setFacilityForm({ ...facilityForm, location: e.target.value })}
                  className="mt-1 w-full rounded-lg border border-border px-3 py-2 text-sm"
                />
              </div>
              <div>
                <label className="block text-xs font-medium text-body">Mô tả</label>
                <textarea
                  rows={2}
                  value={facilityForm.description}
                  onChange={(e) => setFacilityForm({ ...facilityForm, description: e.target.value })}
                  className="mt-1 w-full rounded-lg border border-border px-3 py-2 text-sm"
                />
              </div>
              <label className="flex items-center gap-2 text-sm text-body">
                <input
                  type="checkbox"
                  checked={facilityForm.bookingRequired}
                  onChange={(e) =>
                    setFacilityForm({ ...facilityForm, bookingRequired: e.target.checked })
                  }
                />
                Yêu cầu Ban quản lý duyệt
              </label>
              <div className="flex justify-end gap-2 pt-2">
                <button
                  type="button"
                  onClick={() => setShowCreateFacility(false)}
                  className="rounded-lg border border-border px-4 py-2 text-sm font-medium text-body"
                >
                  Đóng
                </button>
                <button
                  type="submit"
                  className="rounded-lg bg-primary px-4 py-2 text-sm font-medium text-white hover:bg-primary-dark"
                >
                  Lưu
                </button>
              </div>
            </form>
          </div>
        </div>
      )}

      {selectedFacility && (
        <div className="fixed inset-0 z-50 flex items-center justify-center bg-heading/50 p-4">
          <div className="w-full max-w-lg rounded-xl bg-white p-6 shadow-xl">
            <h2 className="text-lg font-semibold text-heading">
              Đặt lịch: {selectedFacility.name}
            </h2>
            <p className="text-xs text-muted">Sức chứa tối đa: {selectedFacility.capacity} người</p>

            {availabilitySlots.length > 0 && (
              <div className="mt-3 rounded-lg bg-surface-muted p-3">
                <p className="text-xs font-semibold text-body">Khung giờ đã có người đặt (7 ngày tới):</p>
                <ul className="mt-1 max-h-24 overflow-y-auto space-y-1 text-xs text-body">
                  {availabilitySlots.map((slot) => (
                    <li key={slot.bookingId}>
                      • {new Date(slot.startTime).toLocaleString('vi-VN')} -{' '}
                      {new Date(slot.endTime).toLocaleString('vi-VN')} ({slot.status})
                    </li>
                  ))}
                </ul>
              </div>
            )}

            <form onSubmit={handleCreateBooking} className="mt-4 space-y-3">
              <div className="grid grid-cols-2 gap-3">
                <div>
                  <label className="block text-xs font-medium text-body">Apartment ID *</label>
                  <input
                    type="number"
                    required
                    value={bookingForm.apartmentId}
                    onChange={(e) => setBookingForm({ ...bookingForm, apartmentId: e.target.value })}
                    className="mt-1 w-full rounded-lg border border-border px-3 py-2 text-sm"
                  />
                </div>
                <div>
                  <label className="block text-xs font-medium text-body">Số người tham gia *</label>
                  <input
                    type="number"
                    min={1}
                    max={selectedFacility.capacity}
                    required
                    value={bookingForm.attendeeCount}
                    onChange={(e) =>
                      setBookingForm({ ...bookingForm, attendeeCount: e.target.value })
                    }
                    className="mt-1 w-full rounded-lg border border-border px-3 py-2 text-sm"
                  />
                </div>
              </div>
              <div className="grid grid-cols-2 gap-3">
                <div>
                  <label className="block text-xs font-medium text-body">Bắt đầu *</label>
                  <input
                    type="datetime-local"
                    required
                    value={bookingForm.startTime}
                    onChange={(e) => setBookingForm({ ...bookingForm, startTime: e.target.value })}
                    className="mt-1 w-full rounded-lg border border-border px-3 py-2 text-sm"
                  />
                </div>
                <div>
                  <label className="block text-xs font-medium text-body">Kết thúc *</label>
                  <input
                    type="datetime-local"
                    required
                    value={bookingForm.endTime}
                    onChange={(e) => setBookingForm({ ...bookingForm, endTime: e.target.value })}
                    className="mt-1 w-full rounded-lg border border-border px-3 py-2 text-sm"
                  />
                </div>
              </div>
              <div>
                <label className="block text-xs font-medium text-body">Mục đích sử dụng</label>
                <input
                  value={bookingForm.purpose}
                  onChange={(e) => setBookingForm({ ...bookingForm, purpose: e.target.value })}
                  className="mt-1 w-full rounded-lg border border-border px-3 py-2 text-sm"
                />
              </div>
              <div className="flex justify-end gap-2 pt-2">
                <button
                  type="button"
                  onClick={() => setSelectedFacility(null)}
                  className="rounded-lg border border-border px-4 py-2 text-sm font-medium text-body"
                >
                  Đóng
                </button>
                <button
                  type="submit"
                  className="rounded-lg bg-primary px-4 py-2 text-sm font-medium text-white hover:bg-primary-dark"
                >
                  Xác nhận đặt lịch
                </button>
              </div>
            </form>
          </div>
        </div>
      )}
    </div>
  );
}
