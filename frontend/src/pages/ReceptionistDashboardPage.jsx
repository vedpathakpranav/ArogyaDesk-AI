import React, { useEffect, useState } from 'react';
import { Users, CalendarDays, Search, UserPlus, CheckCircle2 } from 'lucide-react';
import DashboardLayout from '../layouts/DashboardLayout';
import StatusBadge from '../components/StatusBadge';
import { appointmentApi, patientApi } from '../services/api';

export default function ReceptionistDashboardPage() {
  const [patients, setPatients] = useState([]);
  const [appointments, setAppointments] = useState([]);
  const [searchQuery, setSearchQuery] = useState('');
  const [selectedDate, setSelectedDate] = useState(new Date().toISOString().slice(0, 10));
  const [loading, setLoading] = useState(true);
  const [feedback, setFeedback] = useState('');
  const [error, setError] = useState('');

  const [newPatient, setNewPatient] = useState({
    fullName: '',
    age: '',
    gender: 'Female',
    bloodGroup: 'O+',
    phone: '',
    email: '',
    address: '',
    username: '',
    password: '',
  });

  const [newAppt, setNewAppt] = useState({
    patientId: '',
    appointmentDate: new Date().toISOString().slice(0, 10),
    appointmentTime: '10:30',
    reason: '',
    notes: '',
  });

  const loadDesk = async (q = searchQuery, date = selectedDate) => {
    setLoading(true);
    try {
      const [patList, apptList] = await Promise.all([
        patientApi.list(q),
        appointmentApi.list(date),
      ]);
      setPatients(patList);
      setAppointments(apptList);
    } catch (err) {
      setError(err.response?.data?.message || 'Unable to load receptionist desk.');
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    loadDesk('', selectedDate);
  }, []);

  const handleRegisterPatient = async (e) => {
    e.preventDefault();
    setError('');
    setFeedback('');
    try {
      const created = await patientApi.create({
        ...newPatient,
        age: newPatient.age ? Number(newPatient.age) : null,
      });
      setFeedback(`Registered patient ${created.fullName} (${created.patientCode}).`);
      setNewPatient({
        fullName: '',
        age: '',
        gender: 'Female',
        bloodGroup: 'O+',
        phone: '',
        email: '',
        address: '',
        username: '',
        password: '',
      });
      loadDesk();
    } catch (err) {
      setError(err.response?.data?.message || 'Failed to register patient.');
    }
  };

  const handleBookAppointment = async (e) => {
    e.preventDefault();
    setError('');
    setFeedback('');
    try {
      await appointmentApi.create({
        patientId: Number(newAppt.patientId),
        appointmentDate: newAppt.appointmentDate,
        appointmentTime: newAppt.appointmentTime,
        reason: newAppt.reason,
        notes: newAppt.notes,
      });
      setFeedback('Appointment booked successfully.');
      setNewAppt((prev) => ({ ...prev, reason: '', notes: '' }));
      loadDesk(searchQuery, newAppt.appointmentDate);
    } catch (err) {
      setError(err.response?.data?.message || 'Could not book appointment.');
    }
  };

  const handleApptStatus = async (id, status) => {
    setError('');
    try {
      await appointmentApi.updateStatus(id, status);
      loadDesk();
    } catch (err) {
      setError(err.response?.data?.message || 'Failed to update status.');
    }
  };

  return (
    <DashboardLayout title="Receptionist Front Desk – Alisha Clinic">
      {error && <div className="alert alert-cream">{error}</div>}
      {feedback && <div className="alert alert-green"><CheckCircle2 size={18} /> {feedback}</div>}

      <div className="stats-grid">
        <div className="stat-card">
          <div>
            <div className="stat-label">Registered Patients</div>
            <div className="stat-value">{patients.length}</div>
          </div>
          <div className="stat-icon"><Users size={22} /></div>
        </div>
        <div className="stat-card accent-green">
          <div>
            <div className="stat-label">Appointments ({selectedDate || 'All'})</div>
            <div className="stat-value">{appointments.length}</div>
          </div>
          <div className="stat-icon"><CalendarDays size={22} /></div>
        </div>
      </div>

      <div className="grid-2" style={{ marginBottom: 22 }}>
        {/* Register New Patient */}
        <div className="card">
          <div className="card-header">
            <h2 className="card-title"><UserPlus size={18} /> Quick Patient Registration</h2>
          </div>
          <form onSubmit={handleRegisterPatient}>
            <div className="grid-2">
              <div className="form-group">
                <label className="form-label">Full Name *</label>
                <input
                  className="form-control"
                  required
                  value={newPatient.fullName}
                  onChange={(e) => setNewPatient({ ...newPatient, fullName: e.target.value })}
                />
              </div>
              <div className="form-group">
                <label className="form-label">Phone</label>
                <input
                  className="form-control"
                  value={newPatient.phone}
                  onChange={(e) => setNewPatient({ ...newPatient, phone: e.target.value })}
                />
              </div>
            </div>
            <div className="grid-3">
              <div className="form-group">
                <label className="form-label">Age</label>
                <input
                  type="number"
                  className="form-control"
                  value={newPatient.age}
                  onChange={(e) => setNewPatient({ ...newPatient, age: e.target.value })}
                />
              </div>
              <div className="form-group">
                <label className="form-label">Gender</label>
                <select
                  className="form-control"
                  value={newPatient.gender}
                  onChange={(e) => setNewPatient({ ...newPatient, gender: e.target.value })}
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
                  value={newPatient.bloodGroup}
                  onChange={(e) => setNewPatient({ ...newPatient, bloodGroup: e.target.value })}
                >
                  {['O+', 'O-', 'A+', 'A-', 'B+', 'B-', 'AB+', 'AB-'].map((bg) => (
                    <option key={bg} value={bg}>{bg}</option>
                  ))}
                </select>
              </div>
            </div>
            <div className="grid-2">
              <div className="form-group">
                <label className="form-label">Portal Username (Optional)</label>
                <input
                  className="form-control"
                  value={newPatient.username}
                  onChange={(e) => setNewPatient({ ...newPatient, username: e.target.value })}
                  placeholder="Optional patient login"
                />
              </div>
              <div className="form-group">
                <label className="form-label">Initial Password</label>
                <input
                  type="password"
                  className="form-control"
                  value={newPatient.password}
                  onChange={(e) => setNewPatient({ ...newPatient, password: e.target.value })}
                  placeholder="Default: Patient@123"
                />
              </div>
            </div>
            <button type="submit" className="btn btn-primary">Register Patient</button>
          </form>
        </div>

        {/* Book Appointment */}
        <div className="card">
          <div className="card-header">
            <h2 className="card-title"><CalendarDays size={18} /> Book Clinic Appointment</h2>
          </div>
          <form onSubmit={handleBookAppointment}>
            <div className="form-group">
              <label className="form-label">Select Patient *</label>
              <select
                className="form-control"
                required
                value={newAppt.patientId}
                onChange={(e) => setNewAppt({ ...newAppt, patientId: e.target.value })}
              >
                <option value="">-- Choose Patient --</option>
                {patients.map((p) => (
                  <option key={p.id} value={p.id}>
                    {p.patientCode} – {p.fullName}
                  </option>
                ))}
              </select>
            </div>
            <div className="grid-2">
              <div className="form-group">
                <label className="form-label">Appointment Date *</label>
                <input
                  type="date"
                  className="form-control"
                  required
                  value={newAppt.appointmentDate}
                  onChange={(e) => setNewAppt({ ...newAppt, appointmentDate: e.target.value })}
                />
              </div>
              <div className="form-group">
                <label className="form-label">Time Slot *</label>
                <input
                  type="time"
                  className="form-control"
                  required
                  value={newAppt.appointmentTime}
                  onChange={(e) => setNewAppt({ ...newAppt, appointmentTime: e.target.value })}
                />
              </div>
            </div>
            <div className="form-group">
              <label className="form-label">Reason for Visit *</label>
              <input
                className="form-control"
                required
                value={newAppt.reason}
                onChange={(e) => setNewAppt({ ...newAppt, reason: e.target.value })}
                placeholder="e.g., Routine Blood Checkup Consultation"
              />
            </div>
            <button type="submit" className="btn btn-primary">Book Appointment</button>
          </form>
        </div>
      </div>

      {/* Daily Appointments */}
      <div className="card" style={{ marginBottom: 22 }}>
        <div className="card-header">
          <h2 className="card-title"><CalendarDays size={18} /> Daily Appointments</h2>
          <div style={{ display: 'flex', gap: 8, alignItems: 'center' }}>
            <input
              type="date"
              className="form-control"
              value={selectedDate}
              onChange={(e) => {
                setSelectedDate(e.target.value);
                loadDesk(searchQuery, e.target.value);
              }}
            />
            <button
              className="btn btn-outline btn-sm"
              onClick={() => {
                setSelectedDate('');
                loadDesk(searchQuery, '');
              }}
            >
              Show All
            </button>
          </div>
        </div>
        {loading ? (
          <div className="empty-state"><span className="spinner" /> Loading...</div>
        ) : appointments.length === 0 ? (
          <div className="empty-state">No appointments found for this filter.</div>
        ) : (
          <div className="table-wrap">
            <table className="data-table">
              <thead>
                <tr>
                  <th>Date & Time</th>
                  <th>Patient</th>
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
                    <td>{a.reason}</td>
                    <td><StatusBadge status={a.status} /></td>
                    <td>
                      <div style={{ display: 'flex', gap: 6, flexWrap: 'wrap' }}>
                        {a.status === 'PENDING' && (
                          <button className="btn btn-green btn-sm" onClick={() => handleApptStatus(a.id, 'CONFIRMED')}>
                            Confirm
                          </button>
                        )}
                        {['PENDING', 'CONFIRMED'].includes(a.status) && (
                          <button className="btn btn-cream btn-sm" onClick={() => handleApptStatus(a.id, 'CANCELLED')}>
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

      {/* Patient Search */}
      <div className="card">
        <div className="card-header">
          <h2 className="card-title"><Search size={18} /> Search Patients</h2>
          <div style={{ display: 'flex', gap: 8 }}>
            <input
              className="form-control"
              style={{ minWidth: 240 }}
              value={searchQuery}
              onChange={(e) => setSearchQuery(e.target.value)}
              placeholder="Search by name, code, or phone..."
            />
            <button className="btn btn-secondary btn-sm" onClick={() => loadDesk(searchQuery, selectedDate)}>
              Search
            </button>
          </div>
        </div>
        <div className="table-wrap">
          <table className="data-table">
            <thead>
              <tr>
                <th>Patient ID</th>
                <th>Name</th>
                <th>Age / Gender</th>
                <th>Phone</th>
                <th>Blood Group</th>
              </tr>
            </thead>
            <tbody>
              {patients.slice(0, 15).map((p) => (
                <tr key={p.id}>
                  <td><strong>{p.patientCode}</strong></td>
                  <td>{p.fullName}</td>
                  <td>{p.age ?? '—'} / {p.gender ?? '—'}</td>
                  <td>{p.phone || '—'}</td>
                  <td><span className="badge badge-cream">{p.bloodGroup || '—'}</span></td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      </div>
    </DashboardLayout>
  );
}
