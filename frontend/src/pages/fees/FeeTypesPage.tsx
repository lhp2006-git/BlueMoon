import { useCallback, useEffect, useMemo, useState } from 'react';
import { Pencil, Plus, Search } from 'lucide-react';
import { PageHeader } from '@/components/common/PageHeader';
import { Button } from '@/components/common/Button';
import { ErrorState } from '@/components/common/ErrorState';
import { StatusBadge } from '@/components/common/StatusBadge';
import { DataTable, type TableColumn } from '@/components/tables/DataTable';
import { INPUT_CLASS } from '@/components/forms/FormField';
import { FeeTypeFormModal, type FeeTypeFormValues } from '@/pages/fees/FeeTypeFormModal';
import { feeTypeService } from '@/services/feeTypeService';
import { ApiClientError } from '@/services/apiClient';
import { useAuth } from '@/hooks/useAuth';
import { useToast } from '@/hooks/useToast';
import type { FeeCalculationMethod, FeeType } from '@/types/domain';
import { formatCurrency, formatDate } from '@/utils/format';

export function FeeTypesPage() {
  const { hasAnyRole } = useAuth();
  const { showToast } = useToast();

  const [feeTypes, setFeeTypes] = useState<FeeType[]>([]);
  const [searchKeyword, setSearchKeyword] = useState('');
  const [methodFilter, setMethodFilter] = useState<FeeCalculationMethod | ''>('');
  const [activeFilter, setActiveFilter] = useState<'' | 'true' | 'false'>('');
  const [page, setPage] = useState(0);
  const [totalPages, setTotalPages] = useState(1);
  const [totalElements, setTotalElements] = useState(0);
  const [isLoading, setIsLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);
  const [modalOpen, setModalOpen] = useState(false);
  const [editingFeeType, setEditingFeeType] = useState<FeeType | null>(null);

  const canManage = hasAnyRole(['ADMIN', 'MANAGER', 'ACCOUNTANT']);

  const loadFeeTypes = useCallback(
    async (
      targetPage: number,
      method: FeeCalculationMethod | '',
      isActiveStr: '' | 'true' | 'false'
    ) => {
      setIsLoading(true);
      setError(null);
      try {
        const res = await feeTypeService.list({
          page: targetPage,
          size: 10,
          calculationMethod: method || undefined,
          isActive: isActiveStr === '' ? undefined : isActiveStr === 'true',
        });
        setFeeTypes(res.content);
        setPage(res.page);
        setTotalPages(res.totalPages);
        setTotalElements(res.totalElements);
      } catch (err) {
        setError(err instanceof ApiClientError ? err.message : 'Không thể tải biểu phí');
      } finally {
        setIsLoading(false);
      }
    },
    []
  );

  useEffect(() => {
    void loadFeeTypes(0, methodFilter, activeFilter);
  }, [methodFilter, activeFilter, loadFeeTypes]);

  const visibleFeeTypes = useMemo(() => {
    const q = searchKeyword.trim().toLowerCase();
    if (!q) {
      return feeTypes;
    }
    return feeTypes.filter(
      (f) =>
        f.feeName.toLowerCase().includes(q) ||
        (f.description ?? '').toLowerCase().includes(q)
    );
  }, [feeTypes, searchKeyword]);

  const handleSubmitFeeType = async (values: FeeTypeFormValues) => {
    try {
      if (editingFeeType) {
        await feeTypeService.update(editingFeeType.feeTypeId, {
          feeName: values.feeName,
          description: values.description || null,
          calculationMethod: values.calculationMethod,
          unitPrice: values.unitPrice,
          effectiveFrom: values.effectiveFrom,
          effectiveTo: values.effectiveTo || null,
          isActive: values.isActive,
        });
        showToast({ tone: 'success', title: `Đã cập nhật loại phí "${values.feeName}"` });
      } else {
        await feeTypeService.create({
          buildingId: values.buildingId ? Number(values.buildingId) : null,
          feeName: values.feeName,
          description: values.description || null,
          calculationMethod: values.calculationMethod,
          unitPrice: values.unitPrice,
          effectiveFrom: values.effectiveFrom,
          effectiveTo: values.effectiveTo || null,
        });
        showToast({ tone: 'success', title: `Đã thêm loại phí "${values.feeName}"` });
      }
      await loadFeeTypes(page, methodFilter, activeFilter);
    } catch (err) {
      showToast({
        tone: 'error',
        title: editingFeeType ? 'Cập nhật loại phí thất bại' : 'Tạo loại phí thất bại',
        description: err instanceof ApiClientError ? err.message : 'Vui lòng kiểm tra lại dữ liệu',
      });
      throw err;
    }
  };

  const columns: TableColumn<FeeType>[] = [
    {
      key: 'name',
      header: 'Tên loại phí',
      render: (f) => (
        <div>
          <p className="font-semibold text-heading">{f.feeName}</p>
          {f.description && <p className="text-xs text-muted">{f.description}</p>}
        </div>
      ),
    },
    {
      key: 'scope',
      header: 'Phạm vi',
      render: (f) =>
        f.buildingId ? (
          <StatusBadge label={`Tòa #${f.buildingId}`} tone="info" />
        ) : (
          <StatusBadge label="Toàn hệ thống" tone="neutral" />
        ),
    },
    {
      key: 'method',
      header: 'Cách tính',
      render: (f) => <StatusBadge label={f.calculationMethod} tone="info" />,
    },
    {
      key: 'price',
      header: 'Đơn giá (VND)',
      render: (f) => <span className="font-semibold text-heading">{formatCurrency(f.unitPrice)}</span>,
    },
    {
      key: 'effective',
      header: 'Hiệu lực',
      render: (f) =>
        `${formatDate(f.effectiveFrom)} → ${f.effectiveTo ? formatDate(f.effectiveTo) : 'Vô thời hạn'}`,
    },
    {
      key: 'active',
      header: 'Trạng thái',
      render: (f) => (
        <StatusBadge label={f.isActive ? 'ACTIVE' : 'INACTIVE'} tone={f.isActive ? 'success' : 'neutral'} />
      ),
    },
    {
      key: 'actions',
      header: 'Thao tác',
      render: (f) =>
        canManage ? (
          <Button
            size="sm"
            variant="ghost"
            onClick={() => {
              setEditingFeeType(f);
              setModalOpen(true);
            }}
          >
            <Pencil className="h-3.5 w-3.5" />
            Sửa
          </Button>
        ) : (
          <span className="text-xs text-muted">—</span>
        ),
    },
  ];

  return (
    <div>
      <PageHeader
        title="Quản lý Biểu phí"
        description="Thiết lập và cập nhật đơn giá phí cố định, theo diện tích, theo cư dân và theo chỉ số."
        actions={
          canManage && (
            <Button
              onClick={() => {
                setEditingFeeType(null);
                setModalOpen(true);
              }}
            >
              <Plus className="h-4 w-4" />
              Thêm loại phí
            </Button>
          )
        }
      />

      <div className="mb-4 grid grid-cols-1 gap-3 rounded-xl border border-border bg-surface p-4 sm:grid-cols-3">
        <div className="relative">
          <Search className="pointer-events-none absolute left-3 top-2.5 h-4 w-4 text-muted" />
          <input
            type="text"
            value={searchKeyword}
            onChange={(e) => setSearchKeyword(e.target.value)}
            placeholder="Tìm theo tên hoặc mô tả phí..."
            className={`${INPUT_CLASS} pl-9`}
          />
        </div>

        <select
          aria-label="Lọc phương thức tính phí"
          className={INPUT_CLASS}
          value={methodFilter}
          onChange={(e) => setMethodFilter(e.target.value as FeeCalculationMethod | '')}
        >
          <option value="">Tất cả phương thức tính</option>
          <option value="FIXED">FIXED (Phí cố định)</option>
          <option value="PER_AREA">PER_AREA (Theo diện tích m²)</option>
          <option value="PER_PERSON">PER_PERSON (Theo số cư dân)</option>
          <option value="METERED">METERED (Theo chỉ số sử dụng)</option>
        </select>

        <select
          aria-label="Lọc trạng thái hiệu lực"
          className={INPUT_CLASS}
          value={activeFilter}
          onChange={(e) => setActiveFilter(e.target.value as '' | 'true' | 'false')}
        >
          <option value="">Tất cả trạng thái</option>
          <option value="true">Đang áp dụng (ACTIVE)</option>
          <option value="false">Ngừng áp dụng (INACTIVE)</option>
        </select>
      </div>

      {error ? (
        <ErrorState message={error} onRetry={() => void loadFeeTypes(page, methodFilter, activeFilter)} />
      ) : (
        <DataTable
          columns={columns}
          data={visibleFeeTypes}
          rowKey={(f) => f.feeTypeId}
          isLoading={isLoading}
          page={page}
          totalPages={totalPages}
          totalElements={totalElements}
          onPageChange={(next) => void loadFeeTypes(next, methodFilter, activeFilter)}
          emptyMessage="Chưa có loại phí nào phù hợp."
        />
      )}

      <FeeTypeFormModal
        isOpen={modalOpen}
        editingFeeType={editingFeeType}
        onSubmit={handleSubmitFeeType}
        onClose={() => {
          setModalOpen(false);
          setEditingFeeType(null);
        }}
      />
    </div>
  );
}
