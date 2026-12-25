import { useEffect, useState } from 'react';
import {
  parkingService,
  type ParkingAssignmentResponse,
  type ParkingSlotResponse,
  type VehicleResponse,
  type VehicleType,
} from '@/services/parkingService';
import { useAuth } from '@/hooks/useAuth';

export function ParkingPage() {
  const { user } = useAuth();
  const isStaff = Boolean(user?.roles?.some((r) => r === 'ADMIN' || r === 'MANAGER'));

  const [vehicles, setVehicles] = useState<VehicleResponse[]>([]);
  const [slots, setSlots] = useState<ParkingSlotResponse[]>([]);
  const [assignments, setAssignments] = useState<ParkingAssignmentResponse[]>([]);
  const [error, setError] = useState<string | null>(null);
  const [loading, setLoading] = useState(true);

  const [vehicleType, setVehicleType] = useState<VehicleType>('MOTORBIKE');
  const [licensePlate, setLicensePlate] = useState('');
  const [brandModel, setBrandModel] = useState('');

  const [slotBuildingId, setSlotBuildingId] = useState(1);
  const [slotCode, setSlotCode] = useState('');
  const [floorOrZone, setFloorOrZone] = useState('Hầm B1');
  const [slotVehicleType, setSlotVehicleType] = useState<VehicleType>('MOTORBIKE');

  const [assignVehicleId, setAssignVehicleId] = useState<number>(0);
  const [assignSlotId, setAssignSlotId] = useState<number>(0);

  const loadData = async () => {
    setLoading(true);
    setError(null);
    try {
      const [vList, sList] = await Promise.all([
        isStaff ? parkingService.listAllVehicles() : parkingService.listMyVehicles(),
        parkingService.listSlots(),
      ]);
      setVehicles(vList);
      setSlots(sList);
      if (isStaff) {
        const aList = await parkingService.listAssignments();
        setAssignments(aList);
      }
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Không thể tải dữ liệu gửi xe');
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    void loadData();
  }, [isStaff]);

  const handleRegisterVehicle = async (e: React.FormEvent) => {
    e.preventDefault();
    setError(null);
    try {
      await parkingService.registerVehicle({
        vehicleType,
        licensePlate,
        brandModel: brandModel.trim() || undefined,
      });
      setLicensePlate('');
      setBrandModel('');
      await loadData();
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Đăng ký phương tiện thất bại');
    }
  };

  const handleEndAssignment = async (id: number) => {
    setError(null);
    try {
      await parkingService.endAssignment(id);
      await loadData();
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Không thể kết thúc phân bổ');
    }
  };

  const handleCreateSlot = async (e: React.FormEvent) => {
    e.preventDefault();
    setError(null);
    try {
      await parkingService.createSlot({
        buildingId: slotBuildingId,
        slotCode,
        floorOrZone,
        vehicleTypeSupported: slotVehicleType,
      });
      setSlotCode('');
      await loadData();
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Tạo vị trí đỗ thất bại');
    }
  };

  const handleCreateAssignment = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!assignVehicleId || !assignSlotId) return;
    setError(null);
    try {
      await parkingService.createAssignment({
        vehicleId: assignVehicleId,
        parkingSlotId: assignSlotId,
        validFrom: new Date().toISOString(),
      });
      await loadData();
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Phân bổ chỗ đỗ thất bại');
    }
  };

  return (
    <div className="space-y-6 p-6">
      <div>
        <h1 className="text-2xl font-bold text-heading">Quản lý Phương tiện & Gửi xe</h1>
        <p className="text-sm text-muted">
          Đăng ký phương tiện cư dân, theo dõi vị trí đỗ xe và lịch sử phân bổ.
        </p>
      </div>

      {error && (
        <div className="rounded-lg border border-error/25 bg-error-bg px-4 py-3 text-sm text-error">
          {error}
        </div>
      )}

      {!isStaff ? (
        <form
          onSubmit={handleRegisterVehicle}
          className="rounded-xl border border-border bg-white p-5 shadow-sm"
        >
          <h2 className="mb-4 text-lg font-semibold text-heading">Đăng ký phương tiện mới</h2>
          <div className="grid grid-cols-1 gap-4 md:grid-cols-4">
            <select
              value={vehicleType}
              onChange={(e) => setVehicleType(e.target.value as VehicleType)}
              className="rounded-lg border border-border px-3 py-2 text-sm"
            >
              <option value="MOTORBIKE">Xe máy</option>
              <option value="CAR">Ô tô</option>
              <option value="ELECTRIC_BIKE">Xe đạp điện</option>
              <option value="BICYCLE">Xe đạp</option>
            </select>
            <input
              type="text"
              required
              placeholder="Biển số (vd: 30A-123.45)"
              value={licensePlate}
              onChange={(e) => setLicensePlate(e.target.value)}
              className="rounded-lg border border-border px-3 py-2 text-sm"
            />
            <input
              type="text"
              placeholder="Hãng / Dòng xe (tùy chọn)"
              value={brandModel}
              onChange={(e) => setBrandModel(e.target.value)}
              className="rounded-lg border border-border px-3 py-2 text-sm"
            />
            <button
              type="submit"
              className="rounded-lg bg-primary px-4 py-2 text-sm font-medium text-white hover:bg-primary-dark"
            >
              Đăng ký xe
            </button>
          </div>
        </form>
      ) : (
        <div className="grid grid-cols-1 gap-6 lg:grid-cols-2">
          <form
            onSubmit={handleCreateSlot}
            className="rounded-xl border border-border bg-white p-5 shadow-sm"
          >
            <h2 className="mb-4 text-lg font-semibold text-heading">Tạo vị trí đỗ xe</h2>
            <div className="grid grid-cols-1 gap-3 sm:grid-cols-2">
              <input
                type="number"
                min={1}
                required
                placeholder="ID Tòa nhà (vd: 1)"
                value={slotBuildingId}
                onChange={(e) => setSlotBuildingId(Number(e.target.value))}
                className="rounded-lg border border-border px-3 py-2 text-sm"
              />
              <input
                type="text"
                required
                placeholder="Mã vị trí (vd: B1-01)"
                value={slotCode}
                onChange={(e) => setSlotCode(e.target.value)}
                className="rounded-lg border border-border px-3 py-2 text-sm"
              />
              <input
                type="text"
                required
                placeholder="Tầng / Khu vực"
                value={floorOrZone}
                onChange={(e) => setFloorOrZone(e.target.value)}
                className="rounded-lg border border-border px-3 py-2 text-sm"
              />
              <select
                value={slotVehicleType}
                onChange={(e) => setSlotVehicleType(e.target.value as VehicleType)}
                className="rounded-lg border border-border px-3 py-2 text-sm"
              >
                <option value="MOTORBIKE">Xe máy</option>
                <option value="CAR">Ô tô</option>
                <option value="ELECTRIC_BIKE">Xe đạp điện</option>
                <option value="BICYCLE">Xe đạp</option>
              </select>
            </div>
            <button
              type="submit"
              className="mt-3 rounded-lg bg-primary px-4 py-2 text-sm font-medium text-white hover:bg-primary-dark"
            >
              Thêm vị trí đỗ
            </button>
          </form>

          <form
            onSubmit={handleCreateAssignment}
            className="rounded-xl border border-border bg-white p-5 shadow-sm"
          >
            <h2 className="mb-4 text-lg font-semibold text-heading">Phân bổ chỗ đỗ cho xe</h2>
            <div className="grid grid-cols-1 gap-3 sm:grid-cols-2">
              <select
                required
                value={assignVehicleId}
                onChange={(e) => setAssignVehicleId(Number(e.target.value))}
                className="rounded-lg border border-border px-3 py-2 text-sm"
              >
                <option value={0}>-- Chọn phương tiện --</option>
                {vehicles.map((v) => (
                  <option key={v.vehicleId} value={v.vehicleId}>
                    {v.licensePlate} ({v.vehicleType})
                  </option>
                ))}
              </select>
              <select
                required
                value={assignSlotId}
                onChange={(e) => setAssignSlotId(Number(e.target.value))}
                className="rounded-lg border border-border px-3 py-2 text-sm"
              >
                <option value={0}>-- Chọn vị trí đỗ --</option>
                {slots
                  .filter((s) => s.status === 'AVAILABLE')
                  .map((s) => (
                    <option key={s.parkingSlotId} value={s.parkingSlotId}>
                      {s.buildingCode} - {s.slotCode} ({s.vehicleTypeSupported})
                    </option>
                  ))}
              </select>
            </div>
            <button
              type="submit"
              className="mt-3 rounded-lg bg-success px-4 py-2 text-sm font-medium text-white hover:bg-success/90"
            >
              Cấp chỗ đỗ
            </button>
          </form>
        </div>
      )}

      <div className="rounded-xl border border-border bg-white p-5 shadow-sm">
        <h2 className="mb-4 text-lg font-semibold text-heading">
          {isStaff ? 'Danh sách phương tiện toàn tòa nhà' : 'Phương tiện của tôi'}
        </h2>
        {loading ? (
          <p className="text-sm text-muted">Đang tải...</p>
        ) : vehicles.length === 0 ? (
          <p className="text-sm text-muted">Chưa có phương tiện nào.</p>
        ) : (
          <div className="overflow-x-auto">
            <table className="w-full text-left text-sm">
              <thead className="border-b border-border text-body">
                <tr>
                  <th className="py-2 pr-4">Biển số</th>
                  <th className="py-2 pr-4">Loại xe</th>
                  <th className="py-2 pr-4">Hãng / Dòng xe</th>
                  <th className="py-2 pr-4">Cư dân</th>
                  <th className="py-2">Trạng thái</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-border">
                {vehicles.map((v) => (
                  <tr key={v.vehicleId}>
                    <td className="py-2 pr-4 font-medium">{v.licensePlate}</td>
                    <td className="py-2 pr-4">{v.vehicleType}</td>
                    <td className="py-2 pr-4">{v.brandModel ?? '-'}</td>
                    <td className="py-2 pr-4">{v.residentName}</td>
                    <td className="py-2">{v.status}</td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}
      </div>

      <div className="rounded-xl border border-border bg-white p-5 shadow-sm">
        <h2 className="mb-4 text-lg font-semibold text-heading">Danh sách vị trí đỗ xe</h2>
        {slots.length === 0 ? (
          <p className="text-sm text-muted">Chưa có vị trí đỗ xe nào.</p>
        ) : (
          <div className="grid grid-cols-1 gap-3 sm:grid-cols-2 md:grid-cols-4">
            {slots.map((slot) => (
              <div key={slot.parkingSlotId} className="rounded-lg border border-border p-3 text-sm">
                <div className="font-semibold text-heading">
                  {slot.buildingCode} - {slot.slotCode}
                </div>
                <div className="text-muted">Khu vực: {slot.floorOrZone}</div>
                <div className="text-muted">Loại: {slot.vehicleTypeSupported}</div>
                <div className="mt-1 font-medium text-primary">{slot.status}</div>
              </div>
            ))}
          </div>
        )}
      </div>

      {isStaff && (
        <div className="rounded-xl border border-border bg-white p-5 shadow-sm">
          <h2 className="mb-4 text-lg font-semibold text-heading">Lịch sử phân bổ chỗ đỗ</h2>
          {assignments.length === 0 ? (
            <p className="text-sm text-muted">Chưa có phân bổ nào.</p>
          ) : (
            <div className="overflow-x-auto">
              <table className="w-full text-left text-sm">
                <thead className="border-b border-border text-body">
                  <tr>
                    <th className="py-2 pr-4">Biển số</th>
                    <th className="py-2 pr-4">Vị trí</th>
                    <th className="py-2 pr-4">Trạng thái</th>
                    <th className="py-2">Thao tác</th>
                  </tr>
                </thead>
                <tbody className="divide-y divide-border">
                  {assignments.map((a) => (
                    <tr key={a.assignmentId}>
                      <td className="py-2 pr-4 font-medium">{a.licensePlate}</td>
                      <td className="py-2 pr-4">
                        {a.slotCode} ({a.floorOrZone})
                      </td>
                      <td className="py-2 pr-4">{a.status}</td>
                      <td className="py-2">
                        {a.status === 'ACTIVE' && (
                          <button
                            type="button"
                            onClick={() => void handleEndAssignment(a.assignmentId)}
                            className="rounded bg-warning px-2.5 py-1 text-xs font-medium text-white hover:bg-warning/90"
                          >
                            Kết thúc
                          </button>
                        )}
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          )}
        </div>
      )}
    </div>
  );
}
