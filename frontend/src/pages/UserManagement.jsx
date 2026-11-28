import React,{useEffect,useState} from 'react';
import { KeyRound, RefreshCcw, ShieldCheck, UsersRound } from 'lucide-react';
import userService from '../services/userService';
import authService from '../services/authService';
import MetricCard from '../components/MetricCard';
import StatusBadge from '../components/StatusBadge';

const UserManagement=()=>{
 const [users,setUsers]=useState([]);const [error,setError]=useState('');const [message,setMessage]=useState('');
 const load=async()=>{try{setError('');setUsers(await userService.getAll())}catch(e){setError(authService.handleError(e))}};useEffect(()=>{load()},[]);
 const change=async(id,role)=>{try{setError('');await userService.changeRole(id,role);setMessage('User role updated. The change applies at the next sign-in.');await load()}catch(e){setError(authService.handleError(e))}};
 const reset=async x=>{if(!window.confirm(`Reset password for ${x.email}?`))return;try{const r=await userService.resetPassword(x.id);setMessage(`Temporary password for ${r.email}: ${r.temporaryPassword} — copy it now and ask the user to change it after login.`)}catch(e){setError(authService.handleError(e))}};
 return <div className="page-wrap"><div className="page-header"><div><p className="eyebrow">Administrator controls</p><h1>User & Role Management</h1><p>Assign least-privilege access to registered team members.</p></div><button className="secondary-btn" onClick={load}><RefreshCcw size={16}/> Refresh</button></div>{error&&<div className="alert alert-error">{error}</div>}{message&&<div className="alert alert-success">{message}</div>}
 <div className="metric-grid"><MetricCard title="Total Users" value={users.length} icon={UsersRound} tone="blue" subtitle="Registered accounts"/><MetricCard title="Administrators" value={users.filter(x=>x.role==='ADMIN').length} icon={ShieldCheck} tone="red" subtitle="Full system access"/><MetricCard title="Pharmacists" value={users.filter(x=>x.role==='PHARMACIST').length} icon={ShieldCheck} tone="emerald" subtitle="Clinical operations"/><MetricCard title="Staff" value={users.filter(x=>x.role==='STAFF').length} icon={ShieldCheck} tone="amber" subtitle="Read and request access"/></div>
 <div className="content-card table-card"><div className="table-scroll"><table className="data-table wide-table"><thead><tr><th>User</th><th>Email</th><th>Current role</th><th>Assign role</th><th>Password</th></tr></thead><tbody>{users.map(x=><tr key={x.id}><td><strong>{x.name}</strong></td><td>{x.email}</td><td><StatusBadge status={x.role}/></td><td><select className="compact-select" value={x.role} onChange={e=>change(x.id,e.target.value)}>{['ADMIN','PHARMACIST','STAFF'].map(r=><option key={r}>{r}</option>)}</select></td><td><button className="secondary-btn mini-btn" onClick={()=>reset(x)}><KeyRound size={14}/> Reset</button></td></tr>)}</tbody></table></div></div></div>;
};
export default UserManagement;
