import { Link } from 'react-router-dom';
import { ChevronLeft, ChevronRight, Eye, Pencil, Users } from 'lucide-react';
import { Button } from '@/components/common/Button';
import { EmptyState } from '@/components/common/EmptyState';
import { LoadingState } from '@/components/common/LoadingState';
import { StatusBadge } from '@/components/common/StatusBadge';
import type { Apartment } from '@/types/domain';

interface ApartmentTableProps {
  apartments: Apartment[];
  isLoading: boolean;
  page: number;
  totalPages: number;
  totalElements: number;
  canManage: boolean;
  onPageChange: (nextPage: number) => void;
  onEdit: (apartment: Apartment) => void;
}

export function ApartmentTable({
  apartments,
  isLoading,
  page,
  totalPages,
  totalElements,
  canManage,
  onPageChange,
  onEdit,
}: ApartmentTableProps) {
  if (isLoading) {
    return <LoadingState title="Đang tải danh sách căn hộ..." />;
  }

  if (apartments.length === 0) {
    return (
      <EmptyState
        title="Không tìm thấy căn hộ"
        description="Không có căn hộ nào phù hợp với bộ lọc tòa nhà, tầng hoặc trạng thái hiện tại."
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
                Mã căn hộ
              </th>
              <th className="whitespace-nowrap px-4 py-3 text-xs font-semibold uppercase tracking-wide text-muted">
                Tòa nhà
              </th>
              <th className="whitespace-nowrap px-4 py-3 text-center text-xs font-semibold uppercase tracking-wide text-muted">
                Tầng
              </th>
              <th className="whitespace-nowrap px-4 py-3 text-right text-xs font-semibold uppercase tracking-wide text-muted">
                Diện tích
              </th>
              <th className="whitespace-nowrap px-4 py-3 text-center text-xs font-semibold uppercase tracking-wide text-muted">
                Phòng ngủ
              </th>
              <th className="whitespace-nowrap px-4 py-3 text-xs font-semibold uppercase tracking-wide text-muted">
                Trạng thái
              </th>
              <th className="whitespace-nowrap px-4 py-3 text-center text-xs font-semibold uppercase tracking-wide text-muted">
                Cư dân hiện tại
              </th>
              <th className="whitespace-nowrap px-4 py-3 text-right text-xs font-semibold uppercase tracking-wide text-muted">
                Thao tác
              </th>
            </tr>
          </thead>
          <tbody className="divide-y divide-border/70">
            {apartments.map((apartment) => (
              <tr key={apartment.apartmentId} className="transition hover:bg-background/80">
                <td className="whitespace-nowrap px-4 py-3.5">
                  <Link
                    to={`/apartments/${apartment.apartmentId}`}
                    className="font-semibold text-primary hover:text-primary-dark hover:underline"
                  >
                    {apartment.apartmentCode}
                  </Link>
                </td>
                <td className="whitespace-nowrap px-4 py-3.5">
                  <Link
                    to={`/buildings/${apartment.buildingId}`}
                    className="text-body hover:text-primary hover:underline"
                  >
                    <span className="font-medium text-heading">{apartment.buildingName}</span>
                    <span className="ml-1.5 text-xs text-muted">({apartment.buildingCode})</span>
                  </Link>
                </td>
                <td className="whitespace-nowrap px-4 py-3.5 text-center text-body">
                  Tầng {apartment.floorNumber}
                </td>
                <td className="whitespace-nowrap px-4 py-3.5 text-right font-medium text-heading">
                  {apartment.areaM2} m²
                </td>
                <td className="whitespace-nowrap px-4 py-3.5 text-center text-body">
                  {apartment.bedroomCount} PN
                </td>
                <td className="whitespace-nowrap px-4 py-3.5">
                  <StatusBadge label={apartment.status} />
                </td>
                <td className="whitespace-nowrap px-4 py-3.5 text-center">
                  <span className="inline-flex items-center gap-1 rounded-full bg-primary-light px-2.5 py-0.5 text-xs font-semibold text-primary">
                    <Users className="h-3.5 w-3.5" />
                    {apartment.currentResidentCount}
                  </span>
                </td>
                <td className="whitespace-nowrap px-4 py-3.5 text-right">
                  <div className="inline-flex items-center justify-end gap-1.5">
                    <Link to={`/apartments/${apartment.apartmentId}`}>
                      <Button size="sm" variant="outline">
                        <Eye className="h-3.5 w-3.5" />
                        Chi tiết
                      </Button>
                    </Link>
                    {canManage && (
                      <Button size="sm" variant="ghost" onClick={() => onEdit(apartment)}>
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
          <strong className="text-heading">{totalElements}</strong> căn hộ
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
