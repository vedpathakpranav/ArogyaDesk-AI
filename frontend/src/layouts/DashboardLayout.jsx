import React, { useState } from 'react';
import { NavLink, useNavigate } from 'react-router-dom';
import {
  LayoutDashboard,
  Users,
  CalendarDays,
  FileUp,
  Bot,
  TrendingUp,
  FileDown,
  LogOut,
  Menu,
  X,
  ClipboardCheck,
} from 'lucide-react';
import { useAuth } from '../context/AuthContext';

export default function DashboardLayout({ title, children }) {
  const { user, logout } = useAuth();
  const navigate = useNavigate();
  const [sidebarOpen, setSidebarOpen] = useState(false);

  const handleLogout = async () => {
    await logout();
    navigate('/login');
  };

  const navByRole = {
    DOCTOR: [
      { to: '/doctor', label: 'Doctor Dashboard', icon: LayoutDashboard, end: true },
      { to: '/doctor/reports', label: 'AI Report Reviews', icon: ClipboardCheck },
      { to: '/doctor/appointments', label: 'Appointments', icon: CalendarDays },
      { to: '/doctor/patients', label: 'Patients Directory', icon: Users },
      { to: '/doctor/pdfs', label: 'Medical PDFs', icon: FileDown },
    ],
    RECEPTIONIST: [
      { to: '/receptionist', label: 'Receptionist Desk', icon: LayoutDashboard, end: true },
      { to: '/receptionist/patients', label: 'Patient Registration', icon: Users },
      { to: '/receptionist/appointments', label: 'Appointment Management', icon: CalendarDays },
    ],
    PATIENT: [
      { to: '/patient', label: 'My Dashboard', icon: LayoutDashboard, end: true },
      { to: '/patient/reports', label: 'AI Report Analysis', icon: FileUp },
      { to: '/patient/assistant', label: 'Arogya AI Assistant', icon: Bot },
      { to: '/patient/trends', label: 'My Health Trends', icon: TrendingUp },
      { to: '/patient/pdfs', label: 'Downloaded Reports', icon: FileDown },
      { to: '/patient/appointments', label: 'Appointments', icon: CalendarDays },
    ],
  };

  const links = navByRole[user?.role] || [];

  return (
    <div className="app-shell">
      <aside className={`sidebar ${sidebarOpen ? 'open' : ''}`}>
        <div className="sidebar-brand">
          <div className="clinic-logo-mark">AC+</div>
          <div>
            <div className="sidebar-brand-title">ArogyDesk AI</div>
            <div className="sidebar-brand-sub">Alisha Clinic</div>
          </div>
        </div>

        <nav className="sidebar-nav">
          {links.map((item) => {
            const Icon = item.icon;
            return (
              <NavLink
                key={item.to}
                to={item.to}
                end={item.end}
                className={({ isActive }) => `nav-item ${isActive ? 'active' : ''}`}
                onClick={() => setSidebarOpen(false)}
              >
                <Icon size={18} />
                <span>{item.label}</span>
              </NavLink>
            );
          })}
        </nav>

        <div className="sidebar-footer">
          <button
            onClick={handleLogout}
            className="btn btn-cream"
            style={{ width: '100%', justifyContent: 'center' }}
          >
            <LogOut size={16} /> Logout
          </button>
        </div>
      </aside>

      <div className="main-area">
        <header className="topbar">
          <div className="topbar-left">
            <button
              className="mobile-menu-btn"
              onClick={() => setSidebarOpen((prev) => !prev)}
              aria-label="Toggle Menu"
            >
              {sidebarOpen ? <X size={20} /> : <Menu size={20} />}
            </button>
            <h1 className="topbar-title">{title}</h1>
          </div>

          <div className="topbar-right">
            <div className="user-pill">
              <span style={{ fontWeight: 600, fontSize: '0.9rem' }}>{user?.fullName}</span>
              <span className="role-chip">{user?.role}</span>
            </div>
          </div>
        </header>

        <main className="page-content">{children}</main>
      </div>
    </div>
  );
}
