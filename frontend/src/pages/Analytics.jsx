import React, { useEffect, useState } from 'react';
import { BarChart3, Boxes, IndianRupee, RefreshCcw, Truck } from 'lucide-react';
import analyticsService from '../services/analyticsService';
import authService from '../services/authService';
import MetricCard from '../components/MetricCard';

const BarList = ({rows, tone='blue'}) => {
  const max=Math.max(...(rows||[]).map(x=>Number(x.value)),1);
  return <div className={`bar-list ${tone}`}>{(rows||[]).map(x=><div className="bar-row" key={x.name}><div className="bar-label"><span>{x.name.replaceAll('_',' ')}</span><strong>{Number(x.value).toLocaleString('en-IN')}</strong></div><div className="bar-track"><div className="bar-fill" style={{width:`${Math.max(2,Number(x.value)/max*100)}%`}}/></div></div>)}</div>;
};

const Analytics = () => {
  const [data,setData]=useState(null); const [error,setError]=useState('');
  const load=async()=>{try{setError('');setData(await analyticsService.get())}catch(e){setError(authService.handleError(e))}}; useEffect(()=>{load()},[]);
  const topSupplier=[...(data?.suppliers||[])].sort((a,b)=>Number(b.inventoryValue)-Number(a.inventoryValue))[0];
  return <div className="page-wrap"><div className="page-header"><div><p className="eyebrow">Decision intelligence</p><h1>Inventory Analytics</h1><p>Live PostgreSQL insights across value, categories, stock risk, expiry exposure, and suppliers.</p></div><button className="secondary-btn" onClick={load}><RefreshCcw size={16}/> Refresh</button></div>
    {error&&<div className="alert alert-error">{error}</div>}
    <div className="metric-grid"><MetricCard title="Inventory Value" value={`₹${Number(data?.inventoryValue||0).toLocaleString('en-IN',{maximumFractionDigits:0})}`} icon={IndianRupee} tone="emerald" subtitle="Current units × unit price"/><MetricCard title="Total Units" value={Number(data?.totalUnits||0).toLocaleString('en-IN')} icon={Boxes} tone="blue" subtitle="Across all tracked batches"/><MetricCard title="Supplier Network" value={data?.suppliers?.length||0} icon={Truck} tone="blue" subtitle={topSupplier?`Top value: ${topSupplier.name}`:'No suppliers'}/><MetricCard title="Categories" value={data?.stockByCategory?.length||0} icon={BarChart3} tone="amber" subtitle="Medicine classification coverage"/></div>
    <div className="analytics-panels"><div className="content-card"><div className="card-title-row"><h3>Units by category</h3><p>Volume concentration across clinical categories.</p></div><BarList rows={data?.stockByCategory}/></div><div className="content-card"><div className="card-title-row"><h3>Stock risk distribution</h3><p>Healthy, low-stock, and depleted batches.</p></div><BarList rows={data?.stockStatus} tone="risk"/></div><div className="content-card"><div className="card-title-row"><h3>Expiry exposure</h3><p>Batches grouped by remaining shelf life.</p></div><BarList rows={data?.expiryStatus} tone="expiry"/></div></div>
    <div className="content-card table-card"><div className="card-title-row"><h3>Supplier performance and value</h3><p>Operational lead time, rating, medicines and current inventory value.</p></div><div className="table-scroll"><table className="data-table wide-table"><thead><tr><th>Supplier</th><th>Medicines</th><th>Units</th><th>Inventory value</th><th>Rating</th><th>Lead time</th></tr></thead><tbody>{(data?.suppliers||[]).map(x=><tr key={x.id}><td><strong>{x.name}</strong></td><td>{x.medicineCount}</td><td>{x.units}</td><td>₹{Number(x.inventoryValue||0).toLocaleString('en-IN')}</td><td>{x.rating||'—'} / 5</td><td>{x.leadTimeDays??'—'} days</td></tr>)}</tbody></table></div></div>
  </div>;
};
export default Analytics;
