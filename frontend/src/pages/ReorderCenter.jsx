import React, { useEffect, useMemo, useState } from 'react';
import { AlertTriangle, Calculator, Check, PackageCheck, RefreshCcw, ShoppingCart, Truck, Zap, XCircle, PackageOpen } from 'lucide-react';
import stockService from '../services/stockService';
import stockRequestService from '../services/stockRequestService';
import authService from '../services/authService';
import MetricCard from '../components/MetricCard';
import StatusBadge from '../components/StatusBadge';

const ReorderCenter = () => {
  const user = authService.getCurrentUser();
  const isAdmin = user?.role === 'ADMIN';
  const canOperate = ['ADMIN', 'PHARMACIST'].includes(user?.role);
  const [stock, setStock] = useState([]);
  const [requests, setRequests] = useState([]);
  const [error, setError] = useState('');
  const [message, setMessage] = useState('');

  const load = async () => {
    try {
      setError('');
      const [s, r] = await Promise.all([stockService.getAll(), stockRequestService.getAll()]);
      setStock(s); setRequests(r);
    } catch (e) { setError(authService.handleError(e)); }
  };
  useEffect(() => { load(); }, []);

  const candidates = useMemo(() => stock.filter(s => s.quantity <= s.reorderLevel).map(s => {
    const recommended = Math.max((s.reorderLevel * 3) - s.quantity, s.reorderLevel || 1);
    const cost = recommended * Number(s.unitPrice || 0);
    const urgency = s.quantity <= 0 ? 'CRITICAL' : s.quantity <= Math.ceil(s.reorderLevel * 0.5) ? 'HIGH' : 'MEDIUM';
    return { ...s, recommended, cost, urgency };
  }).sort((a,b) => (a.quantity/Math.max(a.reorderLevel,1)) - (b.quantity/Math.max(b.reorderLevel,1))), [stock]);

  const activeByStock = useMemo(() => Object.fromEntries(requests.filter(r => !['RECEIVED','CANCELLED'].includes(r.status)).map(r => [r.stockItemId, r])), [requests]);
  const totalCost = candidates.reduce((sum, i) => sum + i.cost, 0);
  const critical = candidates.filter(i => i.urgency === 'CRITICAL').length;

  const act = async (fn, success) => {
    try { setError(''); setMessage(''); await fn(); setMessage(success); await load(); }
    catch (e) { setError(authService.handleError(e)); }
  };

  const requestStock = item => act(
    () => stockRequestService.create({ stockItemId: item.id, requestedQuantity: item.recommended, notes: `Auto recommendation from reorder center. Current ${item.quantity}, reorder level ${item.reorderLevel}.` }),
    `Stock request sent to ${item.supplierName || 'supplier'} for ${item.recommended} ${item.unit}.`
  );

  const receive = r => {
    const raw = window.prompt(`Pending quantity: ${r.pendingQuantity}. Enter quantity received now:`, String(r.pendingQuantity));
    if (!raw) return;
    const qty = Number(raw);
    if (!Number.isInteger(qty) || qty <= 0) { setError('Enter a valid positive received quantity.'); return; }
    act(() => stockRequestService.receive(r.id, qty), `${qty} ${r.unit || 'units'} received for ${r.medicineName}. Stock and alerts refreshed.`);
  };

  return <div className="page-wrap">
    <div className="page-header"><div><p className="eyebrow">Supplier replenishment workflow</p><h1>Smart Reorder & Stock Requests</h1><p>Low stock becomes a supplier request, then approval/order/delivery updates inventory and alerts automatically.</p></div><button className="secondary-btn" onClick={load}><RefreshCcw size={16}/> Refresh</button></div>
    {error && <div className="alert alert-error">{error}</div>}{message && <div className="alert alert-success">{message}</div>}
    <div className="metric-grid">
      <MetricCard title="Reorder Candidates" value={candidates.length} icon={ShoppingCart} tone="amber" subtitle="At/below reorder level" />
      <MetricCard title="Critical Items" value={critical} icon={Zap} tone="red" subtitle="Already out of stock" />
      <MetricCard title="Estimated Order" value={`₹${totalCost.toLocaleString('en-IN',{maximumFractionDigits:0})}`} icon={Calculator} tone="blue" subtitle="Recommended replenishment" />
      <MetricCard title="Active Requests" value={requests.filter(r=>!['RECEIVED','CANCELLED'].includes(r.status)).length} icon={Truck} tone="emerald" subtitle="Supplier workflow" />
    </div>

    <div className="reorder-explainer content-card"><AlertTriangle size={20}/><div><strong>Role workflow</strong><p>Staff can raise requests. Pharmacists can place orders and receive deliveries. Admin can approve, order, cancel, delete, and perform all operations.</p></div></div>

    <div className="reorder-grid">
      {candidates.length===0 ? <div className="content-card empty-reorder"><PackageCheck size={30}/><h3>All stock levels are healthy</h3><p>No medicine is currently at or below its reorder threshold.</p></div> : candidates.map(i => {
        const active = activeByStock[i.id];
        return <div className="content-card reorder-card" key={i.id}>
          <div className="reorder-card-top"><div><small>{i.medicineCode}</small><h3>{i.medicineName}</h3><p>{i.category} · {i.batchNumber || 'No batch'}</p></div><StatusBadge status={active?.status || i.urgency}/></div>
          <div className="reorder-numbers"><div><span>Current</span><strong>{i.quantity}</strong></div><div><span>Threshold</span><strong>{i.reorderLevel}</strong></div><div className="recommended"><span>Recommended</span><strong>{i.recommended}</strong></div></div>
          <div className="reorder-meta"><span><Truck size={15}/> {i.supplierName || 'Supplier not assigned'}</span><span>Expiry: {i.expiryDate || '—'}</span><span>Est. cost: <strong>₹{i.cost.toLocaleString('en-IN',{maximumFractionDigits:2})}</strong></span></div>
          {active ? <div className="alert alert-success" style={{marginTop:12}}>Request #{active.id} · {active.status} · {active.receivedQuantity}/{active.requestedQuantity} received</div>
            : <button className="action-btn full-btn" disabled={!i.supplierId} onClick={() => requestStock(i)}><ShoppingCart size={16}/> Request stock from supplier</button>}
        </div>;
      })}
    </div>

    <div className="content-card" style={{marginTop:20}}>
      <div className="table-toolbar"><div><h3 style={{margin:0}}>Stock Request History</h3><small>Live supplier replenishment lifecycle</small></div></div>
      <div className="table-scroll"><table className="data-table"><thead><tr><th>Request</th><th>Supplier</th><th>Qty</th><th>Status</th><th>Requested By</th><th>Actions</th></tr></thead><tbody>
        {requests.length===0 ? <tr><td colSpan="6" className="empty-cell"><PackageOpen size={22}/> No stock requests yet.</td></tr> : requests.map(r => <tr key={r.id}>
          <td><strong>#{r.id} · {r.medicineName}</strong><small>{r.medicineCode} · {r.requestedAt ? new Date(r.requestedAt).toLocaleString() : ''}</small></td>
          <td>{r.supplierName || '—'}</td><td>{r.receivedQuantity}/{r.requestedQuantity} {r.unit}</td><td><StatusBadge status={r.status}/></td>
          <td>{r.requestedBy || '—'}<small>{r.approvedBy ? `Approved: ${r.approvedBy}` : ''}</small></td>
          <td><div className="row-actions">
            {isAdmin && r.status==='REQUESTED' && <button title="Approve" onClick={()=>act(()=>stockRequestService.approve(r.id),'Request approved.')}><Check size={16}/></button>}
            {canOperate && ['REQUESTED','APPROVED'].includes(r.status) && <button title="Place order" onClick={()=>act(()=>stockRequestService.order(r.id),'Order placed with supplier.')}><Truck size={16}/></button>}
            {canOperate && ['ORDERED','PARTIALLY_RECEIVED'].includes(r.status) && <button title="Receive delivery" onClick={()=>receive(r)}><PackageOpen size={16}/></button>}
            {isAdmin && !['RECEIVED','CANCELLED'].includes(r.status) && <button className="danger-icon" title="Cancel" onClick={()=>act(()=>stockRequestService.cancel(r.id),'Request cancelled.')}><XCircle size={16}/></button>}
          </div></td>
        </tr>)}
      </tbody></table></div>
    </div>
  </div>;
};

export default ReorderCenter;
