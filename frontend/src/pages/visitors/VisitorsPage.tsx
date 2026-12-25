import { useCallback, useEffect, useState } from 'react';
import { visitorService, type VisitorRegistration } from '@/services/visitorService';
import { useAuth } from '@/hooks/useAuth';

function localDateTime() {
  const date = new Date(Date.now() + 3600000);
  return new Date(date.getTime() - date.getTimezoneOffset() * 60000).toISOString().slice(0, 16);
}

export function VisitorsPage() {
  const { user } = useAuth();
  const staff = !!user?.roles.some(role => ['ADMIN', 'MANAGER', 'ACCOUNTANT'].includes(role));
  const canApprove = !!user?.roles.some(role => ['ADMIN', 'MANAGER'].includes(role));
  const [rows, setRows] = useState<VisitorRegistration[]>([]);
  const [code, setCode] = useState('');
  const [apartmentId, setApartmentId] = useState('');
  const [day, setDay] = useState('');
  const [error, setError] = useState('');
  const [busy, setBusy] = useState(false);
  const load = useCallback(async () => {
    try {
      setRows(await visitorService.list(code, apartmentId ? Number(apartmentId) : undefined));
      setError('');
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Không tải được danh sách');
    }
  }, [code, apartmentId]);
  useEffect(() => { void load(); }, [load]);
  async function act(work: () => Promise<unknown>) {
    setBusy(true);
    try { await work(); await load(); }
    catch (e) { setError(e instanceof Error ? e.message : 'Thao tác thất bại'); }
    finally { setBusy(false); }
  }
  async function create(form: FormData) {
    const arrival = new Date(String(form.get('arrival')));
    const departure = String(form.get('departure') || '');
    if (Number.isNaN(arrival.getTime()) || (departure && Number.isNaN(new Date(departure).getTime()))) {
      setError('Ngày giờ không hợp lệ');
      return;
    }
    await act(() => visitorService.create({
      visitorName: String(form.get('name') || ''),
      apartmentId: Number(form.get('apartmentId')),
      expectedArrival: arrival.toISOString(),
      expectedDeparture: departure ? new Date(departure).toISOString() : undefined,
    }));
  }
  return <main className="mx-auto max-w-6xl space-y-6 p-6">
    <header><h1 className="text-2xl font-semibold">Quản lý khách đến thăm</h1>
      <p className="text-sm text-muted">Đăng ký trước, tra cứu và xem lịch sử vào/ra.</p></header>
    {!staff && <form className="grid gap-3 rounded-xl border bg-white p-4 md:grid-cols-4" action={create}>
      <h2 className="md:col-span-4 font-medium">Đăng ký khách</h2>
      <input name="name" required maxLength={150} placeholder="Họ tên khách" className="rounded border p-2"/>
      <input name="apartmentId" required type="number" min="1" placeholder="ID căn hộ" className="rounded border p-2"/>
      <label>Dự kiến đến<input name="arrival" required type="datetime-local" min={localDateTime()} className="block rounded border p-2"/></label>
      <label>Dự kiến rời<input name="departure" type="datetime-local" className="block rounded border p-2"/></label>
      <button disabled={busy} className="rounded bg-primary px-4 py-2 text-white md:col-span-4">Tạo đăng ký</button>
    </form>}
    <section className="space-y-3">
      <div className="flex flex-wrap gap-2">
        <input value={code} onChange={e => setCode(e.target.value)} placeholder="Mã đăng ký" className="rounded border p-2"/>
        {staff && <><input value={apartmentId} onChange={e => setApartmentId(e.target.value)} placeholder="ID căn hộ" className="rounded border p-2"/>
          <input type="date" value={day} onChange={e => setDay(e.target.value)} className="rounded border p-2"/></>}
        <button onClick={() => void load()} className="rounded border px-4">Tìm</button>
      </div>
      {error && <p role="alert" className="text-error">{error}</p>}
      {rows.filter(row => !day || new Date(row.expectedArrival).toLocaleDateString('sv-SE') === day).map(row =>
        <article key={row.id} className="rounded-xl border bg-white p-4">
          <b>{row.visitorName}</b> · {row.code}
          <p>{row.buildingName} / căn {row.apartmentCode} · {new Date(row.expectedArrival).toLocaleString()}</p>
          <p>Trạng thái: {row.status}</p>
          <div className="mt-2 flex gap-2">
            {canApprove && row.status === 'PENDING' && <button disabled={busy} onClick={() => void act(() => visitorService.status(row.id, 'APPROVED'))}>Duyệt</button>}
            {!staff && row.status === 'PENDING' && <button disabled={busy} onClick={() => void act(() => visitorService.status(row.id, 'CANCELLED'))}>Hủy</button>}
            {staff && row.status === 'APPROVED' && <button disabled={busy} onClick={() => void act(() => visitorService.event(row.id, 'check-in'))}>Xác nhận vào</button>}
            {staff && row.status === 'CHECKED_IN' && <button disabled={busy} onClick={() => void act(() => visitorService.event(row.id, 'check-out'))}>Xác nhận ra</button>}
          </div>
          <details><summary>Chi tiết và lịch sử vào/ra ({row.events.length})</summary>
            <ol>{row.events.map((event, i) => <li key={i}>{event.type === 'CHECK_IN' ? 'Khách vào' : 'Khách rời'} · {new Date(event.occurredAt).toLocaleString()} · {event.staffName}</li>)}</ol>
          </details>
        </article>)}
    </section>
  </main>;
}
