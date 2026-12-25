# Báo cáo triển khai tính năng: Đặt lịch tiện ích chung (Facility Booking)

## 1. Tổng quan
Triển khai tính năng mở rộng thứ 2 (**Đặt lịch tiện ích chung - Facility Booking**) cho hệ thống BlueMoon theo đúng nguyên tắc **Database Additive Only** (không sửa đổi hoặc xóa các bảng và migration cũ).

---

## 2. Database & Flyway Migration
- **File mới**: `backend/src/main/resources/db/migration/V7__create_facilities_and_bookings.sql`
- **Các bảng mới**:
  - `facilities`: Danh mục tiện ích (`facility_id`, `building_id` nullable, `name`, `description`, `location`, `capacity`, `booking_required`, `status`, `created_at`, `updated_at`).
  - `facility_bookings`: Lượt đặt tiện ích (`booking_id`, `facility_id`, `apartment_id`, `booked_by_user_id`, `start_time`, `end_time`, `attendee_count`, `status`, `purpose`, `approved_by_user_id`, `approved_at`, `created_at`, `updated_at`).
- **Ràng buộc & Index**:
  - `CHECK (end_time > start_time)`, `CHECK (attendee_count > 0)`, `CHECK (capacity > 0)`.
  - Index cho `facility_id`, `apartment_id`, `start_time`, `end_time`, `status` và composite index `(facility_id, start_time, end_time, status)`.
- **Xác nhận**: Không chỉnh sửa các migration `V1`–`V6` hay các bảng hiện có.

---

## 3. Backend (`com.bluemoon.facility`)
- **Entities**:
  - `FacilityStatus.java` (`ACTIVE`, `INACTIVE`, `MAINTENANCE`)
  - `BookingStatus.java` (`PENDING`, `APPROVED`, `REJECTED`, `CANCELLED`)
  - `Facility.java`
  - `FacilityBooking.java`
- **Repositories**:
  - `FacilityRepository.java` (hỗ trợ `PESSIMISTIC_WRITE` lock qua `findByIdForUpdate` để chống đặt trùng đồng thời).
  - `FacilityBookingRepository.java` (kiểm tra trùng khung giờ `PENDING`/`APPROVED`, truy vấn lịch trống, danh sách đặt của tôi và theo tòa nhà).
- **DTOs & Mapper**:
  - `CreateFacilityRequest.java`, `UpdateFacilityRequest.java`, `FacilityResponse.java`
  - `CreateFacilityBookingRequest.java`, `FacilityBookingResponse.java`, `FacilityAvailabilitySlotResponse.java`
  - `FacilityMapper.java`
- **Services**:
  - `FacilityService.java`: Quản lý danh mục tiện ích (ADMIN/MANAGER theo phạm vi tòa nhà), tra cứu khung giờ đã đặt.
  - `FacilityBookingService.java`: Đặt lịch với pessimistic lock, kiểm tra quyền căn hộ qua `AccessControlService`, kiểm tra sức chứa, trạng thái tiện ích, trùng khung giờ, hủy/duyệt/từ chối lịch đặt.
- **Controllers**:
  - `FacilityController.java`:
    - `GET /api/facilities`
    - `GET /api/facilities/{id}`
    - `POST /api/facilities`
    - `PUT /api/facilities/{id}`
    - `GET /api/facilities/{id}/availability`
  - `FacilityBookingController.java`:
    - `POST /api/facility-bookings`
    - `GET /api/facility-bookings/my`
    - `GET /api/facility-bookings`
    - `PATCH /api/facility-bookings/{id}/cancel`
    - `PATCH /api/facility-bookings/{id}/approve`
    - `PATCH /api/facility-bookings/{id}/reject`

---

## 4. Frontend
- **Types & Services**:
  - `frontend/src/types/facility.ts`
  - `frontend/src/services/facilityService.ts`
- **Pages & Routing**:
  - `frontend/src/pages/facilities/FacilitiesPage.tsx`: Danh sách tiện ích, tạo tiện ích (ADMIN/MANAGER), xem khung giờ đã đặt & đặt lịch, lịch đặt của tôi (hủy lịch), duyệt/từ chối lịch đặt (ADMIN/MANAGER).
  - `frontend/src/routes/AppRouter.tsx`: Thêm route `/facilities`.
  - `frontend/src/components/layout/navigation.ts`: Thêm mục **Tiện ích chung** trên thanh điều hướng.

---

## 5. Kiểm thử & Build
- **Frontend**: `npm.cmd run build` (`tsc -b && vite build`) thành công (0 lỗi).
- **Backend Unit Test**: `backend/src/test/java/com/bluemoon/facility/service/FacilityBookingServiceTest.java` kiểm thử đặt lịch hợp lệ, trùng khung giờ (`ConflictException`), vượt sức chứa (`BadRequestException`), tiện ích không hoạt động (`BadRequestException`), và căn hộ không thuộc quyền (`ForbiddenException`).

---

## 6. Commit message đề xuất
```
feat(facility): implement common facility catalog and booking management
```
