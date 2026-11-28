import React, { useEffect, useMemo, useState } from 'react';
import { CalendarClock, CircleAlert, RefreshCcw, ShieldCheck, TriangleAlert } from 'lucide-react';
import stockService from '../services/stockService';
import authService from '../services/authService';
import MetricCard from '../components/MetricCard';
import StatusBadge from '../components/StatusBadge';

const ExpiryTracking = () => {
  const [items, setItems] = useState([]); const [filter, setFilter] = useState('ALL'); const [error, setError] = useState('');
  const load = async () => { try { setError(''); setItems(await stockService.getAll()); } catch (e) { setError(authService.handleError(e)); } };
  useEffect(() => { load(); }, []);
  const counts = useMemo(() => items.reduce((a, x) => ({ ...a, [x.expiryStatus]: (a[x.expiryStatus] || 0) + 1 }), {}), [items]);
  const visible = items.filter(x => filter === 'ALL' || x.expiryStatus === filter).sort((a,b) => (a.expiryDate || '9999').localeCompare(b.expiryDate || '9999'));
  const label = x => x.expiryStatus === 'EXPIRED' ? `${Math.abs(x.daysToExpiry)} days overdue` : x.daysToExpiry == null ? 'Date missing' : `${x.daysToExpiry} days remaining`;
  return <div className="page-wrap">
    <div className="page-header"><div><p className="eyebrow">FEFO expiry intelligence</p><h1>Expiry Tracking</h1><p>Prioritize first-expiring batches and quarantine expired stock before dispensing.</p></div><button className="secondary-btn" onClick={load}><RefreshCcw size={16}/> Refresh</button></div>
    {error && <div className="alert alert-error">{error}</div>}
    <div className="metric-grid">
      <MetricCard title="Expired" value={counts.EXPIRED || 0} icon={CircleAlert} tone="red" subtitle="Quarantine immediately"/>
      <MetricCard title="Critical · 30 days" value={counts.CRITICAL || 0} icon={TriangleAlert} tone="amber" subtitle="Priority consumption or return"/>
      <MetricCard title="Near expiry · 90 days" value={counts.NEAR_EXPIRY || 0} icon={CalendarClock} tone="blue" subtitle="Monitor closely"/>
      <MetricCard title="Safe batches" value={counts.SAFE || 0} icon={ShieldCheck} tone="emerald" subtitle="More than 90 days"/>
    </div>
    <div className="content-card table-card">
      <div className="table-toolbar toolbar-wrap"><div className="filter-tabs">{['ALL','EXPIRED','CRITICAL','NEAR_EXPIRY','SAFE','UNKNOWN'].map(x => <button key={x} className={filter===x?'active':''} onClick={()=>setFilter(x)}>{x.replaceAll('_',' ')}</button>)}</div><span className="table-result-count">{visible.length} batch{visible.length===1?'':'es'}</span></div>
      <div className="table-scroll"><table className="data-table wide-table"><thead><tr><th>Medicine / batch</th><th>Supplier</th><th>Manufactured</th><th>Expiry</th><th>Remaining</th><th>Quantity</th><th>Status</th></tr></thead>
        <tbody>{visible.map(x => <tr key={x.id}><td><strong>{x.medicineName}</strong><small>{x.medicineCode} · {x.batchNumber || 'No batch'}</small></td><td>{x.supplierName || 'Unassigned'}</td><td>{x.manufacturingDate || '—'}</td><td>{x.expiryDate || '—'}</td><td>{label(x)}</td><td>{x.quantity} {x.unit}</td><td><StatusBadge status={x.expiryStatus}/></td></tr>)}</tbody>
      </table>{!visible.length && <div className="empty-state"><CalendarClock size={24}/><strong>No matching expiry records</strong><span>Choose another filter or add a medicine batch.</span></div>}</div>
    </div>
  </div>;
};
export default ExpiryTracking;
