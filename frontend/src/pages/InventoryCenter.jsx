import React, { useEffect, useMemo, useState } from 'react';
import { Boxes, CircleAlert, PackagePlus, RefreshCcw, Search, SlidersHorizontal, TriangleAlert, CheckCircle2 } from 'lucide-react';
import inventoryService from '../services/inventoryService';
import medicineService from '../services/medicineService';
import authService from '../services/authService';
import MetricCard from '../components/MetricCard';
import StatusBadge from '../components/StatusBadge';

const InventoryCenter = () => {
  const user = authService.getCurrentUser();
  const canEdit = ['ADMIN', 'PHARMACIST'].includes(user?.role);
  const [inventory, setInventory] = useState([]);
  const [medicines, setMedicines] = useState([]);
  const [search, setSearch] = useState('');
  const [status, setStatus] = useState('ALL');
  const [error, setError] = useState('');
  const [message, setMessage] = useState('');
  const [modal, setModal] = useState(null);
  const [quantity, setQuantity] = useState(0);
  const [medicineId, setMedicineId] = useState('');

  const load = async () => {
    try {
      setError('');
      const [i, m] = await Promise.all([inventoryService.getAll(), medicineService.getAll()]);
      setInventory(i); setMedicines(m);
    } catch (err) { setError(authService.handleError(err)); }
  };
  useEffect(() => { load(); }, []);

  const stats = useMemo(() => ({
    total: inventory.length,
    healthy: inventory.filter(i => i.status === 'IN_STOCK').length,
    low: inventory.filter(i => i.status === 'LOW_STOCK').length,
    out: inventory.filter(i => i.status === 'OUT_OF_STOCK').length,
  }), [inventory]);

  const filtered = useMemo(() => inventory.filter(i => {
    const q = search.toLowerCase();
    return (!q || i.medicineName.toLowerCase().includes(q)) && (status === 'ALL' || i.status === status);
  }), [inventory, search, status]);

  const unlinked = useMemo(() => {
    const linked = new Set(inventory.map(i => i.medicineId));
    return medicines.filter(m => !linked.has(m.id));
  }, [inventory, medicines]);

  const saveCreate = async e => {
    e.preventDefault();
    try {
      await inventoryService.create({ medicineId: Number(medicineId), quantity: Number(quantity) });
      setModal(null); setMessage('Inventory record created.'); await load();
    } catch (err) { setError(authService.handleError(err)); }
  };

  const saveAdjust = async e => {
    e.preventDefault();
    try {
      await inventoryService.updateStock(modal.id, Number(quantity));
      setModal(null); setMessage('Stock quantity updated successfully.'); await load();
    } catch (err) { setError(authService.handleError(err)); }
  };

  const openAdjust = item => { setQuantity(item.quantity); setModal(item); };
  const openCreate = () => { setMedicineId(unlinked[0]?.id ? String(unlinked[0].id) : ''); setQuantity(0); setModal({ type: 'CREATE' }); };

  return <div className="page-wrap">
    <div className="page-header">
      <div><p className="eyebrow">Backend 1 · Inventory operations</p><h1>Inventory Control</h1><p>Link medicines to stock, adjust quantities and monitor reorder thresholds in real time.</p></div>
      <div className="page-actions"><button className="secondary-btn" onClick={load}><RefreshCcw size={16}/> Refresh</button>{canEdit && <button className="action-btn" onClick={openCreate} disabled={!unlinked.length}><PackagePlus size={16}/> Create inventory</button>}</div>
    </div>
    {error && <div className="alert alert-error">{error}</div>}{message && <div className="alert alert-success">{message}</div>}
    <div className="metric-grid">
      <MetricCard title="Inventory Records" value={stats.total} icon={Boxes} tone="blue" subtitle={`${unlinked.length} medicines unlinked`} />
      <MetricCard title="Healthy Stock" value={stats.healthy} icon={CheckCircle2} tone="emerald" subtitle="Above reorder level" />
      <MetricCard title="Low Stock" value={stats.low} icon={TriangleAlert} tone="amber" subtitle="Requires replenishment" />
      <MetricCard title="Out of Stock" value={stats.out} icon={CircleAlert} tone="red" subtitle="Immediate action" />
    </div>
    <div className="content-card">
      <div className="table-toolbar toolbar-wrap">
        <div className="search-box"><Search size={16}/><input value={search} onChange={e => setSearch(e.target.value)} placeholder="Search inventory..." /></div>
        <div className="filter-tabs">{['ALL','IN_STOCK','LOW_STOCK','OUT_OF_STOCK'].map(s => <button className={status===s?'active':''} onClick={() => setStatus(s)} key={s}>{s.replaceAll('_',' ')}</button>)}</div>
      </div>
      <div className="table-scroll"><table className="data-table"><thead><tr><th>Medicine</th><th>Quantity</th><th>Reorder level</th><th>Status</th><th>Coverage signal</th><th>Action</th></tr></thead><tbody>
        {filtered.length===0 ? <tr><td colSpan="6" className="empty-cell"><Boxes size={22}/> No inventory records.</td></tr> : filtered.map(i => {
          const ratio = i.reorderLevel > 0 ? i.quantity / i.reorderLevel : 99;
          const signal = i.quantity === 0 ? 'No stock available' : ratio <= 1 ? 'Reorder now' : ratio <= 2 ? 'Monitor closely' : 'Healthy buffer';
          return <tr key={i.id}><td><strong>{i.medicineName}</strong><small>Medicine ID #{i.medicineId}</small></td><td>{i.quantity}</td><td>{i.reorderLevel}</td><td><StatusBadge status={i.status}/></td><td>{signal}</td><td>{canEdit ? <button className="secondary-btn mini-btn" onClick={() => openAdjust(i)}><SlidersHorizontal size={15}/> Adjust</button> : 'View only'}</td></tr>;
        })}
      </tbody></table></div>
    </div>
    {modal && <div className="modal-backdrop"><div className="modal-card small-modal"><div className="modal-head"><h2>{modal.type==='CREATE'?'Create inventory':'Adjust stock'}</h2><button onClick={() => setModal(null)}>×</button></div>
      <form className="form-grid" onSubmit={modal.type==='CREATE'?saveCreate:saveAdjust}>
        {modal.type==='CREATE' ? <label className="span-2">Medicine<select value={medicineId} onChange={e => setMedicineId(e.target.value)} required>{unlinked.map(m => <option key={m.id} value={m.id}>{m.name} · reorder {m.reorderLevel}</option>)}</select></label> : <div className="span-2 inventory-focus"><strong>{modal.medicineName}</strong><span>Current {modal.quantity} · Reorder {modal.reorderLevel}</span></div>}
        <label className="span-2">Quantity<input type="number" min="0" value={quantity} onChange={e => setQuantity(e.target.value)} required /></label>
        <div className="modal-actions"><button type="button" className="secondary-btn" onClick={() => setModal(null)}>Cancel</button><button className="action-btn">Save quantity</button></div>
      </form></div></div>}
  </div>;
};

export default InventoryCenter;
