import React, { useEffect, useMemo, useState } from 'react';
import { BellRing, Check, CircleAlert, RefreshCcw, ShieldAlert, Trash2, TriangleAlert, ShoppingCart } from 'lucide-react';
import alertService from '../services/alertService';
import authService from '../services/authService';
import stockService from '../services/stockService';
import stockRequestService from '../services/stockRequestService';
import MetricCard from '../components/MetricCard';
import StatusBadge from '../components/StatusBadge';

const Alerts = () => {
  const user = authService.getCurrentUser();
  const canResolve = ['ADMIN', 'PHARMACIST'].includes(user?.role);
  const canDelete = user?.role === 'ADMIN';
  const [alerts, setAlerts] = useState([]); const [stock, setStock] = useState([]); const [requests, setRequests] = useState([]);
  const [statusFilter, setStatusFilter] = useState('ALL'); const [typeFilter, setTypeFilter] = useState('ALL');
  const [error, setError] = useState(''); const [message, setMessage] = useState(''); const [selectedStockId, setSelectedStockId] = useState('');

  const load = async () => {
    setError('');
    try {
      const [alertData, stockData, requestData] = await Promise.all([alertService.getAll(), stockService.getAll(), stockRequestService.getAll()]);
      setAlerts(alertData); setStock(stockData); setRequests(requestData);
      if (!selectedStockId && stockData.length) setSelectedStockId(String(stockData[0].id));
    } catch (err) { setError(authService.handleError(err)); }
  };
  useEffect(() => { load(); }, []);

  const filtered = useMemo(() => alerts.filter(a => statusFilter === 'ALL' || a.status === statusFilter).filter(a => typeFilter === 'ALL' || a.type === typeFilter), [alerts,statusFilter,typeFilter]);
  const counts = useMemo(() => ({ open: alerts.filter(a=>a.status==='OPEN').length, critical: alerts.filter(a=>a.severity==='CRITICAL'&&a.status!=='RESOLVED').length, warning: alerts.filter(a=>a.severity==='WARNING'&&a.status!=='RESOLVED').length, resolved: alerts.filter(a=>a.status==='RESOLVED').length }), [alerts]);
  const activeRequestStockIds = useMemo(() => new Set(requests.filter(r=>!['RECEIVED','CANCELLED'].includes(r.status)).map(r=>r.stockItemId)), [requests]);

  const act = async (fn, success) => { try { setError(''); setMessage(''); await fn(); if(success)setMessage(success); await load(); } catch(err){ setError(authService.handleError(err)); } };
  const detectSelected = async () => {
    const item = stock.find(row=>String(row.id)===selectedStockId); if(!item||!canResolve)return;
    await act(async()=>{ const result=await alertService.detectLowStock([{medicineId:item.id,medicineName:item.medicineName,currentStock:item.quantity,reorderLevel:item.reorderLevel}]); setMessage(`Checked ${item.medicineName}: ${result.lowStock} low, ${result.outOfStock} out of stock, ${result.recovered} recovered.`); });
  };
  const requestFromAlert = async a => {
    const item = stock.find(s => s.id === a.medicineId || s.medicineName === a.medicineName);
    if (!item) { setError('Matching stock item not found.'); return; }
    const qty = Math.max((item.reorderLevel * 3) - item.quantity, item.reorderLevel || 1);
    await act(()=>stockRequestService.create({stockItemId:item.id, requestedQuantity:qty, notes:`Created from alert #${a.id}: ${a.title}`}), `Stock request created for ${item.medicineName}: ${qty} ${item.unit}.`);
  };

  return <div className="page-wrap">
    <div className="page-header"><div><p className="eyebrow">Backend 2 · Alert intelligence</p><h1>Alerts</h1><p>Automatic low-stock signals can now directly create supplier replenishment requests.</p></div><button className="secondary-btn" onClick={load}><RefreshCcw size={16}/> Refresh</button></div>
    {error&&<div className="alert alert-error">{error}</div>}{message&&<div className="alert alert-success">{message}</div>}
    <div className="metric-grid"><MetricCard title="Open Alerts" value={counts.open} icon={BellRing} tone="blue" subtitle="Awaiting action"/><MetricCard title="Critical Active" value={counts.critical} icon={ShieldAlert} tone="red" subtitle="Highest priority"/><MetricCard title="Warnings" value={counts.warning} icon={TriangleAlert} tone="amber" subtitle="Low stock conditions"/><MetricCard title="Resolved" value={counts.resolved} icon={Check} tone="emerald" subtitle="Closed events"/></div>
    {canResolve&&stock.length>0&&<div className="content-card detector-card"><div><h3>Low-stock detector</h3><p>Stock changes trigger this automatically; this control lets a pharmacist/admin manually re-check a medicine.</p></div><div className="detector-select-row"><select value={selectedStockId} onChange={e=>setSelectedStockId(e.target.value)}>{stock.map(i=><option key={i.id} value={i.id}>{i.medicineName} · {i.quantity}/{i.reorderLevel}</option>)}</select><button className="action-btn" onClick={detectSelected}><CircleAlert size={16}/> Run check</button></div></div>}
    <div className="content-card"><div className="table-toolbar toolbar-wrap"><div className="filter-tabs">{['ALL','OPEN','ACKNOWLEDGED','RESOLVED'].map(v=><button key={v} className={statusFilter===v?'active':''} onClick={()=>setStatusFilter(v)}>{v}</button>)}</div><select className="compact-select" value={typeFilter} onChange={e=>setTypeFilter(e.target.value)}><option value="ALL">All alert types</option><option value="LOW_STOCK">Low stock</option><option value="OUT_OF_STOCK">Out of stock</option><option value="EXPIRY">Expiry</option><option value="SUPPLIER_DELAY">Supplier delay</option><option value="SYSTEM">System</option></select></div>
      <div className="table-scroll"><table className="data-table"><thead><tr><th>Alert</th><th>Medicine</th><th>Severity</th><th>Status</th><th>Stock</th><th>Created</th><th>Actions</th></tr></thead><tbody>
        {filtered.length===0?<tr><td colSpan="7" className="empty-cell"><BellRing size={22}/> No alerts for this filter.</td></tr>:filtered.map(a=>{
          const item=stock.find(s=>s.id===a.medicineId||s.medicineName===a.medicineName); const hasRequest=item&&activeRequestStockIds.has(item.id);
          return <tr key={a.id}><td><strong>{a.title}</strong><small>{a.message}</small></td><td>{a.medicineName||'—'}<small>{a.type?.replaceAll('_',' ')}</small></td><td><StatusBadge status={a.severity}/></td><td><StatusBadge status={a.status}/></td><td>{a.currentStock==null?'—':`${a.currentStock} / ${a.thresholdStock}`}</td><td>{a.createdAt?new Date(a.createdAt).toLocaleString():'—'}<small>{a.actedBy?`Action: ${a.actedBy}`:''}</small></td><td><div className="row-actions">
            {a.status==='OPEN'&&<button onClick={()=>act(()=>alertService.acknowledge(a.id),'Alert acknowledged.')} title="Acknowledge"><Check size={16}/></button>}
            {a.status!=='RESOLVED'&&['LOW_STOCK','OUT_OF_STOCK'].includes(a.type)&&item&&!hasRequest&&<button onClick={()=>requestFromAlert(a)} title="Request stock"><ShoppingCart size={16}/></button>}
            {hasRequest&&<span className="muted-text">Requested</span>}
            {canResolve&&a.status!=='RESOLVED'&&<button onClick={()=>act(()=>alertService.resolve(a.id),'Alert resolved.')} title="Resolve"><RefreshCcw size={16}/></button>}
            {canDelete&&<button className="danger-icon" onClick={()=>window.confirm('Delete this alert?')&&act(()=>alertService.remove(a.id),'Alert deleted.')} title="Delete"><Trash2 size={16}/></button>}
          </div></td></tr>})}
      </tbody></table></div>
    </div>
  </div>;
};
export default Alerts;
