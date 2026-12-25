import { useCallback, useEffect, useState } from 'react';
import { Link, useParams } from 'react-router-dom';
import { ArrowLeft, Calendar, Home, KeyRound, Mail, Pencil, Phone, UserCircle2 } from 'lucide-react';
import { PageHeader } from '@/components/common/PageHeader';
import { Button } from '@/components/common/Button';
import { StatusBadge } from '@/components/common/StatusBadge';
import { LoadingState } from '@/components/common/LoadingState';
import { ErrorState } from '@/components/common/ErrorState';
import { DataTable, type TableColumn } from '@/components/tables/DataTable';
import { ResidentFormModal, type ResidentFormValues } from '@/pages/residents/ResidentFormModal';
import { residentService } from '@/services/residentService';
import { ApiClientError } from '@/services/apiClient';
import { useAuth } from '@/hooks/useAuth';
import { useToast } from '@/hooks/useToast';
import type { ApartmentOwnership, ApartmentResident, RelationType, Resident } from '@/types/domain';
import { formatDate } from '@/utils/format';

const RELATION_LABEL: Record<RelationType, { label: string; tone: 'info' | 'warning' | 'success' }> = {
  OWNER: { label: 'Chủ sở hữu cư trú (OWNER)', tone: 'info' },
  TENANT: { label: 'Người thuê (TENANT)', tone: 'warning' },
  FAMILY_MEMBER: { label: 'Thành viên gia đình', tone: 'success' },
};

