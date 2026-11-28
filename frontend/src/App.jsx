import React from 'react';
import { BrowserRouter, Navigate, Route, Routes } from 'react-router-dom';
import Login from './pages/Login';
import Register from './pages/Register';
import Dashboard from './pages/Dashboard';
import Suppliers from './pages/Suppliers';
import Alerts from './pages/Alerts';
import StockTracking from './pages/StockTracking';
import Medicines from './pages/Medicines';
import MedicineForm from './pages/MedicineForm';
import InventoryCenter from './pages/InventoryCenter';
import ReorderCenter from './pages/ReorderCenter';
import Reports from './pages/Reports';
import ExpiryTracking from './pages/ExpiryTracking';
import StockMovements from './pages/StockMovements';
import Analytics from './pages/Analytics';
import Profile from './pages/Profile';
import UserManagement from './pages/UserManagement';
import BatchManagement from './pages/BatchManagement';
import Billing from './pages/Billing';
import ProtectedRoute from './components/ProtectedRoute';
import AppLayout from './components/AppLayout';
import authService from './services/authService';

function App() {
  const home = authService.isAuthenticated() ? '/dashboard' : '/login';
  return (
    <BrowserRouter>
      <Routes>
        <Route path="/login" element={<Login/>}/>
        <Route path="/register" element={<Register/>}/>
        <Route element={<ProtectedRoute><AppLayout/></ProtectedRoute>}>
          <Route path="/dashboard" element={<Dashboard/>}/>
          <Route path="/medicines" element={<Medicines/>}/>
          <Route path="/medicines/new" element={<MedicineForm/>}/>
          <Route path="/medicines/:id/edit" element={<MedicineForm/>}/>
          <Route path="/inventory" element={<InventoryCenter/>}/>
          <Route path="/stock" element={<StockTracking/>}/>
          <Route path="/batches" element={<BatchManagement/>}/>
          <Route path="/reorder" element={<ReorderCenter/>}/>
          <Route path="/billing" element={<Billing/>}/>
          <Route path="/suppliers" element={<Suppliers/>}/>
          <Route path="/alerts" element={<Alerts/>}/>
          <Route path="/expiry" element={<ExpiryTracking/>}/>
          <Route path="/movements" element={<StockMovements/>}/>
          <Route path="/analytics" element={<Analytics/>}/>
          <Route path="/reports" element={<Reports/>}/>
          <Route path="/profile" element={<Profile/>}/>
          <Route path="/users" element={<UserManagement/>}/>
        </Route>
        <Route path="/" element={<Navigate to={home} replace/>}/>
        <Route path="*" element={<Navigate to={home} replace/>}/>
      </Routes>
    </BrowserRouter>
  );
}

export default App;
