import { useCallback, useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { Eye, Pencil, Plus, Search } from 'lucide-react';
import { PageHeader } from '@/components/common/PageHeader';
import { Button } from '@/components/common/Button';
import { ErrorState } from '@/components/common/ErrorState';
import { StatusBadge } from '@/components/common/StatusBadge';
import { DataTable, type TableColumn } from '@/components/tables/DataTable';
import { INPUT_CLASS } from '@/components/forms/FormField';
import { ResidentFormModal, type ResidentFormValues } from '@/pages/residents/ResidentFormModal';
import { residentService } from '@/services/residentService';
import { ApiClientError } from '@/services/apiClient';
import { useAuth } from '@/hooks/useAuth';
import { useToast } from '@/hooks/useToast';
import type { Resident, ResidentStatus } from '@/types/domain';
import { formatDate } from '@/utils/format';

export function ResidentsPage() {
  const { hasAnyRole } = useAuth();
  const { showToast } = useToast();

  const [residents, setResidents] = useState<Resident[]>([]);
  const [keyword, setKeyword] = useState('');
  const [statusFilter, setStatusFilter] = useState<ResidentStatus | ''>('');
  const [page, setPage] = useState(0);
  const [totalPages, setTotalPages] = useState(1);
  const [totalElements, setTotalElements] = useState(0);
  const [isLoading, setIsLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);
  const [modalOpen, setModalOpen] = useState(false);
  const [editingResident, setEditingResident] = useState<Resident | null>(null);

  const canManage = hasAnyRole(['ADMIN', 'MANAGER']);

  const loadResidents = useCallback(
    async (targetPage: number, searchKeyword: string, status: ResidentStatus | '') => {
      setIsLoading(true);
      setError(null);
      try {
        const res = await residentService.list({
          page: targetPage,
          size: 10,
          keyword: searchKeyword.trim() || undefined,
          status: status || undefined,
        });
        setResidents(res.content);
        setPage(res.page);
        setTotalPages(res.totalPages);
        setTotalElements(res.totalElements);
      } catch (err) {
        setError(err instanceof ApiClientError ? err.message : 'Không thể tải danh sách cư dân');
      } finally {
        setIsLoading(false);
      }
    },
    []
  );

  useEffect(() => {
    void loadResidents(0, keyword, statusFilter);
  }, [statusFilter, loadResidents]); // eslint-disable-line react-hooks/exhaustive-deps

  const handleSubmitResident = async (values: ResidentFormValues) => {
    try {
      const payload = {
        fullName: values.fullName,
        phone: values.phone || null,
        email: values.email || null,
        dateOfBirth: values.dateOfBirth || null,
        userId: values.userId ? Number(values.userId) : null,
      };
      if (editingResident) {
        await residentService.update(editingResident.residentId, {
          ...payload,
          status: values.status,
        });
        showToast({ tone: 'success', title: `Đã cập nhật hồ sơ ${values.fullName}` });
      } else {
        await residentService.create(payload);
        showToast({ tone: 'success', title: `Đã tạo hồ sơ cư dân ${values.fullName}` });
      }
      await loadResidents(page, keyword, statusFilter);
    } catch (err) {
      showToast({
        tone: 'error',
        title: editingResident ? 'Cập nhật thất bại' : 'Tạo hồ sơ thất bại',
        description: err instanceof ApiClientError ? err.message : 'Vui lòng kiểm tra lại dữ liệu',
      });
      throw err;
    }
  };

  const columns: TableColumn<Resident>[] = [
    {
      key: 'name',
      header: 'Họ và tên',
      render: (r) => (
        <Link
          to={`/residents/${r.residentId}`}
          className="font-semibold text-primary hover:text-primary-dark hover:underline"
        >
          {r.fullName}
        </Link>
      ),
    },
    { key: 'phone', header: 'Số điện thoại', render: (r) => r.phone ?? '—' },
    { key: 'email', header: 'Email', render: (r) => r.email ?? '—' },
    {
      key: 'account',
      header: 'Tài khoản',
      render: (r) =>
        r.userId ? (
          <StatusBadge label={`User #${r.userId}`} tone="info" />
        ) : (
          <StatusBadge label="Chưa liên kết" tone="neutral" />
        ),
    },
    { key: 'dob', header: 'Ngày sinh', render: (r) => formatDate(r.dateOfBirth) },
    { key: 'status', header: 'Trạng thái', render: (r) => <StatusBadge label={r.status} /> },
    {
      key: 'actions',
      header: 'Thao tác',
      render: (r) => (
        <div className="flex items-center gap-1.5">
          <Link to={`/residents/${r.residentId}`}>
            <Button size="sm" variant="outline">
              <Eye className="h-3.5 w-3.5" />
              Hồ sơ
            </Button>
          </Link>
          {canManage && (
            <Button
              size="sm"
              variant="ghost"
              onClick={() => {
                setEditingResident(r);
                setModalOpen(true);
              }}
            >
              <Pencil className="h-3.5 w-3.5" />
              Sửa
            </Button>
          )}
        </div>
      ),
    },
  ];

  return (
    <div>
      <PageHeader
        title="Quản lý Cư dân"
        description="Hồ sơ nhân khẩu độc lập với tài khoản đăng nhập; xem lịch sử sở hữu và lịch sử cư trú."
        actions={
          canManage && (
            <Button
              onClick={() => {
                setEditingResident(null);
                setModalOpen(true);
              }}
            >
              <Plus className="h-4 w-4" />
              Thêm cư dân
            </Button>
          )
        }
      />

      <form
        onSubmit={(e) => {
          e.preventDefault();
          void loadResidents(0, keyword, statusFilter);
        }}
        className="mb-4 grid grid-cols-1 gap-3 rounded-xl border border-border bg-surface p-4 sm:grid-cols-4"
      >
        <div className="relative sm:col-span-2">
          <Search className="pointer-events-none absolute left-3 top-2.5 h-4 w-4 text-muted" />
          <input
            type="text"
            value={keyword}
            onChange={(e) => setKeyword(e.target.value)}
            placeholder="Tìm theo họ tên, số điện thoại hoặc email..."
            className={`${INPUT_CLASS} pl-9`}
          />
        </div>
        <select
          aria-label="Lọc trạng thái cư dân"
          className={INPUT_CLASS}
          value={statusFilter}
          onChange={(e) => setStatusFilter(e.target.value as ResidentStatus | '')}
        >
          <option value="">Tất cả trạng thái</option>
          <option value="ACTIVE">ACTIVE (Hoạt động)</option>
          <option value="INACTIVE">INACTIVE (Ngừng hoạt động)</option>
        </select>
        <Button type="submit" variant="secondary">
          Tìm kiếm
        </Button>
      </form>

      {error ? (
        <ErrorState message={error} onRetry={() => void loadResidents(page, keyword, statusFilter)} />
      ) : (
        <DataTable
          columns={columns}
          data={residents}
          rowKey={(r) => r.residentId}
          isLoading={isLoading}
          page={page}
          totalPages={totalPages}
          totalElements={totalElements}
          onPageChange={(next) => void loadResidents(next, keyword, statusFilter)}
          emptyMessage="Không tìm thấy hồ sơ cư dân."
        />
      )}

      <ResidentFormModal
        isOpen={modalOpen}
        editingResident={editingResident}
        onSubmit={handleSubmitResident}
        onClose={() => {
          setModalOpen(false);
          setEditingResident(null);
        }}
      />
    </div>
  );
}
