import React, { useEffect, useMemo, useState } from 'react';
import {
  Search, Plus, Minus, Trash2, Receipt, Printer, RefreshCcw,
  ShoppingCart, IndianRupee, CheckCircle2, X, ClipboardList
} from 'lucide-react';
import stockService from '../services/stockService';
import medicineService from '../services/medicineService';
import billingService from '../services/billingService';
import authService from '../services/authService';
import MetricCard from '../components/MetricCard';

const money = value => `₹${Number(value || 0).toLocaleString('en-IN', { minimumFractionDigits: 2, maximumFractionDigits: 2 })}`;
const today = () => new Date().toLocaleDateString('en-IN');

const Billing = () => {
  const [stock, setStock] = useState([]);
  const [medicines, setMedicines] = useState([]);
  const [bills, setBills] = useState([]);
  const [cart, setCart] = useState([]);
  const [search, setSearch] = useState('');
  const [customerName, setCustomerName] = useState('');
  const [customerPhone, setCustomerPhone] = useState('');
  const [paymentMethod, setPaymentMethod] = useState('CASH');
  const [discountPercent, setDiscountPercent] = useState('0');
  const [taxPercent, setTaxPercent] = useState('0');
  const [notes, setNotes] = useState('');
  const [receipt, setReceipt] = useState(null);
  const [error, setError] = useState('');
  const [message, setMessage] = useState('');
  const [loading, setLoading] = useState(false);
  const [saving, setSaving] = useState(false);

  const load = async () => {
    try {
      setLoading(true);
      setError('');
      const [stockRows, medicineRows, billRows] = await Promise.all([
        stockService.getAll(), medicineService.getAll(), billingService.getAll()
      ]);
      setStock(stockRows || []);
      setMedicines(medicineRows || []);
      setBills(billRows || []);
    } catch (err) {
      setError(authService.handleError(err));
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => { load(); }, []);

  const priceByName = useMemo(() => new Map(
    medicines.map(m => [String(m.name || '').trim().toLowerCase(), Number(m.price || 0)])
  ), [medicines]);

  const catalogue = useMemo(() => stock
    .filter(item => Number(item.quantity) > 0)
    .filter(item => !item.expiryDate || new Date(`${item.expiryDate}T23:59:59`) >= new Date())
    .map(item => ({
      ...item,
      salePrice: priceByName.has(String(item.medicineName || '').trim().toLowerCase())
        ? priceByName.get(String(item.medicineName || '').trim().toLowerCase())
        : Number(item.unitPrice || 0),
    }))
    .filter(item => `${item.medicineName} ${item.medicineCode} ${item.batchNumber || ''}`.toLowerCase().includes(search.toLowerCase()))
    .sort((a, b) => a.medicineName.localeCompare(b.medicineName)), [stock, priceByName, search]);

  const totals = useMemo(() => {
    const subtotal = cart.reduce((sum, item) => sum + item.salePrice * item.quantity, 0);
    const discount = subtotal * Math.min(100, Math.max(0, Number(discountPercent) || 0)) / 100;
    const taxable = subtotal - discount;
    const tax = taxable * Math.min(100, Math.max(0, Number(taxPercent) || 0)) / 100;
    return { subtotal, discount, taxable, tax, grand: taxable + tax };
  }, [cart, discountPercent, taxPercent]);

  const addToCart = item => {
    setError(''); setMessage('');
    const existing = cart.find(row => row.stockItemId === item.id);
    if (existing) {
      if (existing.quantity >= item.quantity) {
        setError(`Only ${item.quantity} ${item.unit || 'units'} available for ${item.medicineName}.`);
        return;
      }
      setCart(current => current.map(row => row.stockItemId === item.id ? { ...row, quantity: row.quantity + 1 } : row));
      return;
    }
    if (!Number.isFinite(item.salePrice) || item.salePrice <= 0) {
      setError(`Set a selling price greater than zero for ${item.medicineName} in the medicine catalogue.`);
      return;
    }
    setCart(current => [...current, {
      stockItemId: item.id,
      medicineName: item.medicineName,
      medicineCode: item.medicineCode,
      batchNumber: item.batchNumber,
      unit: item.unit,
      available: item.quantity,
      salePrice: item.salePrice,
      quantity: 1,
    }]);
  };

  const updateQuantity = (stockItemId, raw) => {
    const quantity = Number(raw);
    if (!Number.isInteger(quantity) || quantity < 1) return;
    setCart(current => current.map(item => item.stockItemId === stockItemId
      ? { ...item, quantity: Math.min(quantity, item.available) }
      : item));
  };

  const removeFromCart = stockItemId => setCart(current => current.filter(item => item.stockItemId !== stockItemId));

  const createBill = async event => {
    event.preventDefault();
    if (!cart.length) { setError('Add at least one medicine to the bill.'); return; }
    if (Number(discountPercent) < 0 || Number(discountPercent) > 100 || Number(taxPercent) < 0 || Number(taxPercent) > 100) {
      setError('Discount and tax must be between 0 and 100 percent.'); return;
    }
    try {
      setSaving(true); setError(''); setMessage('');
      const saved = await billingService.create({
        items: cart.map(item => ({ stockItemId: item.stockItemId, quantity: item.quantity })),
        customerName: customerName.trim() || null,
        customerPhone: customerPhone.trim() || null,
        paymentMethod,
        discountPercent: Number(discountPercent || 0),
        taxPercent: Number(taxPercent || 0),
        notes: notes.trim() || null,
      });
      setReceipt(saved);
      setMessage(`Bill ${saved.billNumber} saved. Stock, inventory and stock movement records have been updated.`);
      setCart([]); setCustomerName(''); setCustomerPhone(''); setDiscountPercent('0'); setTaxPercent('0'); setNotes('');
      await load();
    } catch (err) {
      setError(authService.handleError(err));
    } finally {
      setSaving(false);
    }
  };

  const openReceipt = async bill => {
    try {
      setError('');
      const fullBill = await billingService.getById(bill.id);
      setReceipt(fullBill);
    } catch (err) { setError(authService.handleError(err)); }
  };

  const totalSales = bills.reduce((sum, bill) => sum + Number(bill.grandTotal || 0), 0);
  const printReceipt = () => window.print();

  return <div className="page-wrap billing-page">
    <div className="page-header">
      <div><p className="eyebrow">Point of sale · Inventory-linked sales</p><h1>Billing & Receipts</h1><p>Create customer bills, deduct medicine batches and print a compact receipt on your thermal printer.</p></div>
      <button className="secondary-btn" onClick={load} disabled={loading}><RefreshCcw size={16}/> Refresh</button>
    </div>
    {error && <div className="alert alert-error">{error}</div>}
    {message && <div className="alert alert-success"><CheckCircle2 size={16}/>{message}</div>}

    <div className="metric-grid">
      <MetricCard title="Bills recorded" value={bills.length} icon={Receipt} tone="blue" subtitle="Latest 100 transactions"/>
      <MetricCard title="Sales total" value={money(totalSales)} icon={IndianRupee} tone="emerald" subtitle="From listed bills"/>
      <MetricCard title="Cart items" value={cart.reduce((sum, item) => sum + item.quantity, 0)} icon={ShoppingCart} tone="amber" subtitle="Units ready to bill"/>
    </div>

    <div className="billing-layout">
      <section className="content-card billing-catalogue">
        <div className="billing-section-heading"><div><h3>Medicine catalogue</h3><p>Select a batch with available, unexpired stock.</p></div><span className="table-result-count">{catalogue.length} available</span></div>
        <div className="billing-search"><Search size={17}/><input value={search} onChange={e => setSearch(e.target.value)} placeholder="Search medicine, code or batch..."/></div>
        <div className="billing-product-list">
          {catalogue.length === 0 ? <div className="empty-state"><ShoppingCart size={24}/><strong>No saleable stock found</strong><span>Try another search or check inventory quantities and expiry dates.</span></div> : catalogue.map(item => (
            <div className="billing-product-row" key={item.id}>
              <div className="billing-product-info"><strong>{item.medicineName}</strong><span>{item.medicineCode} · Batch {item.batchNumber || '—'}</span><small>{item.quantity} {item.unit || 'units'} available · Expires {item.expiryDate || 'not recorded'}</small></div>
              <div className="billing-product-action"><strong>{item.salePrice > 0 ? money(item.salePrice) : "Price missing"}</strong><button className="mini-btn" disabled={item.salePrice <= 0} onClick={() => addToCart(item)} title="Add to bill"><Plus size={16}/> Add</button></div>
            </div>
          ))}
        </div>
      </section>

      <section className="content-card billing-checkout">
        <div className="billing-section-heading"><div><h3>Current bill</h3><p>Enter customer and payment details.</p></div><span className="cart-count"><ShoppingCart size={14}/>{cart.length}</span></div>
        <div className="billing-cart-list">
          {cart.length === 0 ? <div className="billing-cart-empty"><ShoppingCart size={24}/><strong>Your bill is empty</strong><span>Add medicines from the catalogue.</span></div> : cart.map(item => (
            <div className="billing-cart-row" key={item.stockItemId}>
              <div className="billing-cart-main"><strong>{item.medicineName}</strong><small>{item.batchNumber || 'No batch'} · {money(item.salePrice)} / {item.unit || 'unit'}</small></div>
              <div className="billing-qty-control">
                <button type="button" onClick={() => updateQuantity(item.stockItemId, item.quantity - 1)} disabled={item.quantity <= 1} aria-label="Decrease quantity"><Minus size={13}/></button>
                <input aria-label={`Quantity for ${item.medicineName}`} type="number" min="1" max={item.available} value={item.quantity} onChange={e => updateQuantity(item.stockItemId, e.target.value)}/>
                <button type="button" onClick={() => updateQuantity(item.stockItemId, item.quantity + 1)} disabled={item.quantity >= item.available} aria-label="Increase quantity"><Plus size={13}/></button>
              </div>
              <strong className="billing-line-total">{money(item.salePrice * item.quantity)}</strong>
              <button type="button" className="billing-remove" onClick={() => removeFromCart(item.stockItemId)} title="Remove item"><Trash2 size={15}/></button>
            </div>
          ))}
        </div>

        <form onSubmit={createBill} className="billing-form">
          <div className="billing-fields">
            <label>Customer name <input value={customerName} onChange={e => setCustomerName(e.target.value)} placeholder="Walk-in customer" maxLength="120"/></label>
            <label>Phone number <input value={customerPhone} onChange={e => setCustomerPhone(e.target.value)} placeholder="Optional" maxLength="24"/></label>
            <label>Payment method <select value={paymentMethod} onChange={e => setPaymentMethod(e.target.value)}><option value="CASH">Cash</option><option value="UPI">UPI</option><option value="CARD">Card</option><option value="OTHER">Other</option></select></label>
            <label>Discount (%) <input type="number" min="0" max="100" step="0.01" value={discountPercent} onChange={e => setDiscountPercent(e.target.value)}/></label>
            <label>Tax / GST (%) <input type="number" min="0" max="100" step="0.01" value={taxPercent} onChange={e => setTaxPercent(e.target.value)}/><small>Enter the applicable rate; default is 0%.</small></label>
            <label>Note <input value={notes} onChange={e => setNotes(e.target.value)} placeholder="Optional note" maxLength="500"/></label>
          </div>
          <div className="billing-totals">
            <div><span>Subtotal</span><strong>{money(totals.subtotal)}</strong></div>
            <div><span>Discount ({Number(discountPercent || 0)}%)</span><strong>− {money(totals.discount)}</strong></div>
            <div><span>Taxable amount</span><strong>{money(totals.taxable)}</strong></div>
            <div><span>Tax ({Number(taxPercent || 0)}%)</span><strong>{money(totals.tax)}</strong></div>
            <div className="grand-total"><span>Grand total</span><strong>{money(totals.grand)}</strong></div>
          </div>
          <button className="action-btn full-btn billing-submit" disabled={saving || cart.length === 0} type="submit"><Receipt size={17}/>{saving ? 'Saving bill...' : 'Save bill & create receipt'}</button>
          <p className="billing-save-note">Saving a bill deducts quantities from stock and records each deduction in Stock History.</p>
        </form>
      </section>
    </div>

    <section className="content-card billing-history">
      <div className="billing-section-heading"><div><h3>Recent bills</h3><p>Saved receipts and transaction history.</p></div><span className="table-result-count">{bills.length} records</span></div>
      <div className="table-scroll"><table className="data-table"><thead><tr><th>Bill</th><th>Customer</th><th>Date</th><th>Payment</th><th>Items</th><th>Total</th><th>Receipt</th></tr></thead><tbody>
        {bills.length === 0 ? <tr><td colSpan="7" className="empty-cell"><ClipboardList size={22}/> No bills recorded yet.</td></tr> : bills.map(bill => <tr key={bill.id}>
          <td><strong>{bill.billNumber}</strong><small>By {bill.billedBy || '—'}</small></td>
          <td>{bill.customerName || 'Walk-in'}<small>{bill.customerPhone || ''}</small></td>
          <td>{bill.createdAt ? new Date(bill.createdAt).toLocaleString('en-IN') : '—'}</td>
          <td>{bill.paymentMethod}</td>
          <td>{bill.items?.reduce((sum, row) => sum + row.quantity, 0) || 0} units</td>
          <td><strong>{money(bill.grandTotal)}</strong></td>
          <td><button className="mini-btn" onClick={() => openReceipt(bill)}><Printer size={14}/> View / Print</button></td>
        </tr>)}
      </tbody></table></div>
    </section>

    {receipt && <div className="receipt-overlay" role="dialog" aria-modal="true" aria-label="Receipt preview">
      <div className="receipt-dialog">
        <div className="receipt-controls"><div><strong>Receipt preview</strong><small>{receipt.billNumber}</small></div><div><button className="action-btn" onClick={printReceipt}><Printer size={16}/> Print receipt</button><button className="close-icon-btn" onClick={() => setReceipt(null)} aria-label="Close receipt"><X size={18}/></button></div></div>
        <div id="receipt-print" className="receipt-paper">
          <div className="receipt-center"><h2>MediStock</h2><p>MEDICINE SALES RECEIPT</p><span>--------------------------------</span></div>
          <div className="receipt-meta"><div><span>Bill</span><strong>{receipt.billNumber}</strong></div><div><span>Date</span><strong>{receipt.createdAt ? new Date(receipt.createdAt).toLocaleString('en-IN') : today()}</strong></div><div><span>Customer</span><strong>{receipt.customerName || 'Walk-in customer'}</strong></div>{receipt.customerPhone && <div><span>Phone</span><strong>{receipt.customerPhone}</strong></div>}<div><span>Payment</span><strong>{receipt.paymentMethod}</strong></div></div>
          <div className="receipt-dash">--------------------------------</div>
          <div className="receipt-items">{receipt.items?.map(row => <div className="receipt-item" key={row.id}><strong>{row.medicineName}</strong><span>{row.quantity} x {money(row.unitPrice)} = {money(row.lineSubtotal)}</span>{row.batchNumber && <small>Batch: {row.batchNumber}</small>}</div>)}</div>
          <div className="receipt-dash">--------------------------------</div>
          <div className="receipt-total-row"><span>Subtotal</span><strong>{money(receipt.subtotal)}</strong></div>
          <div className="receipt-total-row"><span>Discount ({receipt.discountPercent}%)</span><strong>-{money(receipt.discountAmount)}</strong></div>
          <div className="receipt-total-row"><span>Taxable amount</span><strong>{money(receipt.taxableAmount)}</strong></div>
          <div className="receipt-total-row"><span>Tax ({receipt.taxPercent}%)</span><strong>{money(receipt.taxAmount)}</strong></div>
          <div className="receipt-total-row receipt-grand"><span>TOTAL</span><strong>{money(receipt.grandTotal)}</strong></div>
          <div className="receipt-center receipt-footer"><p>Thank you for your purchase!</p><small>Billed by: {receipt.billedBy}</small><small>Keep this receipt for your records.</small></div>
        </div>
      </div>
    </div>}
  </div>;
};

export default Billing;
