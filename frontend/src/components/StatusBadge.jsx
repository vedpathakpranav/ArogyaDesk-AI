import React from 'react';

export default function StatusBadge({ status }) {
  if (!status) return null;
  const s = String(status).toUpperCase();

  let cls = 'badge-purple';
  if (['NORMAL', 'CONFIRMED', 'COMPLETED', 'REVIEWED', 'ANALYZED'].includes(s)) {
    cls = 'badge-green';
  } else if (
    ['HIGH', 'LOW', 'ABNORMAL', 'CANCELLED', 'FAILED', 'NEEDS_FURTHER_INVESTIGATION', 'MANUAL_VERIFICATION', 'MANUAL_VERIFICATION_NEEDED', 'PENDING_AI_REVIEW'].includes(s)
  ) {
    cls = 'badge-cream';
  } else if (['PENDING', 'PENDING_REVIEW', 'FOLLOW_UP_REQUIRED', 'EXTRACTED', 'UPLOADED'].includes(s)) {
    cls = 'badge-secondary';
  }

  return <span className={`badge ${cls}`}>{s.replaceAll('_', ' ')}</span>;
}
