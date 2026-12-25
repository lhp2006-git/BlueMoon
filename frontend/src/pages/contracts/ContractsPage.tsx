import { useCallback, useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { Pencil, Plus } from 'lucide-react';
import { ContextualBanner } from '@/components/common/ContextualBanner';
import { Button } from '@/components/common/Button';
import { ErrorState } from '@/components/common/ErrorState';
import { StatusBadge } from '@/components/common/StatusBadge';
import { DataTable, type TableColumn } from '@/components/tables/DataTable';
import { INPUT_CLASS } from '@/components/forms/FormField';
import { ContractFormModal, type ContractFormValues } from '@/pages/contracts/ContractFormModal';
import { contractService } from '@/services/contractService';
import { ApiClientError } from '@/services/apiClient';
import { useAuth } from '@/hooks/useAuth';
import { useToast } from '@/hooks/useToast';
import type { Contract, ContractStatus } from '@/types/domain';
import { formatCurrency, formatDate } from '@/utils/format';

export function ContractsPage() {
  const { hasAnyRole } = useAuth();
  const { showToast } = useToast();

  const [contracts, setContracts] = useState<Contract[]>([]);
  const [statusFilter, setStatusFilter] = useState<ContractStatus | ''>('');
  const [apartmentFilter, setApartmentFilter] = useState('');
  const [page, setPage] = useState(0);
  const [totalPages, setTotalPages] = useState(1);
  const [totalElements, setTotalElements] = useState(0);
  const [isLoading, setIsLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);
  const [modalOpen, setModalOpen] = useState(false);
  const [editingContract, setEditingContract] = useState<Contract | null>(null);

  const canManage = hasAnyRole(['ADMIN', 'MANAGER']);

  const loadContracts = useCallback(
    async (targetPage: number, status: ContractStatus | '', aptIdStr: string) => {
      setIsLoading(true);
      setError(null);
      try {
        const parsedAptId = aptIdStr.trim() ? Number(aptIdStr) : undefined;
        const res = await contractService.list({
          page: targetPage,
          size: 10,
          status: status || undefined,
          apartmentId: parsedAptId && parsedAptId > 0 ? parsedAptId : undefined,
        });
        setContracts(res.content);
        setPage(res.page);
        setTotalPages(res.totalPages);
        setTotalElements(res.totalElements);
      } catch (err) {
        setError(err instanceof ApiClientError ? err.message : 'Không thể tải danh sách hợp đồng');
      } finally {
        setIsLoading(false);
      }
    },
    []
  );

  useEffect(() => {
    void loadContracts(0, statusFilter, apartmentFilter);
  }, [statusFilter, loadContracts]); // eslint-disable-line react-hooks/exhaustive-deps

  const handleSubmitContract = async (values: ContractFormValues) => {
    try {
      if (editingContract) {
        await contractService.update(editingContract.contractId, {
          startDate: values.startDate,
          endDate: values.endDate,
          monthlyRent: values.monthlyRent,
          depositAmount: values.depositAmount,
          contractStatus: values.contractStatus,
          notes: values.notes || null,
        });
        showToast({ tone: 'success', title: `Đã cập nhật hợp đồng ${editingContract.contractNumber}` });
      } else {
        await contractService.create({
          apartmentId: values.apartmentId,
          lessorResidentId: values.lessorResidentId,
          tenantResidentId: values.tenantResidentId,
          contractNumber: values.contractNumber,
          startDate: values.startDate,
          endDate: values.endDate,
          monthlyRent: values.monthlyRent,
          depositAmount: values.depositAmount,
          contractStatus: values.contractStatus,
          notes: values.notes || null,
        });
        showToast({ tone: 'success', title: `Đã tạo hợp đồng ${values.contractNumber}` });
      }
      await loadContracts(page, statusFilter, apartmentFilter);
    } catch (err) {
      showToast({
        tone: 'error',
        title: editingContract ? 'Cập nhật hợp đồng thất bại' : 'Tạo hợp đồng thất bại',
        description: err instanceof ApiClientError ? err.message : 'Vui lòng kiểm tra lại dữ liệu',
      });
      throw err;
    }
  };

  const columns: TableColumn<Contract>[] = [
    {
      key: 'number',
      header: 'Số hợp đồng',
      render: (c) => <span className="font-semibold text-heading">{c.contractNumber}</span>,
    },
    {
      key: 'apartment',
      header: 'Căn hộ',
      render: (c) => (
        <Link to={`/apartments/${c.apartmentId}`} className="font-medium text-primary hover:text-primary-dark hover:underline">
          Căn hộ #{c.apartmentId}
        </Link>
      ),
    },
    {
      key: 'parties',
      header: 'Cho thuê → Thuê',
      render: (c) => (
        <span className="text-xs">
          <Link to={`/residents/${c.lessorResidentId}`} className="text-primary hover:underline">
            #{c.lessorResidentId}
          </Link>
          {' → '}
          <Link to={`/residents/${c.tenantResidentId}`} className="text-primary hover:underline">
            #{c.tenantResidentId}
          </Link>
        </span>
      ),
    },
    {
      key: 'period',
      header: 'Thời hạn',
      render: (c) => `${formatDate(c.startDate)} → ${formatDate(c.endDate)}`,
    },
    { key: 'rent', header: 'Tiền thuê/tháng', render: (c) => formatCurrency(c.monthlyRent) },
    {
      key: 'status',
      header: 'Trạng thái',
      render: (c) => <StatusBadge label={c.contractStatus} />,
    },
    {
      key: 'actions',
      header: 'Thao tác',
      render: (c) =>
        canManage ? (
          <Button
            size="sm"
            variant="ghost"
            onClick={() => {
              setEditingContract(c);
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
      <ContextualBanner
        imageSrc="/images/property-handover-banner.jpg"
        eyebrow="Hồ sơ & Pháp lý"
        title="Quản lý Hợp đồng Thuê"
        description="Tạo mới, cập nhật và lưu giữ trọn vẹn lịch sử hợp đồng thuê căn hộ."
        actions={
          canManage && (
            <Button
              variant="accent"
              onClick={() => {
                setEditingContract(null);
                setModalOpen(true);
              }}
            >
              <Plus className="h-4 w-4" />
              Tạo hợp đồng
            </Button>
          )
        }
      />

      <form
        onSubmit={(e) => {
          e.preventDefault();
          void loadContracts(0, statusFilter, apartmentFilter);
        }}
        className="mb-4 grid grid-cols-1 gap-3 rounded-xl border border-border bg-surface p-4 sm:grid-cols-3"
      >
        <input
          type="number"
          min={1}
          value={apartmentFilter}
          onChange={(e) => setApartmentFilter(e.target.value)}
          placeholder="Lọc theo mã căn hộ..."
          className={INPUT_CLASS}
        />

        <select
          aria-label="Lọc trạng thái hợp đồng"
          className={INPUT_CLASS}
          value={statusFilter}
          onChange={(e) => setStatusFilter(e.target.value as ContractStatus | '')}
        >
          <option value="">Tất cả trạng thái</option>
          <option value="ACTIVE">ACTIVE (Đang hiệu lực)</option>
          <option value="DRAFT">DRAFT (Nháp)</option>
          <option value="EXPIRED">EXPIRED (Hết hạn)</option>
          <option value="TERMINATED">TERMINATED (Đã chấm dứt)</option>
        </select>

        <Button type="submit" variant="secondary">
          Lọc hợp đồng
        </Button>
      </form>

      {error ? (
        <ErrorState message={error} onRetry={() => void loadContracts(page, statusFilter, apartmentFilter)} />
      ) : (
        <DataTable
          columns={columns}
          data={contracts}
          rowKey={(c) => c.contractId}
          isLoading={isLoading}
          page={page}
          totalPages={totalPages}
          totalElements={totalElements}
          onPageChange={(next) => void loadContracts(next, statusFilter, apartmentFilter)}
          emptyMessage="Chưa có hợp đồng thuê nào."
        />
      )}

      <ContractFormModal
        isOpen={modalOpen}
        editingContract={editingContract}
        onSubmit={handleSubmitContract}
        onClose={() => {
          setModalOpen(false);
          setEditingContract(null);
        }}
      />
    </div>
  );
}
