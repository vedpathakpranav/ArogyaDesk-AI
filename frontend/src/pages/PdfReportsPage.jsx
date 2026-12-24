import React, { useEffect, useState } from 'react';
import { FileDown, Eye, Download, Printer, X } from 'lucide-react';
import DashboardLayout from '../layouts/DashboardLayout';
import { pdfApi } from '../services/api';

export default function PdfReportsPage() {
  const [pdfs, setPdfs] = useState([]);
  const [loading, setLoading] = useState(true);
  const [previewUrl, setPreviewUrl] = useState('');
  const [previewTitle, setPreviewTitle] = useState('');
  const [error, setError] = useState('');

  useEffect(() => {
    pdfApi
      .list()
      .then(setPdfs)
      .catch((err) => setError(err.response?.data?.message || 'Unable to load medical PDFs.'))
      .finally(() => setLoading(false));
  }, []);

  const openPdf = async (pdf, mode) => {
    setError('');
    try {
      const blob = await pdfApi.downloadBlob(pdf.id, mode === 'download' ? 'attachment' : 'inline');
      const url = URL.createObjectURL(blob);
      if (mode === 'download') {
        const a = document.createElement('a');
        a.href = url;
        a.download = pdf.fileName;
        document.body.appendChild(a);
        a.click();
        a.remove();
        setTimeout(() => URL.revokeObjectURL(url), 10000);
      } else if (mode === 'print') {
        const win = window.open(url, '_blank');
        if (win) win.onload = () => win.print();
      } else {
        if (previewUrl) URL.revokeObjectURL(previewUrl);
        setPreviewUrl(url);
        setPreviewTitle(`${pdf.pdfReportId} – ${pdf.patientName}`);
      }
    } catch (err) {
      setError('Failed to fetch medical PDF.');
    }
  };

  return (
    <DashboardLayout title="Official Alisha Clinic Medical PDFs">
      {error && <div className="alert alert-cream">{error}</div>}

      <div className="card" style={{ marginBottom: 22 }}>
        <div className="card-header">
          <h2 className="card-title"><FileDown size={19} /> Generated Preliminary Summary PDFs ({pdfs.length})</h2>
        </div>

        {loading ? (
          <div className="empty-state"><span className="spinner" /> Loading generated PDFs...</div>
        ) : pdfs.length === 0 ? (
          <div className="empty-state">
            No generated PDFs yet. Analyze a report to automatically generate an Alisha Clinic preliminary summary PDF.
          </div>
        ) : (
          <div className="table-wrap">
            <table className="data-table">
              <thead>
                <tr>
                  <th>PDF Report ID</th>
                  <th>Patient</th>
                  <th>Analysis Code</th>
                  <th>Generated Date</th>
                  <th>Actions</th>
                </tr>
              </thead>
              <tbody>
                {pdfs.map((p) => (
                  <tr key={p.id}>
                    <td><strong>{p.pdfReportId}</strong></td>
                    <td>{p.patientName} ({p.patientCode})</td>
                    <td><span className="badge badge-purple">{p.analysisCode}</span></td>
                    <td>{p.generatedAt?.replace('T', ' ').slice(0, 16)}</td>
                    <td>
                      <div style={{ display: 'flex', gap: 8, flexWrap: 'wrap' }}>
                        <button className="btn btn-primary btn-sm" onClick={() => openPdf(p, 'preview')}>
                          <Eye size={14} /> Preview
                        </button>
                        <button className="btn btn-green btn-sm" onClick={() => openPdf(p, 'download')}>
                          <Download size={14} /> Download
                        </button>
                        <button className="btn btn-cream btn-sm" onClick={() => openPdf(p, 'print')}>
                          <Printer size={14} /> Print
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

      {previewUrl && (
        <div className="card">
          <div className="card-header">
            <h3 className="card-title">PDF Preview – {previewTitle}</h3>
            <button
              className="btn btn-outline btn-sm"
              onClick={() => {
                URL.revokeObjectURL(previewUrl);
                setPreviewUrl('');
              }}
            >
              <X size={15} /> Close Preview
            </button>
          </div>
          <iframe
            src={previewUrl}
            title="Medical Summary PDF Preview"
            style={{ width: '100%', height: 640, border: '1px solid var(--border-soft)', borderRadius: 10 }}
          />
        </div>
      )}
    </DashboardLayout>
  );
}
