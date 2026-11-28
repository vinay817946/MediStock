import React, { useEffect, useState } from 'react';
import { ArrowLeft, Save, Pill, Sparkles } from 'lucide-react';
import { useNavigate, useParams } from 'react-router-dom';
import medicineService from '../services/medicineService';
import authService from '../services/authService';

const empty = { name: '', category: '', manufacturer: '', description: '', price: '', reorderLevel: '' };

const MedicineForm = () => {
  const { id } = useParams();
  const navigate = useNavigate();
  const editing = Boolean(id);
  const [form, setForm] = useState(empty);
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState('');

  useEffect(() => {
    if (!editing) return;
    medicineService.getById(id).then(m => setForm({
      name: m.name || '', category: m.category || '', manufacturer: m.manufacturer || '',
      description: m.description || '', price: m.price ?? '', reorderLevel: m.reorderLevel ?? ''
    })).catch(err => setError(authService.handleError(err)));
  }, [editing, id]);

  const change = e => setForm(prev => ({ ...prev, [e.target.name]: e.target.value }));

  const submit = async e => {
    e.preventDefault();
    if (!form.name.trim() || !form.category.trim() || !form.manufacturer.trim() || Number(form.price) < 0 || Number(form.reorderLevel) < 0) {
      setError('Please enter valid medicine details.'); return;
    }
    try {
      setLoading(true); setError('');
      const payload = { ...form, price: Number(form.price), reorderLevel: Number(form.reorderLevel) };
      if (editing) await medicineService.update(id, payload); else await medicineService.create(payload);
      navigate('/medicines', { replace: true });
    } catch (err) { setError(authService.handleError(err)); }
    finally { setLoading(false); }
  };

  return <div className="page-wrap narrow-page">
    <div className="page-header">
      <div><p className="eyebrow">Medicine master</p><h1>{editing ? 'Edit Medicine' : 'Add Medicine'}</h1><p>{editing ? 'Update the medicine master record.' : 'Create a clean master record before linking stock.'}</p></div>
      <button className="secondary-btn" onClick={() => navigate('/medicines')}><ArrowLeft size={16}/> Back</button>
    </div>
    {error && <div className="alert alert-error">{error}</div>}
    <div className="content-card form-card-pro">
      <div className="form-hero"><div className="form-hero-icon"><Pill size={26}/></div><div><h3>Medicine identity</h3><p>Keep names, categories and manufacturer details consistent for clean inventory reports.</p></div></div>
      <form className="form-grid form-grid-pro" onSubmit={submit}>
        <label>Medicine name<input name="name" value={form.name} onChange={change} placeholder="e.g. Paracetamol 500mg" required /></label>
        <label>Category<input name="category" value={form.category} onChange={change} placeholder="e.g. Analgesic" required /></label>
        <label>Manufacturer<input name="manufacturer" value={form.manufacturer} onChange={change} placeholder="e.g. Cipla" required /></label>
        <label>Unit price (₹)<input type="number" step="0.01" min="0" name="price" value={form.price} onChange={change} required /></label>
        <label>Reorder level<input type="number" min="0" name="reorderLevel" value={form.reorderLevel} onChange={change} required /></label>
        <label className="span-2">Description<textarea name="description" value={form.description} onChange={change} rows="4" placeholder="Dosage form, strength, storage notes or a concise description..." /></label>
        <div className="span-2 info-strip"><Sparkles size={16}/><span>Tip: the reorder level is used by inventory logic to determine LOW_STOCK status.</span></div>
        <div className="modal-actions"><button type="button" className="secondary-btn" onClick={() => navigate('/medicines')}>Cancel</button><button className="action-btn" disabled={loading}><Save size={16}/>{loading ? 'Saving...' : editing ? 'Save changes' : 'Create medicine'}</button></div>
      </form>
    </div>
  </div>;
};

export default MedicineForm;
