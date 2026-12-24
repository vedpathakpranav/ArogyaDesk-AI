import React, { useEffect, useState } from 'react';
import { TrendingUp, ArrowUpRight, ArrowDownRight, Minus } from 'lucide-react';
import {
  ResponsiveContainer,
  LineChart,
  Line,
  XAxis,
  YAxis,
  CartesianGrid,
  Tooltip,
} from 'recharts';
import DashboardLayout from '../layouts/DashboardLayout';
import { trendApi } from '../services/api';

export default function HealthTrendsPage() {
  const [trends, setTrends] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  useEffect(() => {
    trendApi
      .list()
      .then(setTrends)
      .catch((err) => setError(err.response?.data?.message || 'Could not load health trends.'))
      .finally(() => setLoading(false));
  }, []);

  const directionBadge = (dir) => {
    if (dir === 'INCREASED') {
      return (
        <span className="badge badge-cream">
          <ArrowUpRight size={14} /> INCREASED
        </span>
      );
    }
    if (dir === 'DECREASED') {
      return (
        <span className="badge badge-secondary">
          <ArrowDownRight size={14} /> DECREASED
        </span>
      );
    }
    return (
      <span className="badge badge-green">
        <Minus size={14} /> UNCHANGED
      </span>
    );
  };

  return (
    <DashboardLayout title="My Health Trends">
      {error && <div className="alert alert-cream">{error}</div>}

      <div className="alert alert-purple">
        <TrendingUp size={18} style={{ flexShrink: 0, marginTop: 2 }} />
        <div>
          <strong>Clinical Context Note:</strong> Health Trends compare only comparable laboratory parameters with matching units across your uploaded reports over time. Always consult Dr. Alisha to interpret whether a numerical change indicates clinical improvement or requires follow-up.
        </div>
      </div>

      {loading ? (
        <div className="card empty-state"><span className="spinner" /> Computing comparable trends...</div>
      ) : trends.length === 0 ? (
        <div className="card empty-state">
          <TrendingUp size={36} color="#774D78" style={{ marginBottom: 10 }} />
          <h3 style={{ color: 'var(--primary-purple)', marginBottom: 6 }}>No Multi-Date Trends Available Yet</h3>
          <p style={{ maxWidth: 520, margin: '0 auto' }}>
            Upload and analyze at least two reports containing the same test parameter (e.g., Hemoglobin or Blood Sugar across different dates) to visualize your trend chart here.
          </p>
        </div>
      ) : (
        <div style={{ display: 'flex', flexDirection: 'column', gap: 20 }}>
          {trends.map((t) => (
            <div key={t.id} className="card">
              <div className="card-header">
                <div>
                  <h2 className="card-title">{t.testName} {t.unit ? `(${t.unit})` : ''}</h2>
                  <span style={{ fontSize: '0.84rem', color: 'var(--text-muted)' }}>
                    Printed Reference Range: {t.referenceRange || 'Not provided'}
                  </span>
                </div>
                {directionBadge(t.changeDirection)}
              </div>

              <div className="stats-grid" style={{ marginBottom: 16 }}>
                <div className="stat-card">
                  <div>
                    <div className="stat-label">Previous Value ({t.previousDate || 'Earlier'})</div>
                    <div className="stat-value" style={{ fontSize: '1.35rem' }}>
                      {t.previousValue} {t.unit}
                    </div>
                  </div>
                </div>
                <div className="stat-card accent-green">
                  <div>
                    <div className="stat-label">Latest Value ({t.latestDate || 'Recent'})</div>
                    <div className="stat-value" style={{ fontSize: '1.35rem' }}>
                      {t.latestValue} {t.unit}
                    </div>
                  </div>
                </div>
                <div className="stat-card accent-cream">
                  <div>
                    <div className="stat-label">Numerical Difference</div>
                    <div className="stat-value" style={{ fontSize: '1.35rem' }}>
                      {t.differenceValue > 0 ? `+${t.differenceValue}` : t.differenceValue} {t.unit}
                    </div>
                  </div>
                </div>
              </div>

              <p style={{ fontSize: '0.92rem', marginBottom: 16, color: 'var(--text-dark)' }}>{t.explanation}</p>

              {t.history?.length >= 2 && (
                <div style={{ width: '100%', height: 240 }}>
                  <ResponsiveContainer>
                    <LineChart data={t.history}>
                      <CartesianGrid strokeDasharray="3 3" stroke="#e6dcea" />
                      <XAxis dataKey="dateLabel" stroke="#695a6c" />
                      <YAxis stroke="#695a6c" />
                      <Tooltip />
                      <Line
                        type="monotone"
                        dataKey="value"
                        stroke="#774D78"
                        strokeWidth={3}
                        dot={{ r: 5, fill: '#774D78' }}
                        activeDot={{ r: 7, fill: '#AF8EB1' }}
                      />
                    </LineChart>
                  </ResponsiveContainer>
                </div>
              )}
            </div>
          ))}
        </div>
      )}
    </DashboardLayout>
  );
}
