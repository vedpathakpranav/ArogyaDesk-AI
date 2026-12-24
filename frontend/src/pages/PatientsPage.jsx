import React, { useEffect, useState } from 'react';
import { Users, Search, Edit2, CheckCircle2, X } from 'lucide-react';
import DashboardLayout from '../layouts/DashboardLayout';
import { patientApi } from '../services/api';

export default function PatientsPage() {
  const [patients, setPatients] = useState([]);
  const [query, setQuery] = useState('');
  const [editing, setEditing] = useState(null);
  const [loading, setLoading] = useState(true);
  const [feedback, setFeedback] = useState('');
  const [error, setError] = useState('');

  const loadPatients = async (q = query) => {
    setLoading(true);
    try {
      const list = await patientApi.list(q);
      setPatients(list);
    } catch (err) {
      setError(err.response?.data?.message || 'Unable to load patients.');
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    loadPatients('');
  }, []);

  const handleSaveEdit = async (e) => {
    e.preventDefault();
    setError('');
    setFeedback('');
    try {
      await patientApi.update(editing.id, {
        fullName: editing.fullName,
        age: editing.age ? Number(editing.age) : null,
        gender: editing.gender,
        bloodGroup: editing.bloodGroup,
        phone: editing.phone,
        email: editing.email,
        address: editing.address,
        emergencyContact: editing.emergencyContact,
        medicalHistory: editing.medicalHistory,
        allergies: editing.allergies,
      });
      setFeedback(`Updated patient ${editing.fullName}.`);
      setEditing(null);
      loadPatients();
    } catch (err) {
      setError(err.response?.data?.message || 'Update failed.');
    }
  };

  return (
    <DashboardLayout title="Patients Directory">
      {error && <div className="alert alert-cream">{error}</div>}
      {feedback && <div className="alert alert-green"><CheckCircle2 size={18} /> {feedback}</div>}

      <div className="card">
        <div className="card-header">
          <h2 className="card-title"><Users size={19} /> Clinic Patients ({patients.length})</h2>
          <div style={{ display: 'flex', gap: 8 }}>
            <input
              className="form-control"
              style={{ minWidth: 250 }}
              value={query}
              onChange={(e) => setQuery(e.target.value)}
              placeholder="Search name, PAT code, or phone..."
            />
            <button className="btn btn-primary btn-sm" onClick={() => loadPatients(query)}>
              <Search size={15} /> Search
            </button>
          </div>
        </div>

        {loading ? (
          <div className="empty-state"><span className="spinner" /> Loading patients...</div>
        ) : (
          <div className="table-wrap">
            <table className="data-table">
              <thead>
                <tr>
                  <th>Patient ID</th>
                  <th>Full Name</th>
                  <th>Age / Gender</th>
                  <th>Blood Group</th>
                  <th>Phone</th>
                  <th>Address</th>
                  <th>Edit</th>
                </tr>
              </thead>
              <tbody>
                {patients.map((p) => (
                  <tr key={p.id}>
                    <td><strong>{p.patientCode}</strong></td>
                    <td>{p.fullName}</td>
                    <td>{p.age ?? '—'} / {p.gender ?? '—'}</td>
                    <td><span className="badge badge-cream">{p.bloodGroup || '—'}</span></td>
                    <td>{p.phone || '—'}</td>
                    <td>{p.address || '—'}</td>
                    <td>
                      <button className="btn btn-outline btn-sm" onClick={() => setEditing({ ...p })}>
                        <Edit2 size={14} /> Edit
                      </button>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}
      </div>

      {editing && (
        <div className="modal-backdrop" onClick={() => setEditing(null)}>
          <div className="modal-card" onClick={(e) => e.stopPropagation()}>
            <div className="card-header">
              <h3 className="card-title">Edit Patient – {editing.patientCode}</h3>
              <button className="btn btn-outline btn-sm" onClick={() => setEditing(null)}><X size={15} /></button>
            </div>
            <form onSubmit={handleSaveEdit}>
              <div className="grid-2">
                <div className="form-group">
                  <label className="form-label">Full Name *</label>
                  <input
                    className="form-control"
                    required
                    value={editing.fullName || ''}
                    onChange={(e) => setEditing({ ...editing, fullName: e.target.value })}
                  />
                </div>
                <div className="form-group">
                  <label className="form-label">Phone</label>
                  <input
                    className="form-control"
                    value={editing.phone || ''}
                    onChange={(e) => setEditing({ ...editing, phone: e.target.value })}
                  />
                </div>
              </div>
              <div className="grid-3">
                <div className="form-group">
                  <label className="form-label">Age</label>
                  <input
                    type="number"
                    className="form-control"
                    value={editing.age ?? ''}
                    onChange={(e) => setEditing({ ...editing, age: e.target.value })}
                  />
                </div>
                <div className="form-group">
                  <label className="form-label">Gender</label>
                  <select
                    className="form-control"
                    value={editing.gender || 'Female'}
                    onChange={(e) => setEditing({ ...editing, gender: e.target.value })}
                  >
                    <option value="Female">Female</option>
                    <option value="Male">Male</option>
                    <option value="Other">Other</option>
                  </select>
                </div>
                <div className="form-group">
                  <label className="form-label">Blood Group</label>
                  <input
                    className="form-control"
                    value={editing.bloodGroup || ''}
                    onChange={(e) => setEditing({ ...editing, bloodGroup: e.target.value })}
                  />
                </div>
              </div>
              <div className="form-group">
                <label className="form-label">Address</label>
                <input
                  className="form-control"
                  value={editing.address || ''}
                  onChange={(e) => setEditing({ ...editing, address: e.target.value })}
                />
              </div>
              <div className="form-group">
                <label className="form-label">Allergies</label>
                <input
                  className="form-control"
                  value={editing.allergies || ''}
                  onChange={(e) => setEditing({ ...editing, allergies: e.target.value })}
                />
              </div>
              <button type="submit" className="btn btn-primary">Save Changes</button>
            </form>
          </div>
        </div>
      )}
    </DashboardLayout>
  );
}
