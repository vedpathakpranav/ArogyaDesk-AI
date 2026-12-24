import React, { useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { ShieldCheck, Stethoscope, FileText, Bot } from 'lucide-react';
import { useAuth } from '../context/AuthContext';

export default function LoginPage() {
  const { login, registerPatient } = useAuth();
  const navigate = useNavigate();

  const [mode, setMode] = useState('login'); // 'login' | 'register'
  const [form, setForm] = useState({
    username: '',
    password: '',
    fullName: '',
    email: '',
    phone: '',
    age: '',
    gender: 'Female',
    bloodGroup: 'O+',
    address: '',
  });
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState('');

  const routeAfterAuth = (role) => {
    if (role === 'DOCTOR') navigate('/doctor');
    else if (role === 'RECEPTIONIST') navigate('/receptionist');
    else navigate('/patient');
  };

  const handleSubmit = async (e) => {
    e.preventDefault();
    setLoading(true);
    setError('');
    try {
      if (mode === 'login') {
        const res = await login({ username: form.username, password: form.password });
        routeAfterAuth(res.role);
      } else {
        const res = await registerPatient({
          username: form.username,
          password: form.password,
          fullName: form.fullName,
          email: form.email || null,
          phone: form.phone,
          age: form.age ? Number(form.age) : null,
          gender: form.gender,
          bloodGroup: form.bloodGroup,
          address: form.address,
        });
        routeAfterAuth(res.role);
      }
    } catch (err) {
      setError(err.response?.data?.message || 'Authentication failed. Please check your details.');
    } finally {
      setLoading(false);
    }
  };

  const fillDemo = (username, password) => {
    setMode('login');
    setError('');
    setForm((prev) => ({ ...prev, username, password }));
  };

  return (
    <div className="auth-page">
      <div className="auth-shell">
        <div className="auth-banner">
          <div>
            <div style={{ display: 'flex', alignItems: 'center', gap: 12, marginBottom: 24 }}>
              <div className="clinic-logo-mark" style={{ width: 52, height: 52, fontSize: '1.3rem' }}>
                AC+
              </div>
              <div>
                <h2 style={{ fontSize: '1.45rem', lineHeight: 1.2 }}>Alisha Clinic</h2>
                <span style={{ color: 'var(--cream)', fontSize: '0.88rem' }}>ArogyDesk AI Management System</span>
              </div>
            </div>

            <h1 style={{ fontSize: '1.65rem', marginBottom: 14, lineHeight: 1.3 }}>
              Intelligent Clinic & Lab Report Companion
            </h1>
            <p style={{ color: 'rgba(255,255,255,0.88)', fontSize: '0.94rem', marginBottom: 24 }}>
              Securely manage appointments, extract blood & urine laboratory reports using OCR, and receive
              easy-to-understand preliminary AI summaries reviewed by Dr. Alisha.
            </p>

            <div style={{ display: 'flex', flexDirection: 'column', gap: 12, fontSize: '0.9rem' }}>
              <div style={{ display: 'flex', alignItems: 'center', gap: 10 }}>
                <FileText size={18} color="#F1E3C4" /> Single & Consolidated Multi-Report Analysis
              </div>
              <div style={{ display: 'flex', alignItems: 'center', gap: 10 }}>
                <Bot size={18} color="#F1E3C4" /> Arogya AI Assistant (English & Marathi)
              </div>
              <div style={{ display: 'flex', alignItems: 'center', gap: 10 }}>
                <Stethoscope size={18} color="#F1E3C4" /> Doctor Review & Official Clinic PDF Summaries
              </div>
              <div style={{ display: 'flex', alignItems: 'center', gap: 10 }}>
                <ShieldCheck size={18} color="#F1E3C4" /> Strict Role-Based Medical Privacy
              </div>
            </div>
          </div>

          <div
            style={{
              marginTop: 28,
              padding: 14,
              borderRadius: 12,
              backgroundColor: 'rgba(241, 227, 196, 0.14)',
              border: '1px solid rgba(241, 227, 196, 0.35)',
              fontSize: '0.82rem',
            }}
          >
            <strong style={{ color: 'var(--cream)', display: 'block', marginBottom: 8 }}>
              Quick Demo Credentials (Click to Fill):
            </strong>
            <div style={{ display: 'flex', gap: 8, flexWrap: 'wrap' }}>
              <button
                type="button"
                className="btn btn-cream btn-sm"
                onClick={() => fillDemo('dr_alisha', 'AlishaDoc@2026!')}
              >
                Doctor (Dr. Alisha)
              </button>
              <button
                type="button"
                className="btn btn-green btn-sm"
                onClick={() => fillDemo('receptionist', 'ClinicRec@2026!')}
              >
                Receptionist
              </button>
              <button
                type="button"
                className="btn btn-secondary btn-sm"
                onClick={() => fillDemo('patient01', 'ArogyaP01_Xk9#2')}
              >
                Demo Patient 01
              </button>
            </div>
          </div>
        </div>

        <div className="auth-form-panel">
          <div style={{ display: 'flex', gap: 8, marginBottom: 24 }}>
            <button
              type="button"
              className={`btn ${mode === 'login' ? 'btn-primary' : 'btn-outline'}`}
              style={{ flex: 1 }}
              onClick={() => {
                setMode('login');
                setError('');
              }}
            >
              Sign In
            </button>
            <button
              type="button"
              className={`btn ${mode === 'register' ? 'btn-primary' : 'btn-outline'}`}
              style={{ flex: 1 }}
              onClick={() => {
                setMode('register');
                setError('');
              }}
            >
              Patient Registration
            </button>
          </div>

          <h2 style={{ color: 'var(--primary-purple)', marginBottom: 6 }}>
            {mode === 'login' ? 'Welcome Back' : 'Create Patient Account'}
          </h2>
          <p style={{ color: 'var(--text-muted)', fontSize: '0.9rem', marginBottom: 20 }}>
            {mode === 'login'
              ? 'Sign in with your Doctor, Receptionist, or Patient credentials.'
              : 'Register to book appointments, upload lab reports, and chat with Arogya AI.'}
          </p>

          {error && <div className="alert alert-cream">{error}</div>}

          <form onSubmit={handleSubmit}>
            {mode === 'register' && (
              <>
                <div className="form-group">
                  <label className="form-label">Full Name *</label>
                  <input
                    className="form-control"
                    required
                    value={form.fullName}
                    onChange={(e) => setForm({ ...form, fullName: e.target.value })}
                    placeholder="e.g., Aarav Deshmukh"
                  />
                </div>

                <div className="grid-2">
                  <div className="form-group">
                    <label className="form-label">Email</label>
                    <input
                      type="email"
                      className="form-control"
                      value={form.email}
                      onChange={(e) => setForm({ ...form, email: e.target.value })}
                      placeholder="name@example.com"
                    />
                  </div>
                  <div className="form-group">
                    <label className="form-label">Phone</label>
                    <input
                      className="form-control"
                      value={form.phone}
                      onChange={(e) => setForm({ ...form, phone: e.target.value })}
                      placeholder="+91-98..."
                    />
                  </div>
                </div>

                <div className="grid-3">
                  <div className="form-group">
                    <label className="form-label">Age</label>
                    <input
                      type="number"
                      min="0"
                      max="120"
                      className="form-control"
                      value={form.age}
                      onChange={(e) => setForm({ ...form, age: e.target.value })}
                      placeholder="30"
                    />
                  </div>
                  <div className="form-group">
                    <label className="form-label">Gender</label>
                    <select
                      className="form-control"
                      value={form.gender}
                      onChange={(e) => setForm({ ...form, gender: e.target.value })}
                    >
                      <option value="Female">Female</option>
                      <option value="Male">Male</option>
                      <option value="Other">Other</option>
                    </select>
                  </div>
                  <div className="form-group">
                    <label className="form-label">Blood Group</label>
                    <select
                      className="form-control"
                      value={form.bloodGroup}
                      onChange={(e) => setForm({ ...form, bloodGroup: e.target.value })}
                    >
                      {['O+', 'O-', 'A+', 'A-', 'B+', 'B-', 'AB+', 'AB-'].map((bg) => (
                        <option key={bg} value={bg}>
                          {bg}
                        </option>
                      ))}
                    </select>
                  </div>
                </div>
              </>
            )}

            <div className="form-group">
              <label className="form-label">Username *</label>
              <input
                className="form-control"
                required
                value={form.username}
                onChange={(e) => setForm({ ...form, username: e.target.value })}
                placeholder="Enter username"
              />
            </div>

            <div className="form-group">
              <label className="form-label">Password *</label>
              <input
                type="password"
                className="form-control"
                required
                value={form.password}
                onChange={(e) => setForm({ ...form, password: e.target.value })}
                placeholder="Enter password"
              />
            </div>

            {mode === 'register' && (
              <div className="form-group">
                <label className="form-label">Address</label>
                <input
                  className="form-control"
                  value={form.address}
                  onChange={(e) => setForm({ ...form, address: e.target.value })}
                  placeholder="City, State"
                />
              </div>
            )}

            <button
              type="submit"
              className="btn btn-primary"
              style={{ width: '100%', padding: '12px', marginTop: 6 }}
              disabled={loading}
            >
              {loading ? <span className="spinner" /> : null}
              {loading
                ? 'Please wait...'
                : mode === 'login'
                ? 'Sign In to ArogyDesk AI'
                : 'Register & Continue'}
            </button>
          </form>
        </div>
      </div>
    </div>
  );
}
