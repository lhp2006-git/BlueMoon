import { useCallback, useEffect, useState, type FormEvent } from 'react';
import { PageHeader } from '@/components/common/PageHeader';
import { Button } from '@/components/common/Button';
import { DataTable, type TableColumn } from '@/components/tables/DataTable';
import { INPUT_CLASS } from '@/components/forms/FormField';
import { useAuth } from '@/hooks/useAuth';
import { useToast } from '@/hooks/useToast';
import { apartmentService } from '@/services/apartmentService';
import { ApiClientError } from '@/services/apiClient';
import { parcelService, PARCEL_STATUSES, PARCEL_REASONS, type Parcel, type ParcelStatus, type ParcelReason } from '@/services/parcelService';
import type { Apartment } from '@/types/domain';
import { formatDateTime } from '@/utils/format';

const labels: Record<ParcelStatus, string> = {
  RECEIVED: 'Đã tiếp nhận', READY_FOR_PICKUP: 'Chờ nhận', HANDED_OVER: 'Đã bàn giao',
  RETURNED: 'Đã trả lại', EXCEPTION: 'Ngoại lệ',
};
const reasons: Record<ParcelReason, string> = {
  DAMAGED: 'Hư hỏng', UNCLAIMED: 'Không có người nhận', WRONG_ADDRESS: 'Sai địa chỉ', OTHER: 'Lý do khác',
};
const transitions: Record<ParcelStatus, ParcelStatus[]> = {
  RECEIVED: ['READY_FOR_PICKUP', 'RETURNED', 'EXCEPTION'],
  READY_FOR_PICKUP: ['HANDED_OVER', 'RETURNED', 'EXCEPTION'],
  EXCEPTION: ['READY_FOR_PICKUP', 'RETURNED'],
  HANDED_OVER: [], RETURNED: [],
};
const message = (e: unknown) => e instanceof ApiClientError ? e.message : 'Không thể thực hiện yêu cầu. Vui lòng thử lại.';

