import React, { useEffect, useState } from 'react';
import { CalendarDays, CheckCircle2 } from 'lucide-react';
import DashboardLayout from '../layouts/DashboardLayout';
import StatusBadge from '../components/StatusBadge';
import { appointmentApi, patientApi } from '../services/api';
import { useAuth } from '../context/AuthContext';

export default function AppointmentsPage() {
  const { user } = useAuth();
  const isStaff = user?.role === 'DOCTOR' || user?.role === 'RECEPTIONIST';

  const [appointments, setAppointments] = useState([]);
  const [patients, setPatients] = useState([]);
  const [form, setForm] = useState({
    patientId: '',
    appointmentDate: new Date().toISOString().slice(0, 10),
    appointmentTime: '11:00',
    reason: '',
    notes: '',
  });
  const [loading, setLoading] = useState(true);
  const [feedback, setFeedback] = useState('');
  const [error, setError] = useState('');

  const loadData = async () => {
    setLoading(true);
    try {
      const [appts, pats] = await Promise.all([
        appointmentApi.list(),
        isStaff ? patientApi.list() : Promise.resolve([]),
      ]);
      setAppointments(appts);
      setPatients(pats);
    } catch (err) {
      setError(err.response?.data?.message || 'Unable to load appointments.');
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    loadData();
  }, []);

  const handleBook = async (e) => {
    e.preventDefault();
    setError('');
    setFeedback('');
    try {
      await appointmentApi.create({
        patientId: isStaff ? Number(form.patientId) : undefined,
        appointmentDate: form.appointmentDate,
        appointmentTime: form.appointmentTime,
        reason: form.reason,
        notes: form.notes,
      });
      setFeedback('Appointment scheduled with Dr. Alisha.');
      setForm((prev) => ({ ...prev, reason: '', notes: '' }));
      loadData();
    } catch (err) {
      setError(err.response?.data?.message || 'Failed to schedule appointment.');
    }
  };

  const handleStatus = async (id, status) => {
    setError('');
    try {
      await appointmentApi.updateStatus(id, status);
      loadData();
    } catch (err) {
      setError(err.response?.data?.message || 'Could not update appointment.');
    }
  };

  return (
    <DashboardLayout title="Clinic Appointments">
      {error && <div className="alert alert-cream">{error}</div>}
      {feedback && <div className="alert alert-green"><CheckCircle2 size={18} /> {feedback}</div>}

      <div className="card" style={{ marginBottom: 22 }}>
        <div className="card-header">
          <h2 className="card-title"><CalendarDays size={18} /> Book Appointment with Dr. Alisha</h2>
        </div>
        <form onSubmit={handleBook}>
          <div className="grid-3">
            {isStaff && (
              <div className="form-group">
                <label className="form-label">Patient *</label>
                <select
                  className="form-control"
                  required
                  value={form.patientId}
                  onChange={(e) => setForm({ ...form, patientId: e.target.value })}
                >
                  <option value="">-- Select Patient --</option>
                  {patients.map((p) => (
                    <option key={p.id} value={p.id}>{p.patientCode} – {p.fullName}</option>
                  ))}
                </select>
              </div>
            )}
            <div className="form-group">
              <label className="form-label">Date *</label>
              <input
                type="date"
                className="form-control"
                required
                value={form.appointmentDate}
                onChange={(e) => setForm({ ...form, appointmentDate: e.target.value })}
              />
            </div>
            <div className="form-group">
              <label className="form-label">Time Slot *</label>
              <input
                type="time"
                className="form-control"
                required
                value={form.appointmentTime}
                onChange={(e) => setForm({ ...form, appointmentTime: e.target.value })}
              />
            </div>
          </div>
          <div className="grid-2">
            <div className="form-group">
              <label className="form-label">Reason for Visit *</label>
              <input
                className="form-control"
                required
                value={form.reason}
                onChange={(e) => setForm({ ...form, reason: e.target.value })}
                placeholder="e.g., Follow-up on CBC and Lipid Profile"
              />
            </div>
            <div className="form-group">
              <label className="form-label">Notes (Optional)</label>
              <input
                className="form-control"
                value={form.notes}
                onChange={(e) => setForm({ ...form, notes: e.target.value })}
                placeholder="Any symptoms or questions..."
              />
            </div>
          </div>
          <button type="submit" className="btn btn-primary">Book Appointment</button>
        </form>
      </div>

      <div className="card">
        <div className="card-header">
          <h2 className="card-title">Appointment Schedule ({appointments.length})</h2>
        </div>
        {loading ? (
          <div className="empty-state"><span className="spinner" /> Loading appointments...</div>
        ) : appointments.length === 0 ? (
          <div className="empty-state">No appointments found.</div>
        ) : (
          <div className="table-wrap">
            <table className="data-table">
              <thead>
                <tr>
                  <th>Date & Time</th>
                  <th>Patient</th>
                  <th>Doctor</th>
                  <th>Reason</th>
                  <th>Status</th>
                  <th>Actions</th>
                </tr>
              </thead>
              <tbody>
                {appointments.map((a) => (
                  <tr key={a.id}>
                    <td>{a.appointmentDate} • {a.appointmentTime?.slice(0, 5)}</td>
                    <td><strong>{a.patientName}</strong> ({a.patientCode})</td>
                    <td>{a.doctorName}</td>
                    <td>{a.reason}</td>
                    <td><StatusBadge status={a.status} /></td>
                    <td>
                      <div style={{ display: 'flex', gap: 6, flexWrap: 'wrap' }}>
                        {isStaff && a.status === 'PENDING' && (
                          <button className="btn btn-green btn-sm" onClick={() => handleStatus(a.id, 'CONFIRMED')}>
                            Confirm
                          </button>
                        )}
                        {user?.role === 'DOCTOR' && ['PENDING', 'CONFIRMED'].includes(a.status) && (
                          <button className="btn btn-primary btn-sm" onClick={() => handleStatus(a.id, 'COMPLETED')}>
                            Complete
                          </button>
                        )}
                        {['PENDING', 'CONFIRMED'].includes(a.status) && (
                          <button className="btn btn-cream btn-sm" onClick={() => handleStatus(a.id, 'CANCELLED')}>
                            Cancel
                          </button>
                        )}
                      </div>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}
      </div>
    </DashboardLayout>
  );
}
