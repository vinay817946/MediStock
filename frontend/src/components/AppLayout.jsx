import React, { useEffect, useRef, useState } from 'react';
import { NavLink, Outlet, useNavigate } from 'react-router-dom';
import { Activity, LayoutDashboard, Truck, BellRing, LogOut, ShieldCheck, Boxes, Pill, ClipboardList, BarChart3, PackageSearch, CalendarClock, History, UserRound, UsersRound, PackagePlus, Receipt, X, AlertTriangle } from 'lucide-react';
import authService from '../services/authService';
import alertService from '../services/alertService';

const nav = [
  ['/dashboard', LayoutDashboard, 'Dashboard'],
  ['/medicines', Pill, 'Medicines'],
  ['/inventory', Boxes, 'Inventory'],
  ['/stock', PackageSearch, 'Stock Tracking'],
  ['/batches', PackagePlus, 'Batch Management', ['ADMIN','PHARMACIST']],
  ['/expiry', CalendarClock, 'Expiry Tracking'],
  ['/movements', History, 'Stock History'],
  ['/reorder', ClipboardList, 'Reorder Center'],
  ['/billing', Receipt, 'Billing'],
  ['/suppliers', Truck, 'Suppliers'],
  ['/alerts', BellRing, 'Alerts'],
  ['/analytics', BarChart3, 'Analytics'],
  ['/reports', BarChart3, 'Reports'],
  ['/profile', UserRound, 'My Profile'],
  ['/users', UsersRound, 'Users & Roles', ['ADMIN']],
];


const NotificationCenter = ({ navigate }) => {
  const [alerts, setAlerts] = useState([]);
  const [toasts, setToasts] = useState([]);
  const [open, setOpen] = useState(false);
  const knownIds = useRef(null);

  useEffect(() => {
    let active = true;
    const poll = async () => {
      try {
        const latest = await alertService.getAll({ status: 'OPEN' });
        if (!active) return;
        const current = Array.isArray(latest) ? latest : [];
        if (knownIds.current === null) {
          knownIds.current = new Set(current.map(item => item.id));
        } else {
          const fresh = current.filter(item => !knownIds.current.has(item.id));
          knownIds.current = new Set(current.map(item => item.id));
          if (fresh.length) {
            const incoming = fresh.slice(0, 3);
            setToasts(previous => [...incoming, ...previous].slice(0, 4));
            incoming.forEach(item => {
              window.setTimeout(() => {
                setToasts(previous => previous.filter(toast => toast.id !== item.id));
              }, 9000);
            });
          }
        }
        setAlerts(current);
      } catch {
        // Keep the application usable when the notification poll is temporarily offline.
      }
    };
    poll();
    const timer = window.setInterval(poll, 25000);
    return () => { active = false; window.clearInterval(timer); };
  }, []);

  const goToAlerts = () => { setOpen(false); setToasts([]); navigate('/alerts'); };
  const dismiss = id => setToasts(previous => previous.filter(item => item.id !== id));

  return <>
    <div className="notification-center no-print">
      <button className="notification-bell" onClick={() => setOpen(value => !value)} aria-label={`Open notifications, ${alerts.length} open alerts`}>
        <BellRing size={19}/>{alerts.length > 0 && <span>{alerts.length > 99 ? '99+' : alerts.length}</span>}
      </button>
      {open && <div className="notification-panel">
        <div className="notification-panel-head"><div><strong>Notifications</strong><small>{alerts.length} open alerts</small></div><button onClick={() => setOpen(false)} aria-label="Close notifications"><X size={16}/></button></div>
        {alerts.length === 0 ? <div className="notification-empty">You are all caught up.</div> : alerts.slice(0, 8).map(item => <button className="notification-row" key={item.id} onClick={goToAlerts}>
          <span className={`notification-dot ${item.severity === 'CRITICAL' ? 'critical' : 'warning'}`}/><span><strong>{item.title}</strong><small>{item.message || item.medicineName || 'Open inventory alert'}</small></span>
        </button>)}
        <button className="notification-view-all" onClick={goToAlerts}>View all alerts</button>
      </div>}
    </div>
    <div className="notification-toasts no-print" aria-live="polite">
      {toasts.map(item => <div className={`notification-toast ${item.severity === 'CRITICAL' ? 'critical' : 'warning'}`} key={item.id}>
        <div className="notification-toast-icon"><AlertTriangle size={18}/></div>
        <button className="notification-toast-body" onClick={goToAlerts}><strong>{item.title}</strong><span>{item.message || item.medicineName || 'A new inventory alert was created.'}</span><small>Open alert details</small></button>
        <button className="notification-dismiss" onClick={() => dismiss(item.id)} aria-label="Dismiss notification"><X size={15}/></button>
      </div>)}
    </div>
  </>;
};

const AppLayout = () => {
  const navigate = useNavigate();
  const user = authService.getCurrentUser();
  const logout = () => { authService.logout(); navigate('/login', { replace: true }); };

  return (
    <div className="app-shell">
      <aside className="app-sidebar">
        <div className="app-brand"><div className="app-brand-icon"><Activity size={22}/></div><div>Medi<span>Stock</span><small>Inventory Intelligence</small></div></div>
        <div className="role-chip"><ShieldCheck size={15}/> {user?.role || 'USER'}</div>
        <nav className="side-nav">
          {nav.filter(([, , , roles]) => !roles || roles.includes(user?.role)).map(([to, Icon, label]) => <NavLink key={to} to={to} className={({isActive}) => `side-link ${isActive?'active':''}`}><Icon size={18}/><span>{label}</span></NavLink>)}
        </nav>
        <div className="sidebar-status"><span className="status-dot"/> PostgreSQL · API connected</div>
        <div className="sidebar-user"><div className="sidebar-user-details"><strong>{user?.name || 'MediStock User'}</strong><small title={user?.email}>{user?.email}</small></div><button className="logout-btn" onClick={logout} aria-label="Logout from MediStock"><LogOut size={16}/> Logout</button></div>
      </aside>
      <main className="app-main"><NotificationCenter navigate={navigate}/><Outlet/></main>
    </div>
  );
};

export default AppLayout;
