import { useCallback, useEffect, useState } from 'react';
import { Link, useParams } from 'react-router-dom';
import {
  ArrowLeft,
  Building2,
  Calendar,
  CheckCircle2,
  DoorOpen,
  Home,
  Layers,
  MapPin,
  Pencil,
  Percent,
  ShieldCheck,
  UserCheck,
} from 'lucide-react';
import { ContextualBanner } from '@/components/common/ContextualBanner';
import { Button } from '@/components/common/Button';
import { StatusBadge } from '@/components/common/StatusBadge';
import { LoadingState } from '@/components/common/LoadingState';
import { ErrorState } from '@/components/common/ErrorState';
import { EmptyState } from '@/components/common/EmptyState';
import { BuildingFormModal, type BuildingFormValues } from '@/pages/buildings/BuildingFormModal';
import { buildingService } from '@/services/buildingService';
import { ApiClientError } from '@/services/apiClient';
import { useAuth } from '@/hooks/useAuth';
import { useToast } from '@/hooks/useToast';
import type { Building, BuildingStaff, BuildingStatistics } from '@/types/domain';
import { formatDate } from '@/utils/format';

export function BuildingDetailPage() {
  const { id } = useParams<{ id: string }>();
  const buildingId = Number(id);
  const { hasAnyRole } = useAuth();
  const { showToast } = useToast();

  const [building, setBuilding] = useState<Building | null>(null);
  const [statistics, setStatistics] = useState<BuildingStatistics | null>(null);
  const [staffList, setStaffList] = useState<BuildingStaff[]>([]);
  const [isLoading, setIsLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);
  const [showEditBuilding, setShowEditBuilding] = useState(false);

  const canEdit = hasAnyRole(['ADMIN', 'MANAGER']);

  const loadDetail = useCallback(async () => {
    if (!Number.isFinite(buildingId) || buildingId <= 0) {
      setError('Mã tòa nhà không hợp lệ');
      setIsLoading(false);
      return;
    }
    setIsLoading(true);
    setError(null);
    try {
      const [buildingRes, statsRes, staffRes] = await Promise.all([
        buildingService.getById(buildingId),
        buildingService.getStatistics(buildingId),
        buildingService.listStaff(buildingId),
      ]);
      setBuilding(buildingRes);
      setStatistics(statsRes);
      setStaffList(staffRes);
    } catch (err) {
      setError(err instanceof ApiClientError ? err.message : 'Không thể tải thông tin tòa nhà');
    } finally {
      setIsLoading(false);
    }
  }, [buildingId]);

  useEffect(() => {
    void loadDetail();
  }, [loadDetail]);

  const handleUpdateBuilding = async (values: BuildingFormValues) => {
    try {
      const updated = await buildingService.update(buildingId, values);
      setBuilding(updated);
      showToast({ tone: 'success', title: 'Đã cập nhật thông tin tòa nhà' });
    } catch (err) {
      showToast({
        tone: 'error',
        title: 'Cập nhật thất bại',
        description: err instanceof ApiClientError ? err.message : 'Vui lòng thử lại',
      });
      throw err;
    }
  };

  if (isLoading && !building) {
    return <LoadingState title="Đang tải chi tiết tòa nhà..." />;
  }

  if (error || !building) {
    return (
      <ErrorState
        message={error ?? 'Không tìm thấy tòa nhà'}
        onRetry={() => void loadDetail()}
      />
    );
  }

  const totalApartments = statistics?.totalApartments ?? building.totalApartments;
  const occupiedApartments = statistics?.occupiedApartments ?? building.occupiedApartments;
  const vacantApartments = statistics?.vacantApartments ?? building.vacantApartments;
  const maintenanceApartments = statistics?.maintenanceApartments ?? 0;
  const numberOfFloors = statistics?.numberOfFloors ?? building.numberOfFloors;
  const occupancyRate =
    totalApartments === 0 ? 0 : Number(statistics?.occupancyRate ?? building.occupancyRate ?? 0);

  return (
    <div className="space-y-6">
      <ContextualBanner
        imageSrc="/images/building-architecture-banner.jpg"
        eyebrow="Hồ sơ tòa nhà"
        title={`${building.buildingCode} — ${building.buildingName}`}
        description="Thông tin tổng quan tòa nhà, thống kê sử dụng căn hộ và đội ngũ quản lý được phân công."
        actions={
          <>
            <Link to="/buildings">
              <Button variant="secondary" size="sm">
                <ArrowLeft className="h-4 w-4" />
                Danh sách tòa nhà
              </Button>
            </Link>
            {canEdit && (
              <Button variant="secondary" size="sm" onClick={() => setShowEditBuilding(true)}>
                <Pencil className="h-4 w-4" />
                Chỉnh sửa tòa nhà
              </Button>
            )}
            <Link to={`/apartments?buildingId=${building.buildingId}`}>
              <Button variant="accent" size="sm">
                <DoorOpen className="h-4 w-4" />
                Xem danh sách căn hộ
              </Button>
            </Link>
          </>
        }
      />

      {/* Thẻ thống kê tòa nhà */}
      <section aria-label="Thống kê tòa nhà" className="grid grid-cols-1 gap-4 sm:grid-cols-2 lg:grid-cols-4">
        <div className="rounded-xl border border-border bg-surface p-5 shadow-xs">
          <div className="flex items-center justify-between">
            <p className="text-xs font-medium uppercase tracking-wide text-muted">
              Tổng số căn hộ
            </p>
            <Home className="h-4 w-4 text-primary" />
          </div>
          <p className="mt-2 text-2xl font-bold text-heading">{totalApartments}</p>
          <p className="mt-1 text-xs text-muted">
            {maintenanceApartments > 0
              ? `Bao gồm ${maintenanceApartments} căn hộ đang bảo trì`
              : 'Căn hộ hợp lệ thuộc tòa nhà'}
          </p>
        </div>

        <div className="rounded-xl border border-border bg-surface p-5 shadow-xs">
          <div className="flex items-center justify-between">
            <p className="text-xs font-medium uppercase tracking-wide text-muted">
              Đang có người ở
            </p>
            <CheckCircle2 className="h-4 w-4 text-success" />
          </div>
          <p className="mt-2 text-2xl font-bold text-success">{occupiedApartments}</p>
          <p className="mt-1 text-xs text-muted">Trạng thái OCCUPIED hoặc có cư dân ACTIVE</p>
        </div>

        <div className="rounded-xl border border-border bg-surface p-5 shadow-xs">
          <div className="flex items-center justify-between">
            <p className="text-xs font-medium uppercase tracking-wide text-muted">
              Căn hộ còn trống
            </p>
            <DoorOpen className="h-4 w-4 text-warning" />
          </div>
          <p className="mt-2 text-2xl font-bold text-warning">{vacantApartments}</p>
          <p className="mt-1 text-xs text-muted">Trạng thái VACANT và chưa có cư dân ở</p>
        </div>

        <div className="rounded-xl border border-border bg-surface p-5 shadow-xs">
          <div className="flex items-center justify-between">
            <p className="text-xs font-medium uppercase tracking-wide text-muted">
              Tỷ lệ lấp đầy
            </p>
            <Percent className="h-4 w-4 text-secondary" />
          </div>
          <p className="mt-2 text-2xl font-bold text-primary">{occupancyRate.toFixed(2)}%</p>
          <div className="mt-2 h-2 w-full overflow-hidden rounded-full bg-surface-muted">
            <div
              className="h-full rounded-full bg-primary transition-all"
              style={{ width: `${Math.min(Math.max(occupancyRate, 0), 100)}%` }}
            />
          </div>
        </div>
      </section>

      {/* Thông tin cơ bản của tòa nhà */}
      <section className="rounded-xl border border-border bg-surface p-6 shadow-xs">
        <div className="mb-4 flex flex-wrap items-center justify-between gap-2">
          <h2 className="text-base font-semibold text-heading">Thông tin cơ bản tòa nhà</h2>
          <StatusBadge label={building.status} />
        </div>

        <dl className="grid grid-cols-1 gap-4 sm:grid-cols-2 lg:grid-cols-3">
          <div className="rounded-lg bg-surface-muted p-4">
            <dt className="flex items-center gap-1.5 text-xs text-muted">
              <Building2 className="h-3.5 w-3.5" />
              Mã tòa nhà
            </dt>
            <dd className="mt-1 text-sm font-bold text-heading">{building.buildingCode}</dd>
          </div>

          <div className="rounded-lg bg-surface-muted p-4">
            <dt className="flex items-center gap-1.5 text-xs text-muted">
              <Building2 className="h-3.5 w-3.5" />
              Tên tòa nhà
            </dt>
            <dd className="mt-1 text-sm font-semibold text-heading">{building.buildingName}</dd>
          </div>

          <div className="rounded-lg bg-surface-muted p-4">
            <dt className="flex items-center gap-1.5 text-xs text-muted">
              <Layers className="h-3.5 w-3.5" />
              Số tầng (theo dữ liệu căn hộ)
            </dt>
            <dd className="mt-1 text-sm font-bold text-heading">
              {numberOfFloors > 0 ? `${numberOfFloors} tầng` : 'Chưa có dữ liệu tầng'}
            </dd>
          </div>

          <div className="rounded-lg bg-surface-muted p-4 sm:col-span-2">
            <dt className="flex items-center gap-1.5 text-xs text-muted">
              <MapPin className="h-3.5 w-3.5" />
              Địa chỉ đầy đủ
            </dt>
            <dd className="mt-1 text-sm font-semibold text-heading">{building.address}</dd>
          </div>

          <div className="rounded-lg bg-surface-muted p-4">
            <dt className="flex items-center gap-1.5 text-xs text-muted">
              <Calendar className="h-3.5 w-3.5" />
              Ngày tạo / Cập nhật
            </dt>
            <dd className="mt-1 text-xs font-medium text-body">
              Tạo: {formatDate(building.createdAt)} · Sửa: {formatDate(building.updatedAt)}
            </dd>
          </div>
        </dl>
      </section>

      {/* Nhân viên được phân công quản lý tòa nhà */}
      <section className="rounded-xl border border-border bg-surface p-6 shadow-xs">
        <div className="mb-4 flex flex-wrap items-center justify-between gap-2">
          <div>
            <h2 className="flex items-center gap-2 text-base font-semibold text-heading">
              <ShieldCheck className="h-4 w-4 text-primary" />
              Nhân sự quản lý tòa nhà ({staffList.length})
            </h2>
            <p className="mt-0.5 text-xs text-muted">
              Danh sách Ban quản lý (MANAGER) và Kế toán (ACCOUNTANT) được phân công phụ trách tòa nhà này.
            </p>
          </div>
          <Link to={`/apartments?buildingId=${building.buildingId}`}>
            <Button variant="outline" size="sm">
              <DoorOpen className="h-4 w-4" />
              Đi tới Quản lý Căn hộ ({totalApartments})
            </Button>
          </Link>
        </div>

        {staffList.length === 0 ? (
          <EmptyState
            title="Chưa phân công nhân sự"
            description="Tòa nhà này chưa có nhân viên Ban quản lý hoặc Kế toán nào được gán trực tiếp."
          />
        ) : (
          <div className="grid grid-cols-1 gap-3 sm:grid-cols-2 lg:grid-cols-3">
            {staffList.map((staff) => (
              <div
                key={`${staff.userId}-${staff.roleCode}`}
                className="flex items-start justify-between rounded-lg border border-border bg-surface-muted/70 p-4"
              >
                <div className="min-w-0">
                  <p className="flex items-center gap-1.5 truncate text-sm font-semibold text-heading">
                    <UserCheck className="h-4 w-4 shrink-0 text-primary" />
                    {staff.fullName}
                  </p>
                  <p className="mt-0.5 truncate text-xs text-body">{staff.email}</p>
                  <p className="mt-1.5 text-[11px] text-muted">
                    Phân công ngày: {formatDate(staff.assignedAt)}
                  </p>
                </div>
                <StatusBadge label={staff.roleCode} />
              </div>
            ))}
          </div>
        )}
      </section>

      <BuildingFormModal
        isOpen={showEditBuilding}
        editingBuilding={building}
        onSubmit={handleUpdateBuilding}
        onClose={() => setShowEditBuilding(false)}
      />
    </div>
  );
}
