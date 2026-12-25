import { Link } from 'react-router-dom';
import { Building2, ChevronLeft, ChevronRight, DoorOpen, Eye, Layers, MapPin, Pencil } from 'lucide-react';
import { Button } from '@/components/common/Button';
import { EmptyState } from '@/components/common/EmptyState';
import { LoadingState } from '@/components/common/LoadingState';
import { StatusBadge } from '@/components/common/StatusBadge';
import type { Building } from '@/types/domain';

interface BuildingTableProps {
  buildings: Building[];
  isLoading: boolean;
  page: number;
  totalPages: number;
  totalElements: number;
  canEdit: boolean;
  onPageChange: (nextPage: number) => void;
  onEdit: (building: Building) => void;
}

export function BuildingTable({
  buildings,
  isLoading,
  page,
  totalPages,
  totalElements,
  canEdit,
  onPageChange,
  onEdit,
}: BuildingTableProps) {
  if (isLoading) {
    return <LoadingState title="Đang tải danh sách tòa nhà..." />;
  }

  if (buildings.length === 0) {
    return (
      <EmptyState
        title="Không tìm thấy tòa nhà"
        description="Không có tòa nhà nào phù hợp với từ khóa tìm kiếm hoặc bộ lọc trạng thái hiện tại."
      />
    );
  }

  return (
    <div className="overflow-hidden rounded-xl border border-border bg-surface shadow-xs">
      <div className="overflow-x-auto">
        <table className="min-w-full divide-y divide-border text-left text-sm">
          <thead className="bg-surface-muted">
            <tr>
              <th className="whitespace-nowrap px-4 py-3 text-xs font-semibold uppercase tracking-wide text-muted">
                Mã tòa nhà
              </th>
              <th className="whitespace-nowrap px-4 py-3 text-xs font-semibold uppercase tracking-wide text-muted">
                Tên tòa nhà
              </th>
              <th className="px-4 py-3 text-xs font-semibold uppercase tracking-wide text-muted">
                Địa chỉ
              </th>
              <th className="whitespace-nowrap px-4 py-3 text-center text-xs font-semibold uppercase tracking-wide text-muted">
                Số tầng
              </th>
              <th className="whitespace-nowrap px-4 py-3 text-center text-xs font-semibold uppercase tracking-wide text-muted">
                Tổng căn hộ
              </th>
              <th className="whitespace-nowrap px-4 py-3 text-center text-xs font-semibold uppercase tracking-wide text-muted">
                Đang ở / Trống
              </th>
              <th className="whitespace-nowrap px-4 py-3 text-xs font-semibold uppercase tracking-wide text-muted">
                Trạng thái
              </th>
              <th className="whitespace-nowrap px-4 py-3 text-right text-xs font-semibold uppercase tracking-wide text-muted">
                Thao tác
              </th>
            </tr>
          </thead>
          <tbody className="divide-y divide-border/70">
            {buildings.map((building) => (
              <tr key={building.buildingId} className="transition hover:bg-background/80">
                <td className="whitespace-nowrap px-4 py-3.5">
                  <Link
                    to={`/buildings/${building.buildingId}`}
                    className="inline-flex items-center gap-1.5 font-semibold text-primary hover:text-primary-dark hover:underline"
                  >
                    <Building2 className="h-4 w-4 text-primary" />
                    {building.buildingCode}
                  </Link>
                </td>
                <td className="whitespace-nowrap px-4 py-3.5 font-medium text-heading">
                  {building.buildingName}
                </td>
                <td className="max-w-xs px-4 py-3.5 text-body">
                  <span className="inline-flex items-start gap-1.5">
                    <MapPin className="mt-0.5 h-3.5 w-3.5 shrink-0 text-muted" />
                    <span className="line-clamp-2">{building.address}</span>
                  </span>
                </td>
                <td className="whitespace-nowrap px-4 py-3.5 text-center text-body">
                  <span className="inline-flex items-center gap-1 rounded-md bg-surface-muted px-2 py-0.5 text-xs font-medium text-body">
                    <Layers className="h-3.5 w-3.5 text-muted" />
                    {building.numberOfFloors}
                  </span>
                </td>
                <td className="whitespace-nowrap px-4 py-3.5 text-center font-semibold text-heading">
                  {building.totalApartments}
                </td>
                <td className="whitespace-nowrap px-4 py-3.5 text-center">
                  <div className="inline-flex items-center gap-1 text-xs font-semibold">
                    <span className="rounded bg-success-bg px-2 py-0.5 text-success">
                      {building.occupiedApartments}
                    </span>
                    <span className="text-muted">/</span>
                    <span className="rounded bg-warning-bg px-2 py-0.5 text-warning">
                      {building.vacantApartments}
                    </span>
                  </div>
                </td>
                <td className="whitespace-nowrap px-4 py-3.5">
                  <StatusBadge label={building.status} />
                </td>
                <td className="whitespace-nowrap px-4 py-3.5 text-right">
                  <div className="inline-flex items-center justify-end gap-1.5">
                    <Link to={`/buildings/${building.buildingId}`}>
                      <Button size="sm" variant="outline">
                        <Eye className="h-3.5 w-3.5" />
                        Chi tiết
                      </Button>
                    </Link>
                    <Link to={`/apartments?buildingId=${building.buildingId}`}>
                      <Button size="sm" variant="ghost" title="Xem danh sách căn hộ của tòa nhà này">
                        <DoorOpen className="h-3.5 w-3.5" />
                        Căn hộ
                      </Button>
                    </Link>
                    {canEdit && (
                      <Button size="sm" variant="ghost" onClick={() => onEdit(building)}>
                        <Pencil className="h-3.5 w-3.5" />
                        Sửa
                      </Button>
                    )}
                  </div>
                </td>
              </tr>
            ))}
          </tbody>
        </table>
      </div>

      <div className="flex flex-wrap items-center justify-between gap-2 border-t border-border bg-surface-muted/60 px-4 py-3 text-xs text-muted">
        <span>
          Trang <strong className="text-heading">{page + 1}</strong> / {Math.max(totalPages, 1)} · Tổng{' '}
          <strong className="text-heading">{totalElements}</strong> tòa nhà
        </span>
        <div className="flex items-center gap-1.5">
          <Button
            size="sm"
            variant="outline"
            disabled={page <= 0}
            onClick={() => onPageChange(page - 1)}
          >
            <ChevronLeft className="h-3.5 w-3.5" />
            Trước
          </Button>
          <Button
            size="sm"
            variant="outline"
            disabled={page + 1 >= totalPages}
            onClick={() => onPageChange(page + 1)}
          >
            Sau
            <ChevronRight className="h-3.5 w-3.5" />
          </Button>
        </div>
      </div>
    </div>
  );
}
