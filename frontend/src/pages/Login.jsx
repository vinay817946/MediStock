import React, { useEffect, useState } from 'react';
import { Link, useLocation, useNavigate } from 'react-router-dom';
import { Mail, Lock, Eye, EyeOff, Activity, ShieldCheck, CheckCircle2, AlertCircle, ArrowRight } from 'lucide-react';
import authService from '../services/authService';

const Login = () => {
  const location = useLocation();
  const navigate = useNavigate();

  const [formData, setFormData] = useState({
    email: '',
    password: '',
  });

  const [errors, setErrors] = useState({});
  const [showPassword, setShowPassword] = useState(false);
  const [isLoading, setIsLoading] = useState(false);
  const [apiError, setApiError] = useState('');
  const [apiSuccess, setApiSuccess] = useState(location.state?.successMessage || '');
  const googleEnabled = String(import.meta.env.VITE_GOOGLE_OAUTH_ENABLED || '').toLowerCase() === 'true';
  const apiBase = import.meta.env.VITE_API_BASE_URL ?? 'http://localhost:8082';

  useEffect(() => {
    const params = new URLSearchParams(window.location.hash.replace(/^#/, ''));
    const token = params.get('oauth_token');
    if (token) {
      authService.saveSession({ token, id: params.get('id'), name: params.get('name'), email: params.get('email'), role: params.get('role') });
      window.history.replaceState(null, '', '/login');
      navigate('/dashboard', { replace: true });
    } else if (params.get('oauth_error')) setApiError(params.get('oauth_error'));
  }, [navigate]);

  const handleChange = (e) => {
    const { name, value } = e.target;
    setFormData((prev) => ({
      ...prev,
      [name]: value,
    }));

    if (errors[name]) {
      setErrors((prev) => ({
        ...prev,
        [name]: '',
      }));
    }

    if (apiError) setApiError('');
  };

  const validate = () => {
    const newErrors = {};
    const emailRegex = /^[^\s@]+@[^\s@]+\.[^\s@]+$/;

    if (!formData.email.trim()) {
      newErrors.email = 'Email is required.';
    } else if (!emailRegex.test(formData.email.trim())) {
      newErrors.email = 'Please enter a valid email address.';
    }

    if (!formData.password) {
      newErrors.password = 'Password is required.';
    }

    setErrors(newErrors);
    return Object.keys(newErrors).length === 0;
  };

  const handleSubmit = async (e) => {
    e.preventDefault();
    setApiError('');
    setApiSuccess('');

    if (!validate()) {
      return;
    }

    setIsLoading(true);

    try {
      await authService.login({
        email: formData.email.trim(),
        password: formData.password,
      });

      setApiSuccess('Login successful!');
      navigate('/dashboard', { replace: true });
    } catch (err) {
      const message = authService.handleError(err);
      setApiError(message);
    } finally {
      setIsLoading(false);
    }
  };

  return (
    <div className="auth-wrapper">
      <div className="auth-banner">
        <div className="banner-header">
          <div className="banner-brand">
            <div className="brand-icon-box">
              <Activity size={26} strokeWidth={2.5} />
            </div>
            <span className="brand-name">Medi<span>Stock</span></span>
          </div>
        </div>

        <div className="banner-content">
          <div className="banner-pill">
            <ShieldCheck size={16} />
            Healthcare Inventory Portal
          </div>
          <h1 className="banner-heading">
            Precision Management for Pharmacy & Medical Supplies.
          </h1>
          <p className="banner-description">
            Sign in to securely access clinical stock levels, track pharmaceutical shipments, and streamline inventory operations.
          </p>

          <div className="banner-features">
            <div className="feature-item">
              <div className="feature-icon-wrapper">
                <ShieldCheck size={16} />
              </div>
              <div className="feature-text">
                <h4>Role-Based Access</h4>
                <p>Protected operations tailored for Administrators, Pharmacists, and Staff.</p>
              </div>
            </div>

            <div className="feature-item">
              <div className="feature-icon-wrapper">
                <Activity size={16} />
              </div>
              <div className="feature-text">
                <h4>Real-Time Sync</h4>
                <p>Centralized ledger for all medicinal batches, stock orders, and logs.</p>
              </div>
            </div>
          </div>
        </div>

        <div className="banner-footer">
          <span>&copy; {new Date().getFullYear()} MediStock System</span>
          <span>Enterprise Healthcare Edition</span>
        </div>
      </div>

      <div className="auth-form-section">
        <div className="auth-card">
          <div className="mobile-brand">
            <div className="mobile-brand-icon">
              <Activity size={20} strokeWidth={2.5} />
            </div>
            <span className="mobile-brand-name">Medi<span>Stock</span></span>
          </div>

          <div className="form-header">
            <h2 className="form-title">Welcome Back</h2>
            <p className="form-subtitle">Enter your credentials to access your account</p>
          </div>

          {apiSuccess && (
            <div className="alert alert-success" role="alert">
              <CheckCircle2 size={18} className="alert-icon" />
              <div>{apiSuccess}</div>
            </div>
          )}

          {apiError && (
            <div className="alert alert-error" role="alert">
              <AlertCircle size={18} className="alert-icon" />
              <div>{apiError}</div>
            </div>
          )}

          <form onSubmit={handleSubmit} noValidate>
            <div className="form-group">
              <label htmlFor="login-email" className="form-label">
                Email Address
              </label>
              <div className="input-container">
                <span className="input-icon-left">
                  <Mail size={18} />
                </span>
                <input
                  id="login-email"
                  type="email"
                  name="email"
                  className={`input-field ${errors.email ? 'input-error' : ''}`}
                  placeholder="name@hospital.com"
                  value={formData.email}
                  onChange={handleChange}
                  disabled={isLoading}
                  autoComplete="email"
                />
              </div>
              {errors.email && (
                <div className="error-message">
                  <AlertCircle size={14} />
                  <span>{errors.email}</span>
                </div>
              )}
            </div>

            <div className="form-group">
              <label htmlFor="login-password" className="form-label">
                Password
              </label>
              <div className="input-container">
                <span className="input-icon-left">
                  <Lock size={18} />
                </span>
                <input
                  id="login-password"
                  type={showPassword ? 'text' : 'password'}
                  name="password"
                  className={`input-field ${errors.password ? 'input-error' : ''}`}
                  placeholder="Enter your password"
                  value={formData.password}
                  onChange={handleChange}
                  disabled={isLoading}
                  autoComplete="current-password"
                />
                <button
                  type="button"
                  className="input-icon-btn"
                  onClick={() => setShowPassword((prev) => !prev)}
                  aria-label={showPassword ? 'Hide password' : 'Show password'}
                  tabIndex={-1}
                >
                  {showPassword ? <EyeOff size={18} /> : <Eye size={18} />}
                </button>
              </div>
              {errors.password && (
                <div className="error-message">
                  <AlertCircle size={14} />
                  <span>{errors.password}</span>
                </div>
              )}
            </div>

            <button
              type="submit"
              className="btn-primary"
              id="login-submit-btn"
              disabled={isLoading}
            >
              {isLoading ? (
                <>
                  <div className="spinner spinner-sm"></div>
                  <span>Signing In...</span>
                </>
              ) : (
                <>
                  <span>Sign In</span>
                  <ArrowRight size={18} />
                </>
              )}
            </button>
          </form>

          {googleEnabled && <><div className="auth-divider"><span>or</span></div><a className="oauth-btn" href={`${apiBase}/oauth2/authorization/google`}><ShieldCheck size={18}/> Continue with Google</a></>}

          <div className="form-footer">
            Don't have an account?{' '}
            <Link to="/register" className="auth-link">
              Create an account
            </Link>
          </div>
        </div>
      </div>
    </div>
  );
};

export default Login;
