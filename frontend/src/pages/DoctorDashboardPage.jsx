import React, { useEffect, useState } from 'react';
import {
  Users,
  CalendarDays,
  Clock,
  CheckCircle2,
  FileText,
  Sparkles,
  ClipboardList,
  Eye,
} from 'lucide-react';
import DashboardLayout from '../layouts/DashboardLayout';
import StatusBadge from '../components/StatusBadge';
import AnalysisDetailModal from '../components/AnalysisDetailModal';
import { appointmentApi, doctorApi } from '../services/api';

export default function DoctorDashboardPage() {
  const [data, setData] = useState(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [selectedAnalysis, setSelectedAnalysis] = useState(null);

  const loadDashboard = async () => {
    setLoading(true);
    setError('');
    try {
      const res = await doctorApi.dashboard();
      setData(res);
    } catch (err) {
      setError(err.response?.data?.message || 'Unable to load Doctor dashboard.');
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    loadDashboard();
  }, []);

  const handleApptStatus = async (id, status) => {
    try {
      await appointmentApi.updateStatus(id, status);
      loadDashboard();
    } catch (err) {
      setError(err.response?.data?.message || 'Failed to update appointment.');
    }
  };

  return (
    <DashboardLayout title="Dr. Alisha – Clinical Dashboard">
      {error && <div className="alert alert-cream">{error}</div>}

      {loading ? (
        <div className="card empty-state">
          <span className="spinner" /> Loading clinic overview...
        </div>
      ) : (
        <>
          <div className="stats-grid">
            <div className="stat-card">
              <div>
                <div className="stat-label">Total Patients</div>
                <div className="stat-value">{data?.totalPatients ?? 0}</div>
              </div>
              <div className="stat-icon"><Users size={22} /></div>
            </div>

            <div className="stat-card accent-green">
              <div>
                <div className="stat-label">Today's Appointments</div>
                <div className="stat-value">{data?.todaysAppointments ?? 0}</div>
              </div>
              <div className="stat-icon"><CalendarDays size={22} /></div>
            </div>

            <div className="stat-card accent-cream">
              <div>
                <div className="stat-label">Pending Appointments</div>
                <div className="stat-value">{data?.pendingAppointments ?? 0}</div>
              </div>
              <div className="stat-icon"><Clock size={22} /></div>
            </div>

            <div className="stat-card">
              <div>
                <div className="stat-label">Completed Appointments</div>
                <div className="stat-value">{data?.completedAppointments ?? 0}</div>
              </div>
              <div className="stat-icon"><CheckCircle2 size={22} /></div>
            </div>

            <div className="stat-card">
              <div>
                <div className="stat-label">Uploaded Medical Reports</div>
                <div className="stat-value">{data?.uploadedMedicalReports ?? 0}</div>
              </div>
              <div className="stat-icon"><FileText size={22} /></div>
            </div>

            <div className="stat-card accent-green">
              <div>
                <div className="stat-label">AI Analyses Generated</div>
                <div className="stat-value">{data?.aiAnalysesGenerated ?? 0}</div>
              </div>
              <div className="stat-icon"><Sparkles size={22} /></div>
            </div>

            <div className="stat-card accent-cream">
              <div>
                <div className="stat-label">Awaiting Doctor Review</div>
                <div className="stat-value">{data?.reportsAwaitingDoctorReview ?? 0}</div>
              </div>
              <div className="stat-icon"><ClipboardList size={22} /></div>
            </div>
          </div>

          <div className="grid-2" style={{ marginBottom: 22 }}>
            {/* Today's Appointments */}
            <div className="card">
              <div className="card-header">
                <h2 className="card-title"><CalendarDays size={18} /> Today's Appointments</h2>
              </div>
              {data?.todaysAppointmentList?.length > 0 ? (
                <div className="table-wrap">
                  <table className="data-table">
                    <thead>
                      <tr>
                        <th>Time</th>
                        <th>Patient</th>
                        <th>Status</th>
                        <th>Actions</th>
                      </tr>
                    </thead>
                    <tbody>
                      {data.todaysAppointmentList.map((a) => (
                        <tr key={a.id}>
                          <td>{a.appointmentTime?.slice(0, 5)}</td>
                          <td>
                            <strong>{a.patientName}</strong>
                            <div style={{ fontSize: '0.78rem', color: 'var(--text-muted)' }}>{a.reason}</div>
                          </td>
                          <td><StatusBadge status={a.status} /></td>
                          <td>
                            <div style={{ display: 'flex', gap: 6, flexWrap: 'wrap' }}>
                              {a.status === 'PENDING' && (
                                <button className="btn btn-green btn-sm" onClick={() => handleApptStatus(a.id, 'CONFIRMED')}>
                                  Confirm
                                </button>
                              )}
                              {['PENDING', 'CONFIRMED'].includes(a.status) && (
                                <button className="btn btn-primary btn-sm" onClick={() => handleApptStatus(a.id, 'COMPLETED')}>
                                  Complete
                                </button>
                              )}
                            </div>
                          </td>
                        </tr>
                      ))}
                    </tbody>
                  </table>
                </div>
              ) : (
                <div className="empty-state">No appointments scheduled for today.</div>
              )}
            </div>

            {/* Pending Doctor Reviews */}
            <div className="card">
              <div className="card-header">
                <h2 className="card-title"><ClipboardList size={18} /> Pending AI Report Reviews</h2>
              </div>
              {data?.pendingReviews?.length > 0 ? (
                <div className="table-wrap">
                  <table className="data-table">
                    <thead>
                      <tr>
                        <th>Patient</th>
                        <th>Type</th>
                        <th>Attention</th>
                        <th>Action</th>
                      </tr>
                    </thead>
                    <tbody>
                      {data.pendingReviews.map((ana) => (
                        <tr key={ana.id}>
                          <td>
                            <strong>{ana.patientName}</strong>
                            <div style={{ fontSize: '0.78rem', color: 'var(--text-muted)' }}>{ana.analysisCode}</div>
                          </td>
                          <td><StatusBadge status={ana.analysisType} /></td>
                          <td><span style={{ fontSize: '0.82rem', fontWeight: 600 }}>{ana.attentionLevel}</span></td>
                          <td>
                            <button className="btn btn-primary btn-sm" onClick={() => setSelectedAnalysis(ana)}>
                              <Eye size={14} /> Review
                            </button>
                          </td>
                        </tr>
                      ))}
                    </tbody>
                  </table>
                </div>
              ) : (
                <div className="empty-state">All generated AI summaries have been reviewed.</div>
              )}
            </div>
          </div>

          <div className="grid-2">
            {/* Recently Uploaded Reports */}
            <div className="card">
              <div className="card-header">
                <h2 className="card-title"><FileText size={18} /> Recently Uploaded Reports</h2>
              </div>
              {data?.recentReports?.length > 0 ? (
                <div className="table-wrap">
                  <table className="data-table">
                    <thead>
                      <tr>
                        <th>Patient</th>
                        <th>File</th>
                        <th>Method</th>
                        <th>Status</th>
                      </tr>
                    </thead>
                    <tbody>
                      {data.recentReports.map((r) => (
                        <tr key={r.id}>
                          <td>
                            <strong>{r.patientName}</strong>
                            <div style={{ fontSize: '0.78rem', color: 'var(--text-muted)' }}>{r.patientCode}</div>
                          </td>
                          <td>{r.originalFilename}</td>
                          <td><span className="badge badge-purple">{r.extractionMethod || 'N/A'}</span></td>
                          <td><StatusBadge status={r.analysisStatus} /></td>
                        </tr>
                      ))}
                    </tbody>
                  </table>
                </div>
              ) : (
                <div className="empty-state">No medical reports uploaded yet.</div>
              )}
            </div>

            {/* Recently Registered Patients */}
            <div className="card">
              <div className="card-header">
                <h2 className="card-title"><Users size={18} /> Recently Registered Patients</h2>
              </div>
              {data?.recentPatients?.length > 0 ? (
                <div className="table-wrap">
                  <table className="data-table">
                    <thead>
                      <tr>
                        <th>Patient ID</th>
                        <th>Name</th>
                        <th>Age / Gender</th>
                        <th>Blood Group</th>
                      </tr>
                    </thead>
                    <tbody>
                      {data.recentPatients.map((p) => (
                        <tr key={p.id}>
                          <td><strong>{p.patientCode}</strong></td>
                          <td>{p.fullName}</td>
                          <td>{p.age ?? '—'} / {p.gender ?? '—'}</td>
                          <td><span className="badge badge-cream">{p.bloodGroup || 'N/A'}</span></td>
                        </tr>
                      ))}
                    </tbody>
                  </table>
                </div>
              ) : (
                <div className="empty-state">No patients registered yet.</div>
              )}
            </div>
          </div>
        </>
      )}

      {selectedAnalysis && (
        <AnalysisDetailModal
          analysis={selectedAnalysis}
          isDoctor
          onClose={() => setSelectedAnalysis(null)}
          onUpdated={(updated) => {
            setSelectedAnalysis(updated);
            loadDashboard();
          }}
        />
      )}
    </DashboardLayout>
  );
}
