import React, { useEffect, useState } from 'react';
import { KeyRound, Save, ShieldCheck, UserRound } from 'lucide-react';
import profileService from '../services/profileService';
import authService from '../services/authService';

const Profile = () => {
  const [profile,setProfile]=useState(null); const [name,setName]=useState(''); const [currentPassword,setCurrent]=useState(''); const [newPassword,setNext]=useState(''); const [message,setMessage]=useState(''); const [error,setError]=useState('');
  useEffect(()=>{profileService.get().then(p=>{setProfile(p);setName(p.name)}).catch(e=>setError(authService.handleError(e)))},[]);
  const save=async e=>{e.preventDefault();try{setError('');const p=await profileService.update(name);setProfile(p);const session=authService.getCurrentUser();authService.saveSession({token:authService.getToken(),...session,name:p.name});setMessage('Profile updated successfully.')}catch(err){setError(authService.handleError(err))}};
  const password=async e=>{e.preventDefault();try{setError('');await profileService.changePassword(currentPassword,newPassword);setCurrent('');setNext('');setMessage('Password changed successfully.')}catch(err){setError(authService.handleError(err))}};
  return <div className="page-wrap"><div className="page-header"><div><p className="eyebrow">Account security</p><h1>My Profile</h1><p>Manage your identity and sign-in password.</p></div><div className="page-badge"><ShieldCheck size={17}/> {profile?.role||'—'} access</div></div>
    {error&&<div className="alert alert-error">{error}</div>}{message&&<div className="alert alert-success">{message}</div>}
    <div className="profile-grid"><form className="content-card form-card" onSubmit={save}><div className="card-title-row"><h3><UserRound size={18}/> Profile details</h3></div><label>Full name<input value={name} onChange={e=>setName(e.target.value)} required maxLength="120"/></label><label>Email<input value={profile?.email||''} disabled/></label><label>Role<input value={profile?.role||''} disabled/></label><button className="action-btn"><Save size={16}/> Save profile</button></form>
      <form className="content-card form-card" onSubmit={password}><div className="card-title-row"><h3><KeyRound size={18}/> Change password</h3></div><label>Current password<input type="password" value={currentPassword} onChange={e=>setCurrent(e.target.value)} required/></label><label>New password<input type="password" minLength="8" value={newPassword} onChange={e=>setNext(e.target.value)} required/><small>Use at least 8 characters.</small></label><button className="action-btn"><KeyRound size={16}/> Change password</button></form></div>
  </div>;
};
export default Profile;
