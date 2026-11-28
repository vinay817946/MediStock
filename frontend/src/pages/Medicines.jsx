import React, { useEffect, useMemo, useState } from 'react';
import { Edit3, PackagePlus, Pill, RefreshCcw, Search, Trash2, Tags, IndianRupee, ShieldCheck } from 'lucide-react';
import { useNavigate } from 'react-router-dom';
import medicineService from '../services/medicineService';
import inventoryService from '../services/inventoryService';
import authService from '../services/authService';
import MetricCard from '../components/MetricCard';
import StatusBadge from '../components/StatusBadge';

const Medicines = () => {
  const navigate = useNavigate();
  const user = authService.getCurrentUser();
  const canEdit = ['ADMIN', 'PHARMACIST'].includes(user?.role);
  const canDelete = user?.role === 'ADMIN';
  const [medicines, setMedicines] = useState([]);
  const [inventory, setInventory] = useState([]);
  const [search, setSearch] = useState('');
  const [category, setCategory] = useState('ALL');
  const [error, setError] = useState('');
  const [message, setMessage] = useState('');

  const load = async () => {
    try {
      setError('');
      const [medicineData, inventoryData] = await Promise.all([
        medicineService.getAll(),
        inventoryService.getAll().catch(() => []),
      ]);
      setMedicines(medicineData);
      setInventory(inventoryData);
    } catch (err) {
      setError(authService.handleError(err));
    }
  };

  useEffect(() => { load(); }, []);

  const stockByMedicine = useMemo(() => Object.fromEntries(inventory.map(i => [i.medicineId, i])), [inventory]);
  const categories = useMemo(() => ['ALL', ...new Set(medicines.map(m => m.category).filter(Boolean))], [medicines]);

  const rows = useMemo(() => medicines.filter(m => {
    const q = search.trim().toLowerCase();
    const matchesSearch = !q || [m.name, m.category, m.manufacturer].some(v => String(v || '').toLowerCase().includes(q));
    return matchesSearch && (category === 'ALL' || m.category === category);
  }), [medicines, search, category]);

  const totalValue = useMemo(() => medicines.reduce((sum, m) => {
    const stock = stockByMedicine[m.id]?.quantity || 0;
    return sum + (Number(m.price || 0) * stock);
  }, 0), [medicines, stockByMedicine]);

  const deleteMedicine = async (id, name) => {
    if (!window.confirm(`Delete ${name}? This cannot be undone.`)) return;
    try {
      setMessage('');
      await medicineService.remove(id);
      setMessage(`${name} deleted successfully.`);
      await load();
    } catch (err) { setError(authService.handleError(err)); }
  };

  return (
    <div className="page-wrap">
      <div className="page-header">
        <div>
          <p className="eyebrow">Backend 1 · Medicine master</p>
          <h1>Medicine Catalogue</h1>
          <p>Manage the medicine master, pricing, categories, manufacturers and reorder thresholds from one place.</p>
        </div>
        <div className="page-actions">
          <button className="secondary-btn" onClick={load}><RefreshCcw size={16}/> Refresh</button>
          {canEdit && <button className="action-btn" onClick={() => navigate('/medicines/new')}><PackagePlus size={16}/> Add medicine</button>}
        </div>
      </div>

      {error && <div className="alert alert-error">{error}</div>}
      {message && <div className="alert alert-success">{message}</div>}

      <div className="metric-grid">
        <MetricCard title="Medicine Master" value={medicines.length} icon={Pill} tone="blue" subtitle="Configured products" />
        <MetricCard title="Categories" value={Math.max(categories.length - 1, 0)} icon={Tags} tone="emerald" subtitle="Therapeutic groups" />
        <MetricCard title="Stock-linked" value={inventory.length} icon={ShieldCheck} tone="amber" subtitle="With inventory record" />
        <MetricCard title="Inventory Value" value={`₹${totalValue.toLocaleString('en-IN', { maximumFractionDigits: 0 })}`} icon={IndianRupee} tone="emerald" subtitle="Medicine price × stock" />
      </div>

      <div className="content-card">
        <div className="table-toolbar toolbar-wrap">
          <div className="search-box"><Search size={16}/><input value={search} onChange={e => setSearch(e.target.value)} placeholder="Search medicine, category, manufacturer..." /></div>
          <select className="compact-select" value={category} onChange={e => setCategory(e.target.value)}>
            {categories.map(c => <option key={c} value={c}>{c === 'ALL' ? 'All categories' : c}</option>)}
          </select>
        </div>
        <div className="table-scroll">
          <table className="data-table">
            <thead><tr><th>Medicine</th><th>Category</th><th>Manufacturer</th><th>Price</th><th>Stock</th><th>Reorder</th><th>Status</th><th>Actions</th></tr></thead>
            <tbody>
              {rows.length === 0 ? <tr><td colSpan="8" className="empty-cell"><Pill size={22}/> No medicines found.</td></tr> : rows.map(m => {
                const stock = stockByMedicine[m.id];
                return <tr key={m.id}>
                  <td><strong>{m.name}</strong><small>{m.description || 'No description'}</small></td>
                  <td>{m.category}</td>
                  <td>{m.manufacturer}</td>
                  <td>₹{Number(m.price || 0).toLocaleString('en-IN')}</td>
                  <td>{stock ? stock.quantity : '—'}</td>
                  <td>{m.reorderLevel}</td>
                  <td><StatusBadge status={stock?.status || 'NOT_LINKED'} /></td>
                  <td><div className="row-actions">
                    {canEdit && <button onClick={() => navigate(`/medicines/${m.id}/edit`)} title="Edit"><Edit3 size={16}/></button>}
                    {canDelete && <button className="danger-icon" onClick={() => deleteMedicine(m.id, m.name)} title="Delete"><Trash2 size={16}/></button>}
                  </div></td>
                </tr>;
              })}
            </tbody>
          </table>
        </div>
      </div>
    </div>
  );
};

export default Medicines;
