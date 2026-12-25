import { useCallback, useEffect, useMemo, useState } from 'react';
import { Link, useParams } from 'react-router-dom';
import {
  ArrowLeft,
  BedDouble,
  Building2,
  FileSignature,
  Home,
  KeyRound,
  Layers,
  LogOut,
  Pencil,
  Plus,
  Ruler,
  Users,
} from 'lucide-react';
import { ContextualBanner } from '@/components/common/ContextualBanner';
import { Button } from '@/components/common/Button';
import { StatusBadge } from '@/components/common/StatusBadge';
import { LoadingState } from '@/components/common/LoadingState';
import { ErrorState } from '@/components/common/ErrorState';
import { ConfirmDialog } from '@/components/common/ConfirmDialog';
import { DataTable, type TableColumn } from '@/components/tables/DataTable';
import { INPUT_CLASS } from '@/components/forms/FormField';
import { ApartmentFormModal, type ApartmentFormValues } from '@/pages/apartments/ApartmentFormModal';
import { OwnershipFormModal, type OwnershipFormValues } from '@/pages/apartments/OwnershipFormModal';
import {
  ApartmentResidentFormModal,
  type ApartmentResidentFormValues,
} from '@/pages/apartments/ApartmentResidentFormModal';
import { apartmentService } from '@/services/apartmentService';
import { contractService } from '@/services/contractService';
import { ApiClientError } from '@/services/apiClient';
import { useAuth } from '@/hooks/useAuth';
import { useToast } from '@/hooks/useToast';
import type {
  Apartment,
  ApartmentOwnership,
  ApartmentResident,
  ApartmentStatus,
  Contract,
  RelationType,
  ResidencyStatus,
} from '@/types/domain';
import { formatCurrency, formatDate } from '@/utils/format';

const RELATION_DISPLAY: Record<RelationType, { label: string; tone: 'info' | 'warning' | 'success' }> = {
  OWNER: { label: 'Chủ sở hữu (OWNER)', tone: 'info' },
  TENANT: { label: 'Người thuê (TENANT)', tone: 'warning' },
  FAMILY_MEMBER: { label: 'Thành viên GĐ (FAMILY)', tone: 'success' },
};

