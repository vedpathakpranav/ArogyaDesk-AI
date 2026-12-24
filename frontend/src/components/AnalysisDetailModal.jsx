import React, { useState } from 'react';
import {
  FileText,
  Download,
  Printer,
  CheckCircle2,
  AlertTriangle,
  Stethoscope,
  X,
} from 'lucide-react';
import StatusBadge from './StatusBadge';
import { doctorApi, pdfApi } from '../services/api';

export default function AnalysisDetailModal({
  analysis,
  isDoctor = false,
  onClose,
  onUpdated,
}) {
  const [reviewStatus, setReviewStatus] = useState(
    analysis?.reviewStatus && analysis.reviewStatus !== 'PENDING_REVIEW'
      ? analysis.reviewStatus
      : 'REVIEWED'
  );
  const [remarks, setRemarks] = useState(analysis?.latestReview?.doctorRemarks || '');
  const [savingReview, setSavingReview] = useState(false);
  const [pdfBusy, setPdfBusy] = useState(false);
  const [feedback, setFeedback] = useState('');
  const [error, setError] = useState('');

  if (!analysis) return null;

  const handleSaveReview = async (e) => {
    e.preventDefault();
    setSavingReview(true);
    setError('');
    setFeedback('');
    try {
      const updated = await doctorApi.reviewAnalysis(analysis.id, reviewStatus, remarks);
      setFeedback('Doctor review saved and medical summary PDF updated.');
      if (onUpdated) onUpdated(updated);
    } catch (err) {
      setError(err.response?.data?.message || 'Failed to save doctor review.');
    } finally {
      setSavingReview(false);
    }
  };

  const handlePdfAction = async (mode) => {
    setPdfBusy(true);
    setError('');
    try {
      let pdfId = analysis.pdfId;
      if (!pdfId) {
        const generated = await pdfApi.generate(analysis.id);
        pdfId = generated.id;
      }
      const blob = await pdfApi.downloadBlob(pdfId, mode === 'download' ? 'attachment' : 'inline');
      const url = URL.createObjectURL(blob);
      if (mode === 'download') {
        const link = document.createElement('a');
        link.href = url;
        link.download = `AlishaClinic_${analysis.patientCode}_${analysis.analysisCode}.pdf`;
        document.body.appendChild(link);
        link.click();
        link.remove();
        setTimeout(() => URL.revokeObjectURL(url), 10000);
      } else {
        const win = window.open(url, '_blank');
        if (mode === 'print' && win) {
          win.onload = () => win.print();
        }
      }
    } catch (err) {
      setError(err.response?.data?.message || 'Could not generate or open PDF.');
    } finally {
      setPdfBusy(false);
    }
  };

  return (
    <div className="modal-backdrop" onClick={onClose}>
      <div className="modal-card" style={{ maxWidth: 880 }} onClick={(e) => e.stopPropagation()}>
        <div className="card-header" style={{ borderBottom: '1px solid var(--border-soft)', paddingBottom: 14 }}>
          <div>
            <div style={{ display: 'flex', alignItems: 'center', gap: 10, flexWrap: 'wrap' }}>
              <h2 style={{ color: 'var(--primary-purple)', fontSize: '1.2rem' }}>
                AI Preliminary Medical Summary ({analysis.analysisCode})
              </h2>
              <StatusBadge status={analysis.analysisType} />
              <StatusBadge status={analysis.reviewStatus} />
            </div>
            <p style={{ color: 'var(--text-muted)', fontSize: '0.88rem', marginTop: 4 }}>
              Patient: <strong>{analysis.patientName}</strong> ({analysis.patientCode}) • Reports: {analysis.reportNamesSummary}
            </p>
          </div>
          <button className="btn btn-outline btn-sm" onClick={onClose}>
            <X size={16} /> Close
          </button>
        </div>

        {error && <div className="alert alert-cream">{error}</div>}
        {feedback && <div className="alert alert-green">{feedback}</div>}

        {/* PDF Actions */}
        <div style={{ display: 'flex', gap: 10, flexWrap: 'wrap', marginBottom: 18 }}>
          <button className="btn btn-primary btn-sm" onClick={() => handlePdfAction('view')} disabled={pdfBusy}>
            <FileText size={15} /> View Clinic PDF
          </button>
          <button className="btn btn-green btn-sm" onClick={() => handlePdfAction('download')} disabled={pdfBusy}>
            <Download size={15} /> Download PDF
          </button>
          <button className="btn btn-cream btn-sm" onClick={() => handlePdfAction('print')} disabled={pdfBusy}>
            <Printer size={15} /> Print Summary
          </button>
        </div>

        {/* Attention Level Banner */}
        <div className="alert alert-purple">
          <AlertTriangle size={18} style={{ flexShrink: 0, marginTop: 2 }} />
          <div>
            <strong>Attention Level:</strong> {analysis.attentionLevel || 'MODERATE - SCHEDULE DOCTOR REVIEW'}
          </div>
        </div>

        {/* Section 1 & 2 */}
        <div className="grid-2" style={{ marginBottom: 16 }}>
          <div className="card" style={{ padding: 14, boxShadow: 'none', backgroundColor: 'var(--bg-page)' }}>
            <h4 style={{ color: 'var(--primary-purple)', marginBottom: 6 }}>1. Patient Information</h4>
            <p style={{ fontSize: '0.9rem', whiteSpace: 'pre-wrap' }}>{analysis.patientInfoSection}</p>
          </div>
          <div className="card" style={{ padding: 14, boxShadow: 'none', backgroundColor: 'var(--bg-page)' }}>
            <h4 style={{ color: 'var(--primary-purple)', marginBottom: 6 }}>2. Reports Analyzed</h4>
            <p style={{ fontSize: '0.9rem', whiteSpace: 'pre-wrap' }}>{analysis.reportsAnalyzedSection}</p>
          </div>
        </div>

        {/* Section 3: Test Results Table */}
        <div style={{ marginBottom: 18 }}>
          <h4 style={{ color: 'var(--primary-purple)', marginBottom: 8 }}>3. Important Test Results</h4>
          {analysis.importantResults?.length > 0 ? (
            <div className="table-wrap">
              <table className="data-table">
                <thead>
                  <tr>
                    <th>Test Name</th>
                    <th>Measured Value</th>
                    <th>Unit</th>
                    <th>Reference Range</th>
                    <th>Status</th>
                  </tr>
                </thead>
                <tbody>
                  {analysis.importantResults.map((t, idx) => (
                    <tr key={idx}>
                      <td>
                        <strong>{t.testName}</strong>
                        {t.notes && <div style={{ fontSize: '0.78rem', color: 'var(--text-muted)' }}>{t.notes}</div>}
                      </td>
                      <td><strong>{t.measuredValue}</strong></td>
                      <td>{t.unit || '—'}</td>
                      <td>{t.referenceRange || 'Not provided'}</td>
                      <td><StatusBadge status={t.status} /></td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          ) : (
            <p style={{ color: 'var(--text-muted)', fontSize: '0.9rem' }}>
              No structured tabular test values were extracted. Please review raw extracted report text.
            </p>
          )}
        </div>

        {/* Sections 4 & 5 */}
        <div className="grid-2" style={{ marginBottom: 16 }}>
          <div className="card" style={{ padding: 14, boxShadow: 'none', backgroundColor: 'rgba(183, 208, 204, 0.25)' }}>
            <h4 style={{ color: 'var(--primary-purple)', marginBottom: 6 }}>4. Normal Findings</h4>
            <p style={{ fontSize: '0.9rem', whiteSpace: 'pre-wrap' }}>{analysis.normalFindingsSection || 'None noted'}</p>
          </div>
          <div className="card" style={{ padding: 14, boxShadow: 'none', backgroundColor: 'rgba(241, 227, 196, 0.45)' }}>
            <h4 style={{ color: 'var(--primary-purple)', marginBottom: 6 }}>5. Abnormal / Attention Findings</h4>
            <p style={{ fontSize: '0.9rem', whiteSpace: 'pre-wrap' }}>{analysis.abnormalFindingsSection || 'None noted'}</p>
          </div>
        </div>

        {/* Sections 6, 7, 8 */}
        <div style={{ display: 'flex', flexDirection: 'column', gap: 14, marginBottom: 18 }}>
          <div className="card" style={{ padding: 14, boxShadow: 'none' }}>
            <h4 style={{ color: 'var(--primary-purple)', marginBottom: 6 }}>6. Explanation in Simple Language</h4>
            <p style={{ fontSize: '0.92rem', whiteSpace: 'pre-wrap' }}>{analysis.simpleExplanationSection}</p>
          </div>
          <div className="card" style={{ padding: 14, boxShadow: 'none' }}>
            <h4 style={{ color: 'var(--primary-purple)', marginBottom: 6 }}>7. General Health Suggestions</h4>
            <p style={{ fontSize: '0.92rem', whiteSpace: 'pre-wrap' }}>{analysis.healthSuggestionsSection}</p>
          </div>
          <div className="card" style={{ padding: 14, boxShadow: 'none' }}>
            <h4 style={{ color: 'var(--primary-purple)', marginBottom: 6 }}>8. Questions to Discuss with Dr. Alisha</h4>
            <p style={{ fontSize: '0.92rem', whiteSpace: 'pre-wrap' }}>{analysis.doctorQuestionsSection}</p>
          </div>
        </div>

        {/* Doctor Review Panel */}
        <div className="card" style={{ padding: 16, boxShadow: 'none', backgroundColor: 'var(--bg-subtle)', marginBottom: 16 }}>
          <h4 style={{ color: 'var(--primary-purple)', marginBottom: 8, display: 'flex', alignItems: 'center', gap: 8 }}>
            <Stethoscope size={17} /> Doctor Review & Clinical Remarks
          </h4>
          {analysis.latestReview ? (
            <div style={{ marginBottom: isDoctor ? 14 : 0, fontSize: '0.9rem' }}>
              <div><strong>Status:</strong> <StatusBadge status={analysis.latestReview.reviewStatus} /></div>
              <div style={{ marginTop: 6 }}><strong>Reviewed By:</strong> {analysis.latestReview.doctorName}</div>
              <div style={{ marginTop: 4 }}><strong>Remarks:</strong> {analysis.latestReview.doctorRemarks || 'No remarks added.'}</div>
            </div>
          ) : (
            <p style={{ fontSize: '0.88rem', color: 'var(--text-muted)', marginBottom: isDoctor ? 12 : 0 }}>
              Awaiting Dr. Alisha's review.
            </p>
          )}

          {isDoctor && (
            <form onSubmit={handleSaveReview}>
              <div className="grid-2">
                <div className="form-group">
                  <label className="form-label">Review Decision</label>
                  <select className="form-control" value={reviewStatus} onChange={(e) => setReviewStatus(e.target.value)}>
                    <option value="REVIEWED">Reviewed</option>
                    <option value="NEEDS_FURTHER_INVESTIGATION">Needs Further Investigation</option>
                    <option value="FOLLOW_UP_REQUIRED">Follow-up Required</option>
                  </select>
                </div>
                <div className="form-group">
                  <label className="form-label">Doctor Remarks</label>
                  <input
                    className="form-control"
                    value={remarks}
                    onChange={(e) => setRemarks(e.target.value)}
                    placeholder="Enter clinical guidance or follow-up instructions..."
                  />
                </div>
              </div>
              <button type="submit" className="btn btn-primary btn-sm" disabled={savingReview}>
                <CheckCircle2 size={15} /> {savingReview ? 'Saving Review...' : 'Save Doctor Review'}
              </button>
            </form>
          )}
        </div>

        {/* Section 10: Mandatory Medical Disclaimer */}
        <div className="alert alert-cream" style={{ marginBottom: 0 }}>
          <div>
            <strong>10. Medical Disclaimer:</strong> {analysis.disclaimerText}
          </div>
        </div>
      </div>
    </div>
  );
}
