import React, { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import {
  FileUp,
  Bot,
  TrendingUp,
  FileDown,
  CalendarDays,
  UserCheck,
  Sparkles,
} from 'lucide-react';
import DashboardLayout from '../layouts/DashboardLayout';
import StatusBadge from '../components/StatusBadge';
import AnalysisDetailModal from '../components/AnalysisDetailModal';
import { appointmentApi, patientApi, pdfApi, reportApi } from '../services/api';
import { useAuth } from '../context/AuthContext';

export default function PatientDashboardPage() {
  const { user } = useAuth();
  const [profile, setProfile] = useState(null);
  const [appointments, setAppointments] = useState([]);
  const [reports, setReports] = useState([]);
  const [analyses, setAnalyses] = useState([]);
  const [pdfs, setPdfs] = useState([]);
  const [selectedAnalysis, setSelectedAnalysis] = useState(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  useEffect(() => {
    const load = async () => {
      setLoading(true);
      try {
        const [patList, appts, reps, anas, pdfList] = await Promise.all([
          patientApi.list(),
          appointmentApi.list(),
          reportApi.list(),
          reportApi.listAnalyses(),
          pdfApi.list(),
        ]);
        setProfile(patList[0] || null);
        setAppointments(appts);
        setReports(reps);
        setAnalyses(anas);
        setPdfs(pdfList);
      } catch (err) {
        setError(err.response?.data?.message || 'Unable to load your dashboard.');
      } finally {
        setLoading(false);
      }
    };
    load();
  }, []);

  const upcomingAppointments = appointments.filter((a) => ['PENDING', 'CONFIRMED'].includes(a.status));

  return (
    <DashboardLayout title="Patient Portal – Alisha Clinic">
      {error && <div className="alert alert-cream">{error}</div>}

      {/* Welcome Banner */}
      <div
        className="card"
        style={{
          backgroundColor: 'var(--primary-purple)',
          color: '#ffffff',
          marginBottom: 22,
          display: 'flex',
          justifyContent: 'space-between',
          alignItems: 'center',
          flexWrap: 'wrap',
          gap: 16,
        }}
      >
        <div>
          <span className="badge badge-cream" style={{ marginBottom: 8 }}>
            Patient ID: {profile?.patientCode || user?.patientCode || 'Registered Patient'}
          </span>
          <h2 style={{ fontSize: '1.5rem', marginBottom: 4 }}>
            Welcome, {profile?.fullName || user?.fullName}
          </h2>
          <p style={{ color: 'rgba(255,255,255,0.88)', fontSize: '0.94rem' }}>
            Upload your blood or urine lab reports to get preliminary AI explanations, track health trends, and download official Alisha Clinic summaries.
          </p>
        </div>
        <div style={{ display: 'flex', gap: 10, flexWrap: 'wrap' }}>
          <Link to="/patient/reports" className="btn btn-cream">
            <FileUp size={17} /> Upload Medical Reports
          </Link>
          <Link to="/patient/assistant" className="btn btn-green">
            <Bot size={17} /> Ask Arogya AI
          </Link>
        </div>
      </div>

      {/* Quick Feature Stats */}
      <div className="stats-grid">
        <div className="stat-card">
          <div>
            <div className="stat-label">Upcoming Appointments</div>
            <div className="stat-value">{upcomingAppointments.length}</div>
          </div>
          <div className="stat-icon"><CalendarDays size={22} /></div>
        </div>
        <div className="stat-card accent-green">
          <div>
            <div className="stat-label">My Uploaded Reports</div>
            <div className="stat-value">{reports.length}</div>
          </div>
          <div className="stat-icon"><FileUp size={22} /></div>
        </div>
        <div className="stat-card">
          <div>
            <div className="stat-label">AI Medical Summaries</div>
            <div className="stat-value">{analyses.length}</div>
          </div>
          <div className="stat-icon"><Sparkles size={22} /></div>
        </div>
        <div className="stat-card accent-cream">
          <div>
            <div className="stat-label">Generated PDFs</div>
            <div className="stat-value">{pdfs.length}</div>
          </div>
          <div className="stat-icon"><FileDown size={22} /></div>
        </div>
      </div>

      {loading ? (
        <div className="card empty-state"><span className="spinner" /> Loading your records...</div>
      ) : (
        <div className="grid-2">
          {/* Patient Profile Card */}
          <div className="card">
            <div className="card-header">
              <h2 className="card-title"><UserCheck size={18} /> My Profile</h2>
            </div>
            {profile ? (
              <div style={{ display: 'grid', gridTemplateColumns: '1fr 1fr', gap: 12, fontSize: '0.92rem' }}>
                <div><strong>Name:</strong> {profile.fullName}</div>
                <div><strong>Patient ID:</strong> {profile.patientCode}</div>
                <div><strong>Age / Gender:</strong> {profile.age ?? '—'} / {profile.gender ?? '—'}</div>
                <div><strong>Blood Group:</strong> {profile.bloodGroup || '—'}</div>
                <div><strong>Phone:</strong> {profile.phone || '—'}</div>
                <div><strong>Email:</strong> {profile.email || '—'}</div>
                <div style={{ gridColumn: '1 / -1' }}><strong>Address:</strong> {profile.address || '—'}</div>
              </div>
            ) : (
              <p className="empty-state">Profile unavailable.</p>
            )}
          </div>

          {/* Upcoming & Recent Appointments */}
          <div className="card">
            <div className="card-header">
              <h2 className="card-title"><CalendarDays size={18} /> My Appointments</h2>
              <Link to="/patient/appointments" className="btn btn-outline btn-sm">Manage / Book</Link>
            </div>
            {appointments.length === 0 ? (
              <div className="empty-state">No appointments yet. Book your consultation with Dr. Alisha.</div>
            ) : (
              <div className="table-wrap">
                <table className="data-table">
                  <thead>
                    <tr>
                      <th>Date</th>
                      <th>Time</th>
                      <th>Reason</th>
                      <th>Status</th>
                    </tr>
                  </thead>
                  <tbody>
                    {appointments.slice(0, 5).map((a) => (
                      <tr key={a.id}>
                        <td>{a.appointmentDate}</td>
                        <td>{a.appointmentTime?.slice(0, 5)}</td>
                        <td>{a.reason}</td>
                        <td><StatusBadge status={a.status} /></td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              </div>
            )}
          </div>

          {/* Latest AI Medical Summaries */}
          <div className="card" style={{ gridColumn: '1 / -1' }}>
            <div className="card-header">
              <h2 className="card-title"><Sparkles size={18} /> My AI Medical Summaries</h2>
              <div style={{ display: 'flex', gap: 8 }}>
                <Link to="/patient/trends" className="btn btn-green btn-sm">
                  <TrendingUp size={15} /> My Health Trends
                </Link>
                <Link to="/patient/reports" className="btn btn-primary btn-sm">
                  <FileUp size={15} /> Analyze New Reports
                </Link>
              </div>
            </div>
            {analyses.length === 0 ? (
              <div className="empty-state">
                No AI medical summaries yet. Upload a blood or urine report to generate your first preliminary summary.
              </div>
            ) : (
              <div className="table-wrap">
                <table className="data-table">
                  <thead>
                    <tr>
                      <th>Summary Code</th>
                      <th>Type</th>
                      <th>Reports Analyzed</th>
                      <th>Attention Level</th>
                      <th>Doctor Review</th>
                      <th>Action</th>
                    </tr>
                  </thead>
                  <tbody>
                    {analyses.map((ana) => (
                      <tr key={ana.id}>
                        <td><strong>{ana.analysisCode}</strong></td>
                        <td><StatusBadge status={ana.analysisType} /></td>
                        <td>{ana.reportNamesSummary}</td>
                        <td>{ana.attentionLevel}</td>
                        <td><StatusBadge status={ana.reviewStatus} /></td>
                        <td>
                          <button className="btn btn-primary btn-sm" onClick={() => setSelectedAnalysis(ana)}>
                            View Summary & PDF
                          </button>
                        </td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              </div>
            )}
          </div>
        </div>
      )}

      {selectedAnalysis && (
        <AnalysisDetailModal
          analysis={selectedAnalysis}
          onClose={() => setSelectedAnalysis(null)}
        />
      )}
    </DashboardLayout>
  );
}
