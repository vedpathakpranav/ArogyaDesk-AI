import React, { useEffect, useRef, useState } from 'react';
import {
  FileUp,
  Sparkles,
  CheckCircle2,
  AlertTriangle,
  FileText,
  Eye,
  Trash2,
} from 'lucide-react';
import DashboardLayout from '../layouts/DashboardLayout';
import StatusBadge from '../components/StatusBadge';
import AnalysisDetailModal from '../components/AnalysisDetailModal';
import { healthApi, reportApi } from '../services/api';
import { getFriendlyErrorMessage } from '../utils/errorUtils';

const CATEGORIES = [
  'CBC / Complete Blood Count',
  'Hemoglobin',
  'Blood Sugar / Fasting Blood Sugar',
  'HbA1c',
  'Lipid Profile',
  'Liver Function Test (LFT)',
  'Kidney Function Test (KFT)',
  'Urine Routine Examination',
  'Other Laboratory Report',
];

export default function ReportAnalysisPage() {
  const fileInputRef = useRef(null);
  const [files, setFiles] = useState([]);
  const [dragging, setDragging] = useState(false);
  const [reportCategory, setReportCategory] = useState(CATEGORIES[0]);
  const [reportDate, setReportDate] = useState(new Date().toISOString().slice(0, 10));
  const [uploadProgress, setUploadProgress] = useState(0);
  const [uploading, setUploading] = useState(false);
  const [analyzing, setAnalyzing] = useState(false);

  const [reports, setReports] = useState([]);
  const [analyses, setAnalyses] = useState([]);
  const [selectedReportIds, setSelectedReportIds] = useState([]);
  const [selectedAnalysis, setSelectedAnalysis] = useState(null);
  const [previewTextReport, setPreviewTextReport] = useState(null);
  const [geminiConfigured, setGeminiConfigured] = useState(true);
  const [feedback, setFeedback] = useState('');
  const [error, setError] = useState('');

  const loadAll = async () => {
    try {
      const [h, reps, anas] = await Promise.all([
        healthApi.check(),
        reportApi.list(),
        reportApi.listAnalyses(),
      ]);
      setGeminiConfigured(Boolean(h?.geminiConfigured));
      setReports(reps);
      setAnalyses(anas);
    } catch (err) {
      setError(getFriendlyErrorMessage(err, 'Unable to load reports right now.'));
    }
  };

  useEffect(() => {
    loadAll();
  }, []);

  const addSelectedFiles = (incomingList) => {
    const valid = [];
    const allowed = ['pdf', 'jpg', 'jpeg', 'png'];
    for (const f of Array.from(incomingList || [])) {
      const ext = f.name.split('.').pop()?.toLowerCase();
      if (allowed.includes(ext)) {
        valid.push(f);
      } else {
        setError(`Unsupported file "${f.name}". Allowed: PDF, JPG, JPEG, PNG.`);
      }
    }
    if (valid.length > 0) {
      setFiles((prev) => [...prev, ...valid]);
    }
  };

  const handleDrop = (e) => {
    e.preventDefault();
    setDragging(false);
    addSelectedFiles(e.dataTransfer.files);
  };

  const handleUpload = async () => {
    if (files.length === 0) {
      setError('Please choose at least one report file first.');
      return;
    }
    setUploading(true);
    setUploadProgress(0);
    setError('');
    setFeedback('');

    try {
      const uploaded = await reportApi.upload(files, reportCategory, reportDate, undefined, (evt) => {
        if (evt.total) {
          setUploadProgress(Math.round((evt.loaded * 100) / evt.total));
        }
      });
      setFiles([]);
      setSelectedReportIds(uploaded.map((r) => r.id));
      setFeedback(
        `Uploaded and extracted text from ${uploaded.length} report(s). Select reports below and click "Analyze Reports" to run AI analysis.`
      );
      await loadAll();
    } catch (err) {
      setError(getFriendlyErrorMessage(err, 'Upload or text extraction failed. Please check the file and try again.'));
    } finally {
      setUploading(false);
    }
  };

  const toggleReportSelection = (id) => {
    setSelectedReportIds((prev) =>
      prev.includes(id) ? prev.filter((item) => item !== id) : [...prev, id]
    );
  };

  const handleAnalyzeSelected = async (overrideIds = null) => {
    const targetIds = overrideIds || selectedReportIds;
    if (!targetIds || targetIds.length === 0) {
      setError('Select one or more reports to analyze.');
      return;
    }
    setAnalyzing(true);
    setError('');
    setFeedback('');

    try {
      const result =
        targetIds.length === 1
          ? await reportApi.analyzeSingle(targetIds[0])
          : await reportApi.analyzeMultiple(targetIds);
      setSelectedAnalysis(result);
      setFeedback(
        `${result.analysisType === 'CONSOLIDATED' ? 'Consolidated multi-report' : 'Single report'} AI summary generated (${result.analysisCode}) along with downloadable Clinic PDF.`
      );
      await loadAll();
    } catch (err) {
      setError(
        getFriendlyErrorMessage(
          err,
          'ArogyaDesk AI is temporarily unavailable right now. Your extracted report is saved safely and marked as Pending AI Review. Please try again shortly.'
        )
      );
      try {
        await loadAll();
      } catch (_) {
        // Keep primary AI error message visible if reload also fails
      }
    } finally {
      setAnalyzing(false);
    }
  };

  return (
    <DashboardLayout title="Upload & Analyze Medical Reports">
      {!geminiConfigured && (
        <div className="alert alert-cream">
          <AlertTriangle size={20} style={{ flexShrink: 0, marginTop: 2 }} />
          <div>
            <strong>Gemini API Key Not Configured:</strong> Upload and OCR text extraction work right now,
            but AI report analysis requires setting the <code>GEMINI_API_KEY</code> environment variable on the backend server.
          </div>
        </div>
      )}

      {error && <div className="alert alert-cream">{error}</div>}
      {feedback && <div className="alert alert-green"><CheckCircle2 size={18} /> {feedback}</div>}

      {/* Upload Card */}
      <div className="card" style={{ marginBottom: 22 }}>
        <div className="card-header">
          <h2 className="card-title"><FileUp size={19} /> Upload Laboratory Reports (PDF, JPG, JPEG, PNG)</h2>
        </div>

        <div className="grid-2" style={{ marginBottom: 14 }}>
          <div className="form-group">
            <label className="form-label">Report Category</label>
            <select
              className="form-control"
              value={reportCategory}
              onChange={(e) => setReportCategory(e.target.value)}
            >
              {CATEGORIES.map((c) => (
                <option key={c} value={c}>{c}</option>
              ))}
            </select>
          </div>
          <div className="form-group">
            <label className="form-label">Report Date</label>
            <input
              type="date"
              className="form-control"
              value={reportDate}
              onChange={(e) => setReportDate(e.target.value)}
            />
          </div>
        </div>

        <div
          className={`dropzone ${dragging ? 'dragging' : ''}`}
          onDragOver={(e) => {
            e.preventDefault();
            setDragging(true);
          }}
          onDragLeave={() => setDragging(false)}
          onDrop={handleDrop}
          onClick={() => fileInputRef.current?.click()}
        >
          <input
            ref={fileInputRef}
            type="file"
            multiple
            accept=".pdf,.jpg,.jpeg,.png"
            style={{ display: 'none' }}
            onChange={(e) => addSelectedFiles(e.target.files)}
          />
          <FileUp size={34} color="#774D78" style={{ marginBottom: 10 }} />
          <h3 style={{ color: 'var(--primary-purple)', marginBottom: 4 }}>
            Drag & Drop Medical Reports Here
          </h3>
          <p style={{ color: 'var(--text-muted)', fontSize: '0.9rem', marginBottom: 12 }}>
            Supports single or multiple PDFs, scanned lab sheets, and clear JPG/PNG photos (up to 15 MB each).
          </p>
          <button
            type="button"
            className="btn btn-outline btn-sm"
            onClick={(e) => {
              e.stopPropagation();
              fileInputRef.current?.click();
            }}
          >
            Browse Files
          </button>
        </div>

        {files.length > 0 && (
          <div style={{ marginTop: 16 }}>
            <h4 style={{ color: 'var(--primary-purple)', marginBottom: 8 }}>
              Selected Files ({files.length})
            </h4>
            <div style={{ display: 'flex', flexDirection: 'column', gap: 8, marginBottom: 14 }}>
              {files.map((f, idx) => (
                <div
                  key={`${f.name}-${idx}`}
                  style={{
                    display: 'flex',
                    alignItems: 'center',
                    justifyContent: 'space-between',
                    padding: '9px 14px',
                    borderRadius: 8,
                    backgroundColor: 'var(--bg-page)',
                    border: '1px solid var(--border-soft)',
                  }}
                >
                  <div>
                    <strong>{f.name}</strong>{' '}
                    <span style={{ color: 'var(--text-muted)', fontSize: '0.84rem' }}>
                      ({(f.size / 1024).toFixed(1)} KB)
                    </span>
                  </div>
                  <button
                    type="button"
                    className="btn btn-cream btn-sm"
                    onClick={() => setFiles((prev) => prev.filter((_, i) => i !== idx))}
                  >
                    <Trash2 size={14} /> Remove
                  </button>
                </div>
              ))}
            </div>

            {uploading && (
              <div style={{ marginBottom: 12 }}>
                <div style={{ fontSize: '0.85rem', marginBottom: 4 }}>
                  Uploading & running PDFBox / Tesseract OCR extraction... {uploadProgress}%
                </div>
                <div style={{ height: 8, borderRadius: 99, backgroundColor: 'var(--border-soft)', overflow: 'hidden' }}>
                  <div
                    style={{
                      width: `${uploadProgress}%`,
                      height: '100%',
                      backgroundColor: 'var(--primary-purple)',
                      transition: 'width 0.2s',
                    }}
                  />
                </div>
              </div>
            )}

            <button className="btn btn-primary" onClick={handleUpload} disabled={uploading}>
              {uploading ? <span className="spinner" /> : <FileUp size={17} />}
              {uploading ? 'Uploading & Extracting...' : `Upload & Extract ${files.length} Report(s)`}
            </button>
          </div>
        )}
      </div>

      {/* Uploaded Reports Selection + Analyze Button */}
      <div className="card" style={{ marginBottom: 22 }}>
        <div className="card-header">
          <div>
            <h2 className="card-title"><FileText size={18} /> My Uploaded Reports ({reports.length})</h2>
            <p style={{ fontSize: '0.85rem', color: 'var(--text-muted)' }}>
              Select 1 report for individual analysis, or select 2+ reports for one consolidated AI medical summary.
            </p>
          </div>
          <button
            className="btn btn-primary"
            disabled={analyzing || selectedReportIds.length === 0}
            onClick={() => handleAnalyzeSelected()}
          >
            {analyzing ? <span className="spinner" /> : <Sparkles size={17} />}
            {analyzing
              ? 'Running Gemini AI Analysis...'
              : selectedReportIds.length > 1
              ? `Analyze ${selectedReportIds.length} Reports (Consolidated)`
              : 'Analyze Selected Report'}
          </button>
        </div>

        {reports.length === 0 ? (
          <div className="empty-state">No reports uploaded yet. Upload a blood or urine report above to get started.</div>
        ) : (
          <div className="table-wrap">
            <table className="data-table">
              <thead>
                <tr>
                  <th>Select</th>
                  <th>Report Name</th>
                  <th>Category</th>
                  <th>Date</th>
                  <th>Extraction</th>
                  <th>Status</th>
                  <th>Actions</th>
                </tr>
              </thead>
              <tbody>
                {reports.map((r) => (
                  <tr key={r.id}>
                    <td>
                      <input
                        type="checkbox"
                        checked={selectedReportIds.includes(r.id)}
                        onChange={() => toggleReportSelection(r.id)}
                      />
                    </td>
                    <td>
                      <strong>{r.originalFilename}</strong>
                      <div style={{ fontSize: '0.78rem', color: 'var(--text-muted)' }}>{r.ocrConfidenceNote}</div>
                    </td>
                    <td>{r.reportCategory}</td>
                    <td>{r.reportDate || '—'}</td>
                    <td><span className="badge badge-purple">{r.extractionMethod}</span></td>
                    <td><StatusBadge status={r.analysisStatus} /></td>
                    <td>
                      <div style={{ display: 'flex', gap: 6, flexWrap: 'wrap' }}>
                        <button className="btn btn-outline btn-sm" onClick={() => setPreviewTextReport(r)}>
                          Extracted Text
                        </button>
                        <button
                          className="btn btn-green btn-sm"
                          disabled={analyzing}
                          onClick={() => handleAnalyzeSelected([r.id])}
                        >
                          <Sparkles size={14} /> Analyze
                        </button>
                      </div>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}
      </div>

      {/* Generated AI Analyses */}
      <div className="card">
        <div className="card-header">
          <h2 className="card-title"><Sparkles size={18} /> Completed AI Medical Summaries ({analyses.length})</h2>
        </div>
        {analyses.length === 0 ? (
          <div className="empty-state">No AI summaries generated yet.</div>
        ) : (
          <div className="table-wrap">
            <table className="data-table">
              <thead>
                <tr>
                  <th>Code</th>
                  <th>Type</th>
                  <th>Reports Analyzed</th>
                  <th>Attention Level</th>
                  <th>Doctor Status</th>
                  <th>Action</th>
                </tr>
              </thead>
              <tbody>
                {analyses.map((a) => (
                  <tr key={a.id}>
                    <td><strong>{a.analysisCode}</strong></td>
                    <td><StatusBadge status={a.analysisType} /></td>
                    <td>{a.reportNamesSummary}</td>
                    <td>{a.attentionLevel}</td>
                    <td><StatusBadge status={a.reviewStatus} /></td>
                    <td>
                      <button className="btn btn-primary btn-sm" onClick={() => setSelectedAnalysis(a)}>
                        <Eye size={14} /> View Summary & PDF
                      </button>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}
      </div>

      {previewTextReport && (
        <div className="modal-backdrop" onClick={() => setPreviewTextReport(null)}>
          <div className="modal-card" onClick={(e) => e.stopPropagation()}>
            <div className="card-header">
              <h3 className="card-title">Extracted Text – {previewTextReport.originalFilename}</h3>
              <button className="btn btn-outline btn-sm" onClick={() => setPreviewTextReport(null)}>Close</button>
            </div>
            <p style={{ fontSize: '0.85rem', color: 'var(--text-muted)', marginBottom: 10 }}>
              Method: {previewTextReport.extractionMethod} • {previewTextReport.ocrConfidenceNote}
            </p>
            <pre
              style={{
                whiteSpace: 'pre-wrap',
                backgroundColor: 'var(--bg-page)',
                padding: 14,
                borderRadius: 10,
                border: '1px solid var(--border-soft)',
                fontSize: '0.86rem',
                maxHeight: 380,
                overflowY: 'auto',
              }}
            >
              {previewTextReport.extractedTextPreview || 'No readable text extracted.'}
            </pre>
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
