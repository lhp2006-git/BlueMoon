# Quản lý bưu phẩm

## Dữ liệu

Flyway V11 tạo `parcels` và `parcel_events`. Các khóa ngoại trỏ đến khóa BIGINT
của `apartments`, `residents` và `users` từ V1–V4. Migration chỉ tạo đối tượng mới.
Mã vận đơn có thể trống. Khi có mã, phải cung cấp nhà vận chuyển. Cặp nhà
vận chuyển và mã vận đơn được chuẩn hóa để kiểm tra trùng trên toàn bộ lịch sử
(không phân biệt hoa thường). Chính sách này có thể cần điều chỉnh nếu nhà vận
chuyển tái sử dụng mã.

Không lưu số điện thoại, nội dung kiện hàng hoặc tên người nhận. Có thể gửi
`recipientResidentId` khi tiếp nhận nếu cần liên kết người nhận đã xác minh
thuộc căn hộ. API cư dân trả dữ liệu theo căn hộ có quyền hiện hành.

## API

| Phương thức | Đường dẫn | Chức năng |
| --- | --- | --- |
| POST | /api/parcels | Tiếp nhận với apartmentId, carrier, trackingCode, recipientResidentId tùy chọn |
| GET | /api/parcels | Danh sách phân trang, lọc apartmentId, apartmentCode, trackingCode, status |
| GET | /api/parcels/{id} | Chi tiết và lịch sử |
| GET | /api/parcels/my-apartment | Bưu phẩm các căn hộ cư dân có quyền hiện hành |
| PATCH | /api/parcels/{id}/status | Chuyển trạng thái với status và reason khi cần |
| POST | /api/parcels/{id}/handover | Xác nhận bàn giao |

Chỉ MANAGER hoặc ACCOUNTANT có phân công đúng tòa nhà mới được ghi.
ADMIN có quyền đọc toàn hệ thống. Cư dân được đọc các căn hộ có sở hữu hoặc
cư trú hiện hành và hồ sơ cư dân đang hoạt động. API không gửi thông báo nội bộ.

Luồng trạng thái bắt đầu ở RECEIVED. RECEIVED có thể chuyển sang
READY_FOR_PICKUP, RETURNED hoặc EXCEPTION. READY_FOR_PICKUP có thể chuyển sang
HANDED_OVER, RETURNED hoặc EXCEPTION. EXCEPTION có thể chuyển sang
READY_FOR_PICKUP hoặc RETURNED. Hai trạng thái HANDED_OVER và RETURNED kết thúc
luồng. Bàn giao chỉ qua endpoint riêng. RETURNED và EXCEPTION yêu cầu reason
thuộc DAMAGED, UNCLAIMED, WRONG_ADDRESS hoặc OTHER. Thao tác ghi và sự kiện
được lưu trong cùng giao dịch. Khóa ghi ngăn bàn giao trùng khi có yêu cầu đồng thời.

## Giao diện

Trang /parcels dành cho nhân viên và quản trị. Trang /my-parcels dành cho cư dân.
Nhân viên chọn tòa nhà và căn hộ khi tiếp nhận, có thể tra cứu, cập nhật trạng
thái và xem lịch sử. Cư dân xem trạng thái, thời điểm tiếp nhận và lịch sử.
