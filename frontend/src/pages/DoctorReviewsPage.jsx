import React, { useEffect, useState } from 'react';
import { ClipboardCheck, Eye, FileText, Sparkles } from 'lucide-react';
import DashboardLayout from '../layouts/DashboardLayout';
import StatusBadge from '../components/StatusBadge';
import AnalysisDetailModal from '../components/AnalysisDetailModal';
import { patientApi, reportApi } from '../services/api';

export default function DoctorReviewsPage() {
  const [analyses, setAnalyses] = useState([]);
  const [reports, setReports] = useState([]);
  const [patients, setPatients] = useState([]);
  const [selectedPatientId, setSelectedPatientId] = useState('');
  const [selectedAnalysis, setSelectedAnalysis] = useState(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  const loadData = async (patientId = '') => {
    setLoading(true);
    setError('');
    try {
      const [anaList, repList, patList] = await Promise.all([
        reportApi.listAnalyses(patientId || undefined),
        reportApi.list(patientId || undefined),
        patientApi.list(),
      ]);
      setAnalyses(anaList);
      setReports(repList);
      setPatients(patList);
    } catch (err) {
      setError(err.response?.data?.message || 'Unable to load reports and AI summaries.');
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    loadData();
  }, []);

  const handlePatientFilter = (val) => {
    setSelectedPatientId(val);
    loadData(val);
  };

  const handleOpenOriginal = async (rep) => {
    try {
      const blob = await reportApi.downloadOriginalBlob(rep.id);
      const url = URL.createObjectURL(blob);
      window.open(url, '_blank');
    } catch (err) {
      setError('Could not open original report file.');
    }
  };

  return (
    <DashboardLayout title="AI Medical Analyses & Doctor Reviews">
      {error && <div className="alert alert-cream">{error}</div>}

      <div className="card" style={{ marginBottom: 20 }}>
        <div className="card-header" style={{ marginBottom: 0 }}>
          <h2 className="card-title"><ClipboardCheck size={19} /> Filter by Patient</h2>
          <select
            className="form-control"
            style={{ maxWidth: 320 }}
            value={selectedPatientId}
            onChange={(e) => handlePatientFilter(e.target.value)}
          >
            <option value="">All Patients</option>
            {patients.map((p) => (
              <option key={p.id} value={p.id}>
                {p.patientCode} – {p.fullName}
              </option>
            ))}
          </select>
        </div>
      </div>

      <div className="card" style={{ marginBottom: 22 }}>
        <div className="card-header">
          <h2 className="card-title"><Sparkles size={18} /> AI-Generated Medical Summaries</h2>
        </div>
        {loading ? (
          <div className="empty-state"><span className="spinner" /> Loading AI summaries...</div>
        ) : analyses.length === 0 ? (
          <div className="empty-state">No AI medical analyses found for the selected filter.</div>
        ) : (
          <div className="table-wrap">
            <table className="data-table">
              <thead>
                <tr>
                  <th>Code</th>
                  <th>Patient</th>
                  <th>Type</th>
                  <th>Reports</th>
                  <th>Attention Level</th>
                  <th>Review Status</th>
                  <th>Action</th>
                </tr>
              </thead>
              <tbody>
                {analyses.map((a) => (
                  <tr key={a.id}>
                    <td><strong>{a.analysisCode}</strong></td>
                    <td>
                      {a.patientName}
                      <div style={{ fontSize: '0.78rem', color: 'var(--text-muted)' }}>{a.patientCode}</div>
                    </td>
                    <td><StatusBadge status={a.analysisType} /></td>
                    <td style={{ maxWidth: 220 }}>{a.reportNamesSummary}</td>
                    <td>{a.attentionLevel}</td>
                    <td><StatusBadge status={a.reviewStatus} /></td>
                    <td>
                      <button className="btn btn-primary btn-sm" onClick={() => setSelectedAnalysis(a)}>
                        <Eye size={14} /> Review & Remarks
                      </button>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}
      </div>

      <div className="card">
        <div className="card-header">
          <h2 className="card-title"><FileText size={18} /> Uploaded Patient Laboratory Reports</h2>
        </div>
        {reports.length === 0 ? (
          <div className="empty-state">No uploaded laboratory reports found.</div>
        ) : (
          <div className="table-wrap">
            <table className="data-table">
              <thead>
                <tr>
                  <th>Patient</th>
                  <th>Filename</th>
                  <th>Category</th>
                  <th>Report Date</th>
                  <th>Extraction</th>
                  <th>Status</th>
                  <th>Original</th>
                </tr>
              </thead>
              <tbody>
                {reports.map((r) => (
                  <tr key={r.id}>
                    <td><strong>{r.patientName}</strong> ({r.patientCode})</td>
                    <td>{r.originalFilename}</td>
                    <td>{r.reportCategory}</td>
                    <td>{r.reportDate || '—'}</td>
                    <td><span className="badge badge-purple">{r.extractionMethod}</span></td>
                    <td><StatusBadge status={r.analysisStatus} /></td>
                    <td>
                      <button className="btn btn-outline btn-sm" onClick={() => handleOpenOriginal(r)}>
                        View File
                      </button>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}
      </div>

      {selectedAnalysis && (
        <AnalysisDetailModal
          analysis={selectedAnalysis}
          isDoctor
          onClose={() => setSelectedAnalysis(null)}
          onUpdated={(updated) => {
            setSelectedAnalysis(updated);
            loadData(selectedPatientId);
          }}
        />
      )}
    </DashboardLayout>
  );
}