export function ResidentDetailPage() {
  const { id } = useParams<{ id: string }>();
  const residentId = Number(id);
  const { hasAnyRole } = useAuth();
  const { showToast } = useToast();

  const [resident, setResident] = useState<Resident | null>(null);
  const [ownerships, setOwnerships] = useState<ApartmentOwnership[]>([]);
  const [residencies, setResidencies] = useState<ApartmentResident[]>([]);
  const [activeTab, setActiveTab] = useState<'ownerships' | 'residencies'>('residencies');
  const [isLoading, setIsLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);
  const [showEditModal, setShowEditModal] = useState(false);

  const canEdit = hasAnyRole(['ADMIN', 'MANAGER']);

  const loadData = useCallback(async () => {
    if (!Number.isFinite(residentId) || residentId <= 0) {
      setError('Mã cư dân không hợp lệ');
      setIsLoading(false);
      return;
    }
    setIsLoading(true);
    setError(null);
    try {
      const [resProfile, resOwn, resStay] = await Promise.all([
        residentService.getById(residentId),
        residentService.listOwnershipHistory(residentId, { page: 0, size: 50 }),
        residentService.listResidencyHistory(residentId, { page: 0, size: 50 }),
      ]);
      setResident(resProfile);
      setOwnerships(resOwn.content);
      setResidencies(resStay.content);
    } catch (err) {
      setError(err instanceof ApiClientError ? err.message : 'Không thể tải thông tin cư dân');
    } finally {
      setIsLoading(false);
    }
  }, [residentId]);

  useEffect(() => {
    void loadData();
  }, [loadData]);

  const handleUpdate = async (values: ResidentFormValues) => {
    try {
      const updated = await residentService.update(residentId, {
        fullName: values.fullName,
        phone: values.phone || null,
        email: values.email || null,
        dateOfBirth: values.dateOfBirth || null,
        userId: values.userId ? Number(values.userId) : null,
        status: values.status,
      });
      setResident(updated);
      showToast({ tone: 'success', title: 'Đã cập nhật hồ sơ cư dân' });
    } catch (err) {
      showToast({
        tone: 'error',
        title: 'Cập nhật thất bại',
        description: err instanceof ApiClientError ? err.message : 'Vui lòng thử lại',
      });
      throw err;
    }
  };

  if (isLoading && !resident) {
    return <LoadingState title="Đang tải hồ sơ cư dân..." />;
  }

  if (error || !resident) {
    return <ErrorState message={error ?? 'Không tìm thấy hồ sơ cư dân'} onRetry={() => void loadData()} />;
  }

  const ownershipColumns: TableColumn<ApartmentOwnership>[] = [
    {
      key: 'apartment',
      header: 'Căn hộ',
      render: (o) => (
        <Link to={`/apartments/${o.apartmentId}`} className="font-semibold text-primary hover:text-primary-dark hover:underline">
          Căn hộ #{o.apartmentId}
        </Link>
      ),
    },
    { key: 'share', header: 'Tỷ lệ sở hữu', render: (o) => `${o.ownershipShare}%` },
    { key: 'from', header: 'Hiệu lực từ', render: (o) => formatDate(o.validFrom) },
    {
      key: 'to',
      header: 'Đến ngày',
      render: (o) => (o.validTo ? formatDate(o.validTo) : 'Hiện tại'),
    },
    {
      key: 'status',
      header: 'Trạng thái',
      render: (o) => (
        <StatusBadge label={o.validTo ? 'LỊCH SỬ' : 'ĐANG SỞ HỮU'} tone={o.validTo ? 'neutral' : 'success'} />
      ),
    },
  ];

  const residencyColumns: TableColumn<ApartmentResident>[] = [
    {
      key: 'apartment',
      header: 'Căn hộ',
      render: (r) => (
        <Link to={`/apartments/${r.apartmentId}`} className="font-semibold text-primary hover:text-primary-dark hover:underline">
          Căn hộ #{r.apartmentId}
        </Link>
      ),
    },
    {
      key: 'relation',
      header: 'Vai trò cư trú',
      render: (r) => {
        const cfg = RELATION_LABEL[r.relationType];
        return <StatusBadge label={cfg.label} tone={cfg.tone} />;
      },
    },
    {
      key: 'contract',
      header: 'Hợp đồng',
      render: (r) => (r.contractId ? `#${r.contractId}` : '—'),
    },
    { key: 'moveIn', header: 'Ngày bắt đầu', render: (r) => formatDate(r.moveInDate) },
    {
      key: 'moveOut',
      header: 'Ngày kết thúc',
      render: (r) => (r.moveOutDate ? formatDate(r.moveOutDate) : 'Đang sinh sống'),
    },
    { key: 'status', header: 'Trạng thái', render: (r) => <StatusBadge label={r.residentStatus} /> },
  ];

  return (
    <div className="space-y-6">
      <PageHeader
        title={resident.fullName}
        description={`Hồ sơ cư dân #${resident.residentId} — theo dõi thông tin cá nhân, lịch sử sở hữu và lịch sử cư trú.`}
        actions={
          <>
            <Link to="/residents">
              <Button variant="outline" size="sm">
                <ArrowLeft className="h-4 w-4" />
                Danh sách cư dân
              </Button>
            </Link>
            {canEdit && (
              <Button size="sm" onClick={() => setShowEditModal(true)}>
                <Pencil className="h-4 w-4" />
                Chỉnh sửa hồ sơ
              </Button>
            )}
          </>
        }
      />

      <section className="rounded-xl border border-border bg-surface p-6 shadow-xs">
        <div className="mb-4 flex items-center gap-3 border-b border-border pb-4">
          <div className="flex h-12 w-12 items-center justify-center rounded-full bg-primary-light text-primary">
            <UserCircle2 className="h-7 w-7" />
          </div>
          <div>
            <div className="flex items-center gap-2">
              <h2 className="text-lg font-bold text-heading">{resident.fullName}</h2>
              <StatusBadge label={resident.status} />
            </div>
            <p className="text-xs text-muted">
              {resident.userId
                ? `Đã liên kết tài khoản đăng nhập User #${resident.userId}`
                : 'Không có tài khoản đăng nhập (hợp lệ cho người thuê / thành viên gia đình)'}
            </p>
          </div>
        </div>

        <dl className="grid grid-cols-1 gap-4 sm:grid-cols-2 lg:grid-cols-4">
          <div className="rounded-lg bg-surface-muted p-4">
            <dt className="flex items-center gap-1.5 text-xs text-muted">
              <Phone className="h-3.5 w-3.5" />
              Số điện thoại
            </dt>
            <dd className="mt-1 text-sm font-semibold text-heading">{resident.phone ?? '—'}</dd>
          </div>
          <div className="rounded-lg bg-surface-muted p-4">
            <dt className="flex items-center gap-1.5 text-xs text-muted">
              <Mail className="h-3.5 w-3.5" />
              Email
            </dt>
            <dd className="mt-1 text-sm font-semibold text-heading">{resident.email ?? '—'}</dd>
          </div>
          <div className="rounded-lg bg-surface-muted p-4">
            <dt className="flex items-center gap-1.5 text-xs text-muted">
              <Calendar className="h-3.5 w-3.5" />
              Ngày sinh
            </dt>
            <dd className="mt-1 text-sm font-semibold text-heading">
              {formatDate(resident.dateOfBirth)}
            </dd>
          </div>
          <div className="rounded-lg bg-surface-muted p-4">
            <dt className="flex items-center gap-1.5 text-xs text-muted">
              <KeyRound className="h-3.5 w-3.5" />
              Tài khoản liên kết
            </dt>
            <dd className="mt-1 text-sm font-semibold text-heading">
              {resident.userId ? `User #${resident.userId}` : 'Không liên kết'}
            </dd>
          </div>
        </dl>
      </section>

      <section className="space-y-4">
        <div className="flex flex-wrap gap-2 border-b border-border pb-2">
          <button
            type="button"
            onClick={() => setActiveTab('residencies')}
            className={`inline-flex items-center gap-2 rounded-lg px-4 py-2 text-sm font-medium transition-colors ${
              activeTab === 'residencies'
                ? 'bg-primary-light text-primary'
                : 'text-body hover:bg-surface-muted'
            }`}
          >
            <Home className="h-4 w-4" />
            Lịch sử cư trú ({residencies.length})
          </button>
          <button
            type="button"
            onClick={() => setActiveTab('ownerships')}
            className={`inline-flex items-center gap-2 rounded-lg px-4 py-2 text-sm font-medium transition-colors ${
              activeTab === 'ownerships'
                ? 'bg-primary-light text-primary'
                : 'text-body hover:bg-surface-muted'
            }`}
          >
            <KeyRound className="h-4 w-4" />
            Lịch sử sở hữu căn hộ ({ownerships.length})
          </button>
        </div>

        {activeTab === 'residencies' ? (
          <DataTable
            columns={residencyColumns}
            data={residencies}
            rowKey={(r) => r.apartmentResidentId}
            emptyMessage="Cư dân này chưa có bản ghi lịch sử cư trú nào."
          />
        ) : (
          <DataTable
            columns={ownershipColumns}
            data={ownerships}
            rowKey={(o) => o.ownershipId}
            emptyMessage="Cư dân này chưa có bản ghi lịch sử sở hữu căn hộ nào."
          />
        )}
      </section>

      <ResidentFormModal
        isOpen={showEditModal}
        editingResident={resident}
        onSubmit={handleUpdate}
        onClose={() => setShowEditModal(false)}
      />
    </div>
  );
}