export function ApartmentDetailPage() {
  const { id } = useParams<{ id: string }>();
  const apartmentId = Number(id);
  const { hasAnyRole } = useAuth();
  const { showToast } = useToast();

  const [apartment, setApartment] = useState<Apartment | null>(null);
  const [ownerships, setOwnerships] = useState<ApartmentOwnership[]>([]);
  const [residents, setResidents] = useState<ApartmentResident[]>([]);
  const [contracts, setContracts] = useState<Contract[]>([]);
  const [activeTab, setActiveTab] = useState<'residents' | 'ownerships' | 'contracts'>('residents');
  const [relationFilter, setRelationFilter] = useState<RelationType | ''>('');
  const [residencyStatusFilter, setResidencyStatusFilter] = useState<ResidencyStatus | ''>('');
  const [isLoading, setIsLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);

  const [showEditModal, setShowEditModal] = useState(false);
  const [showOwnershipModal, setShowOwnershipModal] = useState(false);
  const [showResidentModal, setShowResidentModal] = useState(false);
  const [pendingStatus, setPendingStatus] = useState<ApartmentStatus | null>(null);
  const [isUpdatingStatus, setIsUpdatingStatus] = useState(false);
  const [moveOutTarget, setMoveOutTarget] = useState<ApartmentResident | null>(null);
  const [isMovingOut, setIsMovingOut] = useState(false);

  const canEdit = hasAnyRole(['ADMIN', 'MANAGER']);

  const loadAll = useCallback(async () => {
    if (!Number.isFinite(apartmentId) || apartmentId <= 0) {
      setError('Mã căn hộ không hợp lệ');
      setIsLoading(false);
      return;
    }
    setIsLoading(true);
    setError(null);
    try {
      const [aptData, ownPage, resPage, contractPage] = await Promise.all([
        apartmentService.getById(apartmentId),
        apartmentService.listOwnerships(apartmentId, { page: 0, size: 50 }),
        apartmentService.listResidents(apartmentId, { page: 0, size: 50 }),
        contractService.list({ apartmentId, page: 0, size: 50 }),
      ]);
      setApartment(aptData);
      setOwnerships(ownPage.content);
      setResidents(resPage.content);
      setContracts(contractPage.content);
    } catch (err) {
      setError(err instanceof ApiClientError ? err.message : 'Không thể tải thông tin căn hộ');
    } finally {
      setIsLoading(false);
    }
  }, [apartmentId]);

  useEffect(() => {
    void loadAll();
  }, [loadAll]);

  const activeOwnershipTotal = useMemo(
    () =>
      ownerships
        .filter((o) => o.validTo === null)
        .reduce((sum, o) => sum + Number(o.ownershipShare), 0),
    [ownerships]
  );

  const filteredResidents = useMemo(
    () =>
      residents.filter((r) => {
        const matchRelation = !relationFilter || r.relationType === relationFilter;
        const matchStatus = !residencyStatusFilter || r.residentStatus === residencyStatusFilter;
        return matchRelation && matchStatus;
      }),
    [residents, relationFilter, residencyStatusFilter]
  );

  const handleUpdateApartment = async (values: ApartmentFormValues) => {
    try {
      const updated = await apartmentService.update(apartmentId, values);
      setApartment(updated);
      showToast({ tone: 'success', title: `Đã cập nhật căn hộ ${updated.apartmentCode}` });
    } catch (err) {
      showToast({
        tone: 'error',
        title: 'Cập nhật căn hộ thất bại',
        description: err instanceof ApiClientError ? err.message : 'Vui lòng thử lại',
      });
      throw err;
    }
  };

  const handleConfirmStatusChange = async () => {
    if (!pendingStatus) {
      return;
    }
    setIsUpdatingStatus(true);
    try {
      const updated = await apartmentService.updateStatus(apartmentId, pendingStatus);
      setApartment(updated);
      setPendingStatus(null);
      showToast({ tone: 'success', title: `Đã chuyển trạng thái căn hộ sang ${updated.status}` });
    } catch (err) {
      showToast({
        tone: 'error',
        title: 'Không thể đổi trạng thái căn hộ',
        description: err instanceof ApiClientError ? err.message : 'Vui lòng thử lại',
      });
    } finally {
      setIsUpdatingStatus(false);
    }
  };

  const handleAddOwnership = async (values: OwnershipFormValues) => {
    try {
      await apartmentService.createOwnership(apartmentId, {
        residentId: values.residentId,
        ownershipShare: values.ownershipShare,
        validFrom: values.validFrom,
        validTo: values.validTo || null,
      });
      showToast({ tone: 'success', title: 'Đã ghi nhận chủ sở hữu căn hộ' });
      await loadAll();
    } catch (err) {
      showToast({
        tone: 'error',
        title: 'Ghi nhận sở hữu thất bại',
        description: err instanceof ApiClientError ? err.message : 'Vui lòng kiểm tra tỷ lệ & thời gian',
      });
      throw err;
    }
  };

  const handleAddResident = async (values: ApartmentResidentFormValues) => {
    try {
      await apartmentService.addResident(apartmentId, {
        residentId: values.residentId,
        contractId: values.contractId ? Number(values.contractId) : null,
        relationType: values.relationType,
        moveInDate: values.moveInDate,
        moveOutDate: values.residentStatus === 'MOVED_OUT' ? values.moveOutDate || null : null,
        residentStatus: values.residentStatus,
      });
      showToast({ tone: 'success', title: 'Đã ghi nhận cư dân cư trú tại căn hộ' });
      await loadAll();
    } catch (err) {
      showToast({
        tone: 'error',
        title: 'Ghi nhận cư trú thất bại',
        description: err instanceof ApiClientError ? err.message : 'Vui lòng kiểm tra thông tin cư trú',
      });
      throw err;
    }
  };

  const handleConfirmMoveOut = async () => {
    if (!moveOutTarget) {
      return;
    }
    setIsMovingOut(true);
    try {
      const today = new Date().toISOString().slice(0, 10);
      const effectiveMoveOut = today >= moveOutTarget.moveInDate ? today : moveOutTarget.moveInDate;
      await apartmentService.moveOutResident(
        apartmentId,
        moveOutTarget.apartmentResidentId,
        effectiveMoveOut
      );
      setMoveOutTarget(null);
      showToast({
        tone: 'success',
        title: 'Đã ghi nhận chuyển đi (giữ nguyên lịch sử cư trú)',
      });
      await loadAll();
    } catch (err) {
      showToast({
        tone: 'error',
        title: 'Ghi nhận chuyển đi thất bại',
        description: err instanceof ApiClientError ? err.message : 'Vui lòng thử lại',
      });
    } finally {
      setIsMovingOut(false);
    }
  };

  if (isLoading && !apartment) {
    return <LoadingState title="Đang tải chi tiết căn hộ..." />;
  }

  if (error || !apartment) {
    return <ErrorState message={error ?? 'Không tìm thấy căn hộ'} onRetry={() => void loadAll()} />;
  }

  const residentColumns: TableColumn<ApartmentResident>[] = [
    {
      key: 'resident',
      header: 'Cư dân',
      render: (r) => (
        <Link to={`/residents/${r.residentId}`} className="font-semibold text-primary hover:text-primary-dark hover:underline">
          {r.residentFullName} (#{r.residentId})
        </Link>
      ),
    },
    {
      key: 'relation',
      header: 'Phân loại',
      render: (r) => {
        const cfg = RELATION_DISPLAY[r.relationType];
        return <StatusBadge label={cfg.label} tone={cfg.tone} />;
      },
    },
    { key: 'contract', header: 'Hợp đồng', render: (r) => (r.contractId ? `#${r.contractId}` : '—') },
    { key: 'moveIn', header: 'Bắt đầu', render: (r) => formatDate(r.moveInDate) },
    {
      key: 'moveOut',
      header: 'Kết thúc',
      render: (r) => (r.moveOutDate ? formatDate(r.moveOutDate) : 'Đang sinh sống'),
    },
    { key: 'status', header: 'Trạng thái', render: (r) => <StatusBadge label={r.residentStatus} /> },
    {
      key: 'actions',
      header: 'Thao tác',
      render: (r) =>
        canEdit && r.residentStatus === 'ACTIVE' ? (
          <Button size="sm" variant="outline" onClick={() => setMoveOutTarget(r)}>
            <LogOut className="h-3.5 w-3.5" />
            Chuyển đi
          </Button>
        ) : (
          <span className="text-xs text-muted">—</span>
        ),
    },
  ];

  const ownershipColumns: TableColumn<ApartmentOwnership>[] = [
    {
      key: 'resident',
      header: 'Chủ sở hữu',
      render: (o) => (
        <Link to={`/residents/${o.residentId}`} className="font-semibold text-primary hover:text-primary-dark hover:underline">
          Cư dân #{o.residentId}
        </Link>
      ),
    },
    {
      key: 'share',
      header: 'Tỷ lệ sở hữu',
      render: (o) => <span className="font-semibold text-heading">{o.ownershipShare}%</span>,
    },
    { key: 'from', header: 'Từ ngày', render: (o) => formatDate(o.validFrom) },
    { key: 'to', header: 'Đến ngày', render: (o) => (o.validTo ? formatDate(o.validTo) : 'Hiện tại') },
    {
      key: 'status',
      header: 'Trạng thái',
      render: (o) => (
        <StatusBadge label={o.validTo ? 'LỊCH SỬ' : 'ĐANG SỞ HỮU'} tone={o.validTo ? 'neutral' : 'success'} />
      ),
    },
  ];

  const contractColumns: TableColumn<Contract>[] = [
    {
      key: 'number',
      header: 'Số hợp đồng',
      render: (c) => <span className="font-semibold text-heading">{c.contractNumber}</span>,
    },
    {
      key: 'parties',
      header: 'Bên cho thuê / Thuê',
      render: (c) => `#${c.lessorResidentId} → #${c.tenantResidentId}`,
    },
    {
      key: 'period',
      header: 'Thời hạn',
      render: (c) => `${formatDate(c.startDate)} → ${formatDate(c.endDate)}`,
    },
    { key: 'rent', header: 'Giá thuê/tháng', render: (c) => formatCurrency(c.monthlyRent) },
    { key: 'status', header: 'Trạng thái', render: (c) => <StatusBadge label={c.contractStatus} /> },
  ];

  return (
    <div className="space-y-6">
      <ContextualBanner
        imageSrc="/images/apartment-interior-banner.jpg"
        eyebrow="Chi tiết căn hộ"
        title={`Căn hộ ${apartment.apartmentCode}`}
        description={`Tách biệt quyền sở hữu pháp lý (${activeOwnershipTotal}% đã ghi nhận) và cư trú thực tế (${residents.filter((r) => r.residentStatus === 'ACTIVE').length} người đang ở).`}
        actions={
          <>
            <Link to="/apartments">
              <Button variant="secondary" size="sm">
                <ArrowLeft className="h-4 w-4" />
                Danh sách căn hộ
              </Button>
            </Link>
            {canEdit && (
              <Button variant="accent" size="sm" onClick={() => setShowEditModal(true)}>
                <Pencil className="h-4 w-4" />
                Chỉnh sửa
              </Button>
            )}
          </>
        }
      />

      <section className="rounded-xl border border-border bg-surface p-6 shadow-xs">
        <div className="mb-5 flex flex-wrap items-center justify-between gap-3 border-b border-border pb-4">
          <div className="flex items-center gap-3">
            <div className="flex h-12 w-12 items-center justify-center rounded-xl bg-primary-light text-primary">
              <Home className="h-6 w-6" />
            </div>
            <div>
              <div className="flex items-center gap-2">
                <h2 className="text-lg font-bold text-heading">{apartment.apartmentCode}</h2>
                <StatusBadge label={apartment.status} />
              </div>
              <p className="text-xs text-muted">Ngày tạo: {formatDate(apartment.createdAt)}</p>
            </div>
          </div>

          {canEdit && (
            <div className="flex items-center gap-2">
              <span className="text-xs font-medium text-muted">Đổi trạng thái:</span>
              <select
                aria-label="Đổi trạng thái căn hộ"
                className={`${INPUT_CLASS} w-auto`}
                value={apartment.status}
                onChange={(e) => {
                  const next = e.target.value as ApartmentStatus;
                  if (next !== apartment.status) {
                    setPendingStatus(next);
                  }
                }}
              >
                <option value="VACANT">VACANT (Trống)</option>
                <option value="OCCUPIED">OCCUPIED (Đang ở)</option>
                <option value="MAINTENANCE">MAINTENANCE (Bảo trì)</option>
                <option value="INACTIVE">INACTIVE (Ngừng sử dụng)</option>
              </select>
            </div>
          )}
        </div>

        <dl className="grid grid-cols-1 gap-4 sm:grid-cols-2 lg:grid-cols-4">
          <div className="rounded-lg bg-surface-muted p-4">
            <dt className="flex items-center gap-1.5 text-xs text-muted">
              <Building2 className="h-3.5 w-3.5" />
              Tòa nhà
            </dt>
            <dd className="mt-1 text-sm font-semibold text-primary">
              <Link to={`/buildings/${apartment.buildingId}`} className="hover:underline">
                Tòa nhà #{apartment.buildingId}
              </Link>
            </dd>
          </div>
          <div className="rounded-lg bg-surface-muted p-4">
            <dt className="flex items-center gap-1.5 text-xs text-muted">
              <Layers className="h-3.5 w-3.5" />
              Số tầng
            </dt>
            <dd className="mt-1 text-sm font-semibold text-heading">Tầng {apartment.floorNumber}</dd>
          </div>
          <div className="rounded-lg bg-surface-muted p-4">
            <dt className="flex items-center gap-1.5 text-xs text-muted">
              <Ruler className="h-3.5 w-3.5" />
              Diện tích
            </dt>
            <dd className="mt-1 text-sm font-semibold text-heading">{apartment.areaM2} m²</dd>
          </div>
          <div className="rounded-lg bg-surface-muted p-4">
            <dt className="flex items-center gap-1.5 text-xs text-muted">
              <BedDouble className="h-3.5 w-3.5" />
              Phòng ngủ
            </dt>
            <dd className="mt-1 text-sm font-semibold text-heading">{apartment.bedroomCount} PN</dd>
          </div>
        </dl>
      </section>

      <section className="space-y-4">
        <div className="flex flex-wrap items-center justify-between gap-3 border-b border-border pb-2">
          <div className="flex flex-wrap gap-2">
            <button
              type="button"
              onClick={() => setActiveTab('residents')}
              className={`inline-flex items-center gap-2 rounded-lg px-4 py-2 text-sm font-medium transition-colors ${
                activeTab === 'residents'
                  ? 'bg-primary-light text-primary'
                  : 'text-body hover:bg-surface-muted'
              }`}
            >
              <Users className="h-4 w-4" />
              Cư dân & Lịch sử cư trú ({residents.length})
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
              Chủ sở hữu & Lịch sử ({ownerships.length})
            </button>
            <button
              type="button"
              onClick={() => setActiveTab('contracts')}
              className={`inline-flex items-center gap-2 rounded-lg px-4 py-2 text-sm font-medium transition-colors ${
                activeTab === 'contracts'
                  ? 'bg-primary-light text-primary'
                  : 'text-body hover:bg-surface-muted'
              }`}
            >
              <FileSignature className="h-4 w-4" />
              Hợp đồng thuê ({contracts.length})
            </button>
          </div>

          {canEdit && activeTab === 'residents' && (
            <Button size="sm" onClick={() => setShowResidentModal(true)}>
              <Plus className="h-4 w-4" />
              Ghi nhận cư dân
            </Button>
          )}
          {canEdit && activeTab === 'ownerships' && (
            <Button size="sm" onClick={() => setShowOwnershipModal(true)}>
              <Plus className="h-4 w-4" />
              Ghi nhận chủ sở hữu
            </Button>
          )}
          {activeTab === 'contracts' && (
            <Link to="/contracts">
              <Button size="sm" variant="outline">
                Quản lý hợp đồng
              </Button>
            </Link>
          )}
        </div>

        {activeTab === 'residents' && (
          <>
            <div className="flex flex-wrap gap-3">
              <select
                aria-label="Lọc vai trò cư trú"
                className={`${INPUT_CLASS} w-auto`}
                value={relationFilter}
                onChange={(e) => setRelationFilter(e.target.value as RelationType | '')}
              >
                <option value="">Tất cả vai trò</option>
                <option value="OWNER">Chủ sở hữu cư trú (OWNER)</option>
                <option value="TENANT">Người thuê (TENANT)</option>
                <option value="FAMILY_MEMBER">Thành viên gia đình (FAMILY_MEMBER)</option>
              </select>

              <select
                aria-label="Lọc trạng thái cư trú"
                className={`${INPUT_CLASS} w-auto`}
                value={residencyStatusFilter}
                onChange={(e) => setResidencyStatusFilter(e.target.value as ResidencyStatus | '')}
              >
                <option value="">Cả đang sống & lịch sử</option>
                <option value="ACTIVE">Đang sinh sống (ACTIVE)</option>
                <option value="MOVED_OUT">Đã chuyển đi (MOVED_OUT)</option>
              </select>
            </div>
            <DataTable
              columns={residentColumns}
              data={filteredResidents}
              rowKey={(r) => r.apartmentResidentId}
              emptyMessage="Chưa có dữ liệu cư trú cho căn hộ này."
            />
          </>
        )}

        {activeTab === 'ownerships' && (
          <DataTable
            columns={ownershipColumns}
            data={ownerships}
            rowKey={(o) => o.ownershipId}
            emptyMessage="Chưa có bản ghi chủ sở hữu cho căn hộ này."
          />
        )}

        {activeTab === 'contracts' && (
          <DataTable
            columns={contractColumns}
            data={contracts}
            rowKey={(c) => c.contractId}
            emptyMessage="Chưa có hợp đồng thuê nào cho căn hộ này."
          />
        )}
      </section>

      <ApartmentFormModal
        isOpen={showEditModal}
        editingApartment={apartment}
        onSubmit={handleUpdateApartment}
        onClose={() => setShowEditModal(false)}
      />

      <OwnershipFormModal
        isOpen={showOwnershipModal}
        apartmentCode={apartment.apartmentCode}
        currentActiveShareTotal={activeOwnershipTotal}
        onSubmit={handleAddOwnership}
        onClose={() => setShowOwnershipModal(false)}
      />

      <ApartmentResidentFormModal
        isOpen={showResidentModal}
        apartmentCode={apartment.apartmentCode}
        onSubmit={handleAddResident}
        onClose={() => setShowResidentModal(false)}
      />

      <ConfirmDialog
        isOpen={pendingStatus !== null}
        title="Xác nhận đổi trạng thái căn hộ"
        description={`Chuyển trạng thái căn hộ ${apartment.apartmentCode} từ ${apartment.status} sang ${pendingStatus ?? ''}?`}
        confirmLabel="Xác nhận đổi"
        variant="danger"
        isLoading={isUpdatingStatus}
        onConfirm={() => void handleConfirmStatusChange()}
        onCancel={() => setPendingStatus(null)}
      />

      <ConfirmDialog
        isOpen={moveOutTarget !== null}
        title="Xác nhận chuyển đi"
        description={`Ghi nhận cư dân ${moveOutTarget?.residentFullName ?? ''} chuyển đi khỏi căn hộ ${apartment.apartmentCode}? Bản ghi lịch sử cư trú sẽ được giữ lại.`}
        confirmLabel="Xác nhận chuyển đi"
        variant="danger"
        isLoading={isMovingOut}
        onConfirm={() => void handleConfirmMoveOut()}
        onCancel={() => setMoveOutTarget(null)}
      />
    </div>
  );
}
