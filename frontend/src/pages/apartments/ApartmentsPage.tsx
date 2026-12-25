import { useCallback, useEffect, useMemo, useState } from 'react';
import { Link, useSearchParams } from 'react-router-dom';
import { Building2, Plus, RotateCcw, Search, X } from 'lucide-react';
import { ContextualBanner } from '@/components/common/ContextualBanner';
import { Button } from '@/components/common/Button';
import { ErrorState } from '@/components/common/ErrorState';
import { INPUT_CLASS } from '@/components/forms/FormField';
import { ApartmentFormModal, type ApartmentFormValues } from '@/pages/apartments/ApartmentFormModal';
import { ApartmentTable } from '@/pages/apartments/ApartmentTable';
import { buildingService } from '@/services/buildingService';
import { apartmentService } from '@/services/apartmentService';
import { ApiClientError } from '@/services/apiClient';
import { useAuth } from '@/hooks/useAuth';
import { useToast } from '@/hooks/useToast';
import type { Apartment, ApartmentStatus, Building } from '@/types/domain';

function parseBuildingIdParam(raw: string | null): number | null {
  if (!raw) {
    return null;
  }
  const parsed = Number(raw);
  return Number.isInteger(parsed) && parsed > 0 ? parsed : null;
}

export function ApartmentsPage() {
  const [searchParams, setSearchParams] = useSearchParams();
  const { hasAnyRole } = useAuth();
  const { showToast } = useToast();

  const urlBuildingId = parseBuildingIdParam(searchParams.get('buildingId'));

  const [buildings, setBuildings] = useState<Building[]>([]);
  const [selectedBuildingId, setSelectedBuildingId] = useState<number | null>(urlBuildingId);
  const [apartmentCodeFilter, setApartmentCodeFilter] = useState('');
  const [floorFilter, setFloorFilter] = useState('');
  const [statusFilter, setStatusFilter] = useState<ApartmentStatus | ''>('');
  const [apartments, setApartments] = useState<Apartment[]>([]);
  const [page, setPage] = useState(0);
  const [totalPages, setTotalPages] = useState(1);
  const [totalElements, setTotalElements] = useState(0);
  const [isLoading, setIsLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);
  const [modalOpen, setModalOpen] = useState(false);
  const [editingApartment, setEditingApartment] = useState<Apartment | null>(null);
  const [createTargetBuildingId, setCreateTargetBuildingId] = useState<number | null>(null);

  const canManage = hasAnyRole(['ADMIN', 'MANAGER']);

  // Keep state synced when navigating from Building Detail ("View Apartments")
  useEffect(() => {
    setSelectedBuildingId(urlBuildingId);
  }, [urlBuildingId]);

  useEffect(() => {
    const loadBuildings = async () => {
      try {
        const res = await buildingService.list({ page: 0, size: 100 });
        setBuildings(res.content);
      } catch {
        setBuildings([]);
      }
    };
    void loadBuildings();
  }, []);

  const loadApartments = useCallback(
    async (
      buildingId: number | null,
      targetPage: number,
      code: string,
      floor: string,
      status: ApartmentStatus | ''
    ) => {
      setIsLoading(true);
      setError(null);
      try {
        const parsedFloor = floor.trim() ? Number(floor) : undefined;
        const res = await apartmentService.list({
          buildingId: buildingId ?? undefined,
          page: targetPage,
          size: 10,
          apartmentCode: code.trim() || undefined,
          floorNumber: parsedFloor && parsedFloor > 0 ? parsedFloor : undefined,
          status: status || undefined,
        });
        setApartments(res.content);
        setPage(res.page);
        setTotalPages(res.totalPages);
        setTotalElements(res.totalElements);
      } catch (err) {
        setError(err instanceof ApiClientError ? err.message : 'Không thể tải danh sách căn hộ');
      } finally {
        setIsLoading(false);
      }
    },
    []
  );

  useEffect(() => {
    void loadApartments(selectedBuildingId, 0, apartmentCodeFilter, floorFilter, statusFilter);
  }, [selectedBuildingId, statusFilter, loadApartments]); // eslint-disable-line react-hooks/exhaustive-deps

  const handleBuildingFilterChange = (nextBuildingId: number | null) => {
    setSelectedBuildingId(nextBuildingId);
    const nextParams = new URLSearchParams(searchParams);
    if (nextBuildingId !== null) {
      nextParams.set('buildingId', String(nextBuildingId));
    } else {
      nextParams.delete('buildingId');
    }
    setSearchParams(nextParams, { replace: true });
  };

  const handleClearAllFilters = () => {
    setApartmentCodeFilter('');
    setFloorFilter('');
    setStatusFilter('');
    handleBuildingFilterChange(null);
    void loadApartments(null, 0, '', '', '');
  };

  const handleOpenCreateModal = () => {
    const fallbackBuildingId = selectedBuildingId ?? buildings[0]?.buildingId ?? null;
    if (fallbackBuildingId === null) {
      showToast({
        tone: 'warning',
        title: 'Chưa có tòa nhà nào',
        description: 'Vui lòng tạo tòa nhà trước khi thêm căn hộ.',
      });
      return;
    }
    setEditingApartment(null);
    setCreateTargetBuildingId(fallbackBuildingId);
    setModalOpen(true);
  };

  const handleSubmitApartment = async (values: ApartmentFormValues) => {
    const targetBuilding = editingApartment?.buildingId ?? createTargetBuildingId ?? selectedBuildingId;
    if (targetBuilding === null) {
      return;
    }
    try {
      if (editingApartment) {
        await apartmentService.update(editingApartment.apartmentId, values);
        showToast({
          tone: 'success',
          title: 'Cập nhật căn hộ thành công',
          description: `Căn hộ ${values.apartmentCode}`,
        });
      } else {
        await apartmentService.create(targetBuilding, values);
        showToast({
          tone: 'success',
          title: 'Thêm căn hộ mới thành công',
          description: `Căn hộ ${values.apartmentCode}`,
        });
      }
      await loadApartments(
        selectedBuildingId,
        page,
        apartmentCodeFilter,
        floorFilter,
        statusFilter
      );
    } catch (err) {
      showToast({
        tone: 'error',
        title: editingApartment ? 'Cập nhật căn hộ thất bại' : 'Thêm căn hộ thất bại',
        description: err instanceof ApiClientError ? err.message : 'Vui lòng kiểm tra lại dữ liệu',
      });
      throw err;
    }
  };

  const selectedBuilding = useMemo(
    () => buildings.find((b) => b.buildingId === selectedBuildingId) ?? null,
    [buildings, selectedBuildingId]
  );

  const modalBuilding = useMemo(() => {
    const id = editingApartment?.buildingId ?? createTargetBuildingId ?? selectedBuildingId;
    return buildings.find((b) => b.buildingId === id) ?? null;
  }, [buildings, editingApartment, createTargetBuildingId, selectedBuildingId]);

  const hasActiveFilters =
    selectedBuildingId !== null ||
    apartmentCodeFilter.trim().length > 0 ||
    floorFilter.trim().length > 0 ||
    statusFilter !== '';

  return (
    <div>
      <ContextualBanner
        imageSrc="/images/apartment-interior-banner.jpg"
        eyebrow="Không gian cư trú"
        title="Quản lý Căn hộ"
        description="Quản lý thông tin chi tiết từng căn hộ: tòa nhà, tầng, diện tích, số phòng ngủ, trạng thái và cư dân hiện tại."
        actions={
          canManage &&
          buildings.length > 0 && (
            <Button variant="accent" onClick={handleOpenCreateModal}>
              <Plus className="h-4 w-4" />
              Thêm căn hộ
            </Button>
          )
        }
      />

      {selectedBuilding && (
        <div className="mb-4 flex flex-wrap items-center justify-between gap-2 rounded-xl border border-primary/25 bg-primary-light px-4 py-3 text-sm text-heading">
          <div className="flex items-center gap-2">
            <Building2 className="h-4 w-4 text-primary" />
            <span>
              Đang lọc căn hộ thuộc tòa nhà:{' '}
              <Link
                to={`/buildings/${selectedBuilding.buildingId}`}
                className="font-semibold text-primary underline hover:text-primary-dark"
              >
                {selectedBuilding.buildingCode} — {selectedBuilding.buildingName}
              </Link>
            </span>
          </div>
          <Button
            size="sm"
            variant="outline"
            onClick={() => handleBuildingFilterChange(null)}
          >
            <X className="h-3.5 w-3.5" />
            Xem tất cả tòa nhà
          </Button>
        </div>
      )}

      <form
        onSubmit={(e) => {
          e.preventDefault();
          void loadApartments(selectedBuildingId, 0, apartmentCodeFilter, floorFilter, statusFilter);
        }}
        className="mb-4 grid grid-cols-1 gap-3 rounded-xl border border-border bg-surface p-4 sm:grid-cols-2 lg:grid-cols-12"
      >
        <div className="lg:col-span-3">
          <select
            aria-label="Lọc theo tòa nhà"
            className={INPUT_CLASS}
            value={selectedBuildingId ?? ''}
            onChange={(e) =>
              handleBuildingFilterChange(e.target.value ? Number(e.target.value) : null)
            }
          >
            <option value="">Tất cả tòa nhà</option>
            {buildings.map((b) => (
              <option key={b.buildingId} value={b.buildingId}>
                {b.buildingCode} — {b.buildingName}
              </option>
            ))}
          </select>
        </div>

        <div className="relative lg:col-span-3">
          <Search className="pointer-events-none absolute left-3 top-2.5 h-4 w-4 text-muted" />
          <input
            type="text"
            value={apartmentCodeFilter}
            onChange={(e) => setApartmentCodeFilter(e.target.value)}
            placeholder="Tìm theo mã căn hộ (VD: A101)"
            className={`${INPUT_CLASS} pl-9`}
          />
        </div>

        <div className="lg:col-span-2">
          <input
            type="number"
            min={1}
            value={floorFilter}
            onChange={(e) => setFloorFilter(e.target.value)}
            placeholder="Lọc theo tầng..."
            className={INPUT_CLASS}
          />
        </div>

        <div className="lg:col-span-2">
          <select
            aria-label="Lọc trạng thái căn hộ"
            className={INPUT_CLASS}
            value={statusFilter}
            onChange={(e) => setStatusFilter(e.target.value as ApartmentStatus | '')}
          >
            <option value="">Tất cả trạng thái</option>
            <option value="OCCUPIED">OCCUPIED (Đang ở)</option>
            <option value="VACANT">VACANT (Trống)</option>
            <option value="MAINTENANCE">MAINTENANCE (Bảo trì)</option>
            <option value="INACTIVE">INACTIVE (Ngừng sử dụng)</option>
          </select>
        </div>

        <div className="flex items-center gap-2 lg:col-span-2">
          <Button type="submit" variant="secondary" className="flex-1">
            Lọc
          </Button>
          {hasActiveFilters && (
            <Button
              type="button"
              variant="outline"
              onClick={handleClearAllFilters}
              title="Xóa tất cả bộ lọc"
            >
              <RotateCcw className="h-4 w-4" />
            </Button>
          )}
        </div>
      </form>

      {error ? (
        <ErrorState
          message={error}
          onRetry={() =>
            void loadApartments(
              selectedBuildingId,
              page,
              apartmentCodeFilter,
              floorFilter,
              statusFilter
            )
          }
        />
      ) : (
        <ApartmentTable
          apartments={apartments}
          isLoading={isLoading}
          page={page}
          totalPages={totalPages}
          totalElements={totalElements}
          canManage={canManage}
          onPageChange={(next) =>
            void loadApartments(
              selectedBuildingId,
              next,
              apartmentCodeFilter,
              floorFilter,
              statusFilter
            )
          }
          onEdit={(apartment) => {
            setEditingApartment(apartment);
            setModalOpen(true);
          }}
        />
      )}

      <ApartmentFormModal
        isOpen={modalOpen}
        editingApartment={editingApartment}
        buildingLabel={
          modalBuilding
            ? `${modalBuilding.buildingCode} — ${modalBuilding.buildingName}`
            : undefined
        }
        buildings={buildings}
        selectedBuildingId={createTargetBuildingId}
        onSelectBuilding={(id) => setCreateTargetBuildingId(id)}
        onSubmit={handleSubmitApartment}
        onClose={() => {
          setModalOpen(false);
          setEditingApartment(null);
        }}
      />
    </div>
  );
}