export function ParcelsPage({ myOnly = false }: { myOnly?: boolean }) {
  const { user, hasAnyRole } = useAuth();
  const { showToast } = useToast();
  const buildings = (user?.buildingRoles ?? []).filter(b =>
    (b.roleCode === 'MANAGER' || b.roleCode === 'ACCOUNTANT') && hasAnyRole([b.roleCode]));
  const canWrite = (buildingId: number) => !myOnly && buildings.some(b => b.buildingId === buildingId);
  const [rows, setRows] = useState<Parcel[]>([]);
  const [page, setPage] = useState(0);
  const [pages, setPages] = useState(1);
  const [total, setTotal] = useState(0);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [tracking, setTracking] = useState('');
  const [apartment, setApartment] = useState('');
  const [status, setStatus] = useState<ParcelStatus | ''>('');
  const [filters, setFilters] = useState({ trackingCode: '', apartmentCode: '', status: '' as ParcelStatus | '' });
  const [createOpen, setCreateOpen] = useState(false);
  const [buildingId, setBuildingId] = useState('');
  const [aptSearch, setAptSearch] = useState('');
  const [apartments, setApartments] = useState<Apartment[]>([]);
  const [apartmentId, setApartmentId] = useState('');
  const [carrier, setCarrier] = useState('');
  const [code, setCode] = useState('');
  const [formError, setFormError] = useState('');
  const [busy, setBusy] = useState(false);
  const [detail, setDetail] = useState<Parcel | null>(null);
  const [action, setAction] = useState<{ parcel: Parcel; status: ParcelStatus } | null>(null);
  const [reason, setReason] = useState<ParcelReason>('DAMAGED');

  const load = useCallback(async (p: number) => {
    setLoading(true);
    setError('');
    try {
      const result = await parcelService.list({ page: p, size: 20, ...(!myOnly ? {
        trackingCode: filters.trackingCode || undefined,
        apartmentCode: filters.apartmentCode || undefined,
        status: filters.status || undefined,
      } : {}) }, myOnly);
      setRows(result.content); setPage(result.page); setPages(result.totalPages); setTotal(result.totalElements);
    } catch (e) { setError(message(e)); } finally { setLoading(false); }
  }, [filters, myOnly]);
  useEffect(() => { void load(0); }, [load]);

  const findApartments = useCallback(async (id: string, q: string) => {
    setApartments([]); setApartmentId(''); setFormError('');
    if (!id) return;
    try {
      const result = await apartmentService.listByBuilding(Number(id), { apartmentCode: q || undefined, size: 100 });
      setApartments(result.content);
    } catch (e) { setFormError(message(e)); }
  }, []);
  useEffect(() => { if (createOpen) void findApartments(buildingId, ''); }, [buildingId, createOpen, findApartments]);

  async function create(e: FormEvent) {
    e.preventDefault();
    if (!apartmentId) return;
    setBusy(true); setFormError('');
    try {
      await parcelService.create({ apartmentId: Number(apartmentId), carrier: carrier.trim() || undefined, trackingCode: code.trim() || undefined });
      setCreateOpen(false); setCarrier(''); setCode(''); setAptSearch('');
      showToast({ tone: 'success', title: 'Đã tiếp nhận bưu phẩm' });
      await load(0);
    } catch (err) { setFormError(message(err)); } finally { setBusy(false); }
  }
  async function execute(parcel: Parcel, next: ParcelStatus, why?: ParcelReason) {
    setBusy(true); setError('');
    try {
      if (next === 'HANDED_OVER') await parcelService.handover(parcel.id);
      else await parcelService.status(parcel.id, next, why);
      setAction(null); setDetail(null);
      showToast({ tone: 'success', title: 'Đã cập nhật bưu phẩm' });
      await load(page);
    } catch (e) { setError(message(e)); } finally { setBusy(false); }
  }
  async function showDetail(id: number) {
    try { setDetail(await parcelService.get(id)); } catch (e) { setError(message(e)); }
  }
  function startAction(p: Parcel, next: ParcelStatus) {
    if (next === 'RETURNED' || next === 'EXCEPTION') {
      setReason(next === 'RETURNED' ? 'UNCLAIMED' : 'DAMAGED'); setAction({ parcel: p, status: next });
    } else if (next === 'HANDED_OVER') {
      if (window.confirm('Xác nhận đã bàn giao bưu phẩm này?')) void execute(p, next);
    } else void execute(p, next);
  }
  const columns: TableColumn<Parcel>[] = [
    { key: 'apt', header: 'Căn hộ', render: p => `Tòa #${p.buildingId} · ${p.apartmentCode}` },
    { key: 'code', header: 'Mã vận đơn', render: p => <div>{p.trackingCode || '—'}<div className="text-xs text-muted">{p.carrier}</div></div> },
    { key: 'status', header: 'Trạng thái', render: p => labels[p.status] },
    { key: 'received', header: 'Tiếp nhận', render: p => formatDateTime(p.receivedAt) },
    { key: 'handover', header: 'Bàn giao', render: p => formatDateTime(p.handedOverAt) },
    { key: 'actions', header: 'Thao tác', render: p => <div className="flex flex-wrap gap-2">
      <Button size="sm" variant="outline" onClick={() => void showDetail(p.id)}>Lịch sử</Button>
      {canWrite(p.buildingId) && transitions[p.status].map(next =>
        <Button key={next} size="sm" variant="ghost" disabled={busy} onClick={() => startAction(p, next)}>
          {next === 'READY_FOR_PICKUP' ? 'Chờ nhận' : labels[next]}
        </Button>)}
    </div> },
  ];

  return <div>
    <PageHeader title={myOnly ? 'Bưu phẩm căn hộ' : 'Quản lý bưu phẩm'}
      description={myOnly ? 'Theo dõi trạng thái và thời gian tiếp nhận của căn hộ bạn có quyền truy cập.' : 'Tiếp nhận, tra cứu và bàn giao bưu phẩm theo tòa nhà được phân công.'}
      actions={!myOnly && buildings.length > 0 && <Button onClick={() => {
        setBuildingId(String(buildings[0].buildingId)); setCreateOpen(true); setFormError('');
      }}>Tiếp nhận bưu phẩm</Button>} />
    {!myOnly && <form className="mb-4 flex flex-wrap gap-3 rounded-xl border bg-white p-4" onSubmit={e => {
      e.preventDefault(); setFilters({ trackingCode: tracking, apartmentCode: apartment, status });
    }}>
      <input className={INPUT_CLASS} aria-label="Mã vận đơn" placeholder="Mã vận đơn" value={tracking} onChange={e => setTracking(e.target.value)} />
      <input className={INPUT_CLASS} aria-label="Mã căn hộ" placeholder="Mã căn hộ" value={apartment} onChange={e => setApartment(e.target.value)} />
      <select className={INPUT_CLASS} aria-label="Trạng thái" value={status} onChange={e => setStatus(e.target.value as ParcelStatus | '')}>
        <option value="">Tất cả trạng thái</option>
        {PARCEL_STATUSES.map(s => <option key={s} value={s}>{labels[s]}</option>)}
      </select>
      <Button type="submit">Tra cứu</Button>
    </form>}
    {createOpen && <section className="mb-4 rounded-xl border bg-white p-4">
      <h2 className="mb-3 font-semibold">Tiếp nhận bưu phẩm</h2>
      <div className="mb-3 flex flex-wrap gap-2">
        <select className={INPUT_CLASS} aria-label="Tòa nhà" value={buildingId} onChange={e => setBuildingId(e.target.value)}>
          {buildings.map(b => <option key={b.buildingId} value={b.buildingId}>{b.buildingCode}</option>)}
        </select>
        <input className={INPUT_CLASS} placeholder="Tìm mã căn hộ" aria-label="Tìm mã căn hộ" value={aptSearch} onChange={e => setAptSearch(e.target.value)} />
        <Button variant="outline" onClick={() => void findApartments(buildingId, aptSearch)}>Tìm căn hộ</Button>
      </div>
      <form className="flex flex-wrap gap-3" onSubmit={e => void create(e)}>
        <select required className={INPUT_CLASS} aria-label="Chọn căn hộ" value={apartmentId} onChange={e => setApartmentId(e.target.value)}>
          <option value="">Chọn căn hộ</option>
          {apartments.map(a => <option key={a.apartmentId} value={a.apartmentId}>{a.apartmentCode}</option>)}
        </select>
        <input className={INPUT_CLASS} aria-label="Nhà vận chuyển" placeholder="Nhà vận chuyển" maxLength={80} value={carrier} onChange={e => setCarrier(e.target.value)} />
        <input className={INPUT_CLASS} aria-label="Mã vận đơn mới" placeholder="Mã vận đơn (nếu có)" maxLength={100} value={code} onChange={e => setCode(e.target.value)} />
        <Button type="submit" isLoading={busy}>Lưu tiếp nhận</Button>
        <Button type="button" variant="outline" onClick={() => setCreateOpen(false)}>Đóng</Button>
      </form>
      {formError && <p role="alert" className="mt-2 text-error">{formError}</p>}
    </section>}
    {action && <section className="mb-4 rounded-xl border bg-white p-4">
      <p className="mb-2 font-semibold">{labels[action.status]} · Căn hộ {action.parcel.apartmentCode}</p>
      <div className="flex gap-2">
        <select className={INPUT_CLASS} aria-label="Lý do" value={reason} onChange={e => setReason(e.target.value as ParcelReason)}>
          {PARCEL_REASONS.map(r => <option key={r} value={r}>{reasons[r]}</option>)}
        </select>
        <Button isLoading={busy} onClick={() => void execute(action.parcel, action.status, reason)}>Xác nhận</Button>
        <Button variant="outline" onClick={() => setAction(null)}>Hủy</Button>
      </div>
    </section>}
    {detail && <section className="mb-4 rounded-xl border bg-white p-4">
      <div className="flex justify-between"><h2 className="font-semibold">Lịch sử bưu phẩm #{detail.id}</h2>
        <Button variant="outline" size="sm" onClick={() => setDetail(null)}>Đóng</Button></div>
      <ul className="mt-2 space-y-1 text-sm">
        {detail.events.map((e, i) => <li key={i}>{formatDateTime(e.occurredAt)} · {labels[e.type as ParcelStatus] || e.type}
          {e.reason ? ` · ${reasons[e.reason]}` : ''}{e.actorUserId ? ` · Nhân viên #${e.actorUserId}` : ''}</li>)}
      </ul>
    </section>}
    {error && <p role="alert" className="mb-3 text-error">{error}</p>}
    <DataTable columns={columns} data={rows} rowKey={p => p.id} isLoading={loading}
      page={page} totalPages={pages} totalElements={total} onPageChange={p => void load(p)} emptyMessage="Chưa có bưu phẩm." />
  </div>;
}
