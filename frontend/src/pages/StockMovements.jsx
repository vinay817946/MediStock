import React, { useEffect, useMemo, useState } from 'react';
import { ArrowDownToLine, ArrowUpFromLine, History, RefreshCcw, Search } from 'lucide-react';
import movementService from '../services/movementService';
import authService from '../services/authService';
import MetricCard from '../components/MetricCard';
import StatusBadge from '../components/StatusBadge';

const StockMovements = () => {
  const [rows,setRows]=useState([]); const [search,setSearch]=useState(''); const [error,setError]=useState('');
  const load=async()=>{try{setError('');setRows(await movementService.getAll())}catch(e){setError(authService.handleError(e))}};
  useEffect(()=>{load()},[]);
  const visible=useMemo(()=>rows.filter(x=>`${x.medicineName} ${x.medicineCode} ${x.performedBy} ${x.reason}`.toLowerCase().includes(search.toLowerCase())),[rows,search]);
  const received=rows.filter(x=>x.quantityChange>0).reduce((a,x)=>a+x.quantityChange,0); const issued=Math.abs(rows.filter(x=>x.quantityChange<0).reduce((a,x)=>a+x.quantityChange,0));
  return <div className="page-wrap"><div className="page-header"><div><p className="eyebrow">Immutable operational trail</p><h1>Stock Movement History</h1><p>Every manual reconciliation and supplier receipt is recorded with actor, reason, and before/after quantity.</p></div><button className="secondary-btn" onClick={load}><RefreshCcw size={16}/> Refresh</button></div>
    {error&&<div className="alert alert-error">{error}</div>}
    <div className="metric-grid metric-grid-three"><MetricCard title="Recorded Events" value={rows.length} icon={History} tone="blue" subtitle="Latest 500 events"/><MetricCard title="Units Added" value={received} icon={ArrowDownToLine} tone="emerald" subtitle="Receipts and positive adjustments"/><MetricCard title="Units Removed" value={issued} icon={ArrowUpFromLine} tone="amber" subtitle="Issues and negative adjustments"/></div>
    <div className="content-card table-card"><div className="table-toolbar toolbar-wrap"><label className="search-box"><Search size={16}/><input value={search} onChange={e=>setSearch(e.target.value)} placeholder="Search medicine, actor or reason"/></label><span className="table-result-count">{visible.length} event{visible.length===1?'':'s'}</span></div><div className="table-scroll"><table className="data-table movement-table"><thead><tr><th>Date</th><th>Medicine</th><th>Type</th><th>Before</th><th>Change</th><th>After</th><th>Reason</th><th>Performed by</th></tr></thead><tbody>{visible.map(x=><tr key={x.id}><td className="date-cell">{new Date(x.createdAt).toLocaleString()}</td><td><strong>{x.medicineName}</strong><small>{x.medicineCode}</small></td><td><StatusBadge status={x.type}/></td><td>{x.quantityBefore}</td><td className={x.quantityChange>=0?'positive-number':'negative-number'}>{x.quantityChange>=0?'+':''}{x.quantityChange}</td><td><strong>{x.quantityAfter}</strong></td><td className="reason-cell">{x.reason||'—'}</td><td className="actor-cell" title={x.performedBy}>{x.performedBy}</td></tr>)}</tbody></table>{!visible.length&&<div className="empty-state"><History size={24}/><strong>No stock history found</strong><span>Stock adjustments and received orders will appear here.</span></div>}</div></div>
  </div>;
};
export default StockMovements;
