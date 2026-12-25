import { useCallback, useEffect, useState } from 'react';
import { Plus, RotateCcw, Search } from 'lucide-react';
import { ContextualBanner } from '@/components/common/ContextualBanner';
import { Button } from '@/components/common/Button';
import { ErrorState } from '@/components/common/ErrorState';
import { INPUT_CLASS } from '@/components/forms/FormField';
import { BuildingFormModal, type BuildingFormValues } from '@/pages/buildings/BuildingFormModal';
import { BuildingTable } from '@/pages/buildings/BuildingTable';
import { buildingService } from '@/services/buildingService';
import { ApiClientError } from '@/services/apiClient';
import { useAuth } from '@/hooks/useAuth';
import { useToast } from '@/hooks/useToast';
import type { Building, BuildingStatus } from '@/types/domain';

export function BuildingsPage() {
  const { hasAnyRole } = useAuth();
  const { showToast } = useToast();

  const [buildings, setBuildings] = useState<Building[]>([]);
  const [searchInput, setSearchInput] = useState('');
  const [appliedKeyword, setAppliedKeyword] = useState('');
  const [statusFilter, setStatusFilter] = useState<BuildingStatus | ''>('');
  const [page, setPage] = useState(0);
  const [totalPages, setTotalPages] = useState(1);
  const [totalElements, setTotalElements] = useState(0);
  const [isLoading, setIsLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);
  const [modalOpen, setModalOpen] = useState(false);
  const [editingBuilding, setEditingBuilding] = useState<Building | null>(null);

  const canCreate = hasAnyRole(['ADMIN']);
  const canEdit = hasAnyRole(['ADMIN', 'MANAGER']);

  const loadBuildings = useCallback(
    async (targetPage: number, keyword: string, status: BuildingStatus | '') => {
      setIsLoading(true);
      setError(null);
      try {
        const res = await buildingService.list({
          page: targetPage,
          size: 10,
          keyword: keyword.trim() || undefined,
          status: status || undefined,
        });
        setBuildings(res.content);
        setPage(res.page);
        setTotalPages(res.totalPages);
        setTotalElements(res.totalElements);
      } catch (err) {
        setError(err instanceof ApiClientError ? err.message : 'Không thể tải danh sách tòa nhà');
      } finally {
        setIsLoading(false);
      }
    },
    []
  );

  useEffect(() => {
    void loadBuildings(0, appliedKeyword, statusFilter);
  }, [appliedKeyword, statusFilter, loadBuildings]);

  const handleSearchSubmit = (event: React.FormEvent) => {
    event.preventDefault();
    setAppliedKeyword(searchInput.trim());
  };

  const handleResetFilters = () => {
    setSearchInput('');
    setAppliedKeyword('');
    setStatusFilter('');
  };

  const handleSubmitBuilding = async (values: BuildingFormValues) => {
    try {
      if (editingBuilding) {
        await buildingService.update(editingBuilding.buildingId, values);
        showToast({
          tone: 'success',
          title: 'Cập nhật tòa nhà thành công',
          description: `${values.buildingCode} — ${values.buildingName}`,
        });
      } else {
        await buildingService.create({
          buildingCode: values.buildingCode,
          buildingName: values.buildingName,
          address: values.address,
        });
        showToast({
          tone: 'success',
          title: 'Tạo tòa nhà mới thành công',
          description: `${values.buildingCode} — ${values.buildingName}`,
        });
      }
      await loadBuildings(page, appliedKeyword, statusFilter);
    } catch (err) {
      showToast({
        tone: 'error',
        title: editingBuilding ? 'Cập nhật tòa nhà thất bại' : 'Tạo tòa nhà thất bại',
        description: err instanceof ApiClientError ? err.message : 'Vui lòng kiểm tra lại dữ liệu',
      });
      throw err;
    }
  };

  const hasActiveFilter = appliedKeyword.length > 0 || statusFilter !== '';

  return (
    <div>
      <ContextualBanner
        imageSrc="/images/building-architecture-banner.jpg"
        eyebrow="Quản trị bất động sản"
        title="Quản lý Tòa nhà"
        description="Quản lý thông tin tổng quan cấp tòa nhà, địa chỉ, quy mô tầng và tình trạng lấp đầy căn hộ."
        actions={
          canCreate && (
            <Button
              variant="accent"
              onClick={() => {
                setEditingBuilding(null);
                setModalOpen(true);
              }}
            >
              <Plus className="h-4 w-4" />
              Thêm tòa nhà
            </Button>
          )
        }
      />

      <form
        onSubmit={handleSearchSubmit}
        className="mb-4 grid grid-cols-1 gap-3 rounded-xl border border-border bg-surface p-4 sm:grid-cols-12"
      >
        <div className="relative sm:col-span-6">
          <Search className="pointer-events-none absolute left-3 top-2.5 h-4 w-4 text-muted" />
          <input
            type="text"
            value={searchInput}
            onChange={(e) => setSearchInput(e.target.value)}
            placeholder="Tìm theo mã tòa nhà, tên tòa nhà hoặc địa chỉ..."
            className={`${INPUT_CLASS} pl-9`}
          />
        </div>

        <div className="sm:col-span-3">
          <select
            aria-label="Lọc trạng thái tòa nhà"
            className={INPUT_CLASS}
            value={statusFilter}
            onChange={(e) => setStatusFilter(e.target.value as BuildingStatus | '')}
          >
            <option value="">Tất cả trạng thái</option>
            <option value="ACTIVE">ACTIVE (Hoạt động)</option>
            <option value="MAINTENANCE">MAINTENANCE (Bảo trì)</option>
            <option value="INACTIVE">INACTIVE (Ngừng hoạt động)</option>
          </select>
        </div>

        <div className="flex items-center gap-2 sm:col-span-3">
          <Button type="submit" variant="secondary" className="flex-1">
            Tìm kiếm
          </Button>
          {hasActiveFilter && (
            <Button
              type="button"
              variant="outline"
              onClick={handleResetFilters}
              title="Xóa bộ lọc tìm kiếm"
            >
              <RotateCcw className="h-4 w-4" />
            </Button>
          )}
        </div>
      </form>

      {error ? (
        <ErrorState
          message={error}
          onRetry={() => void loadBuildings(page, appliedKeyword, statusFilter)}
        />
      ) : (
        <BuildingTable
          buildings={buildings}
          isLoading={isLoading}
          page={page}
          totalPages={totalPages}
          totalElements={totalElements}
          canEdit={canEdit}
          onPageChange={(nextPage) => void loadBuildings(nextPage, appliedKeyword, statusFilter)}
          onEdit={(building) => {
            setEditingBuilding(building);
            setModalOpen(true);
          }}
        />
      )}

      <BuildingFormModal
        isOpen={modalOpen}
        editingBuilding={editingBuilding}
        onSubmit={handleSubmitBuilding}
        onClose={() => {
          setModalOpen(false);
          setEditingBuilding(null);
        }}
      />
    </div>
  );
}
