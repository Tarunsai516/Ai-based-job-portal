const STATUS_LABELS = {
  APPLIED: 'Application submitted',
  UNDER_REVIEW: 'Under review',
  REVIEWING: 'Under review',
  SHORTLISTED: 'Shortlisted',
  INTERVIEW_SCHEDULED: 'Interview scheduled',
  INTERVIEWING: 'Interviewing',
  INTERVIEW_COMPLETED: 'Interview completed',
  SELECTED: 'Selected',
  REJECTED: 'Rejected',
  WITHDRAWN: 'Withdrawn',
};

export default function ApplicationTimeline({ currentStatus }) {
  const status = typeof currentStatus === 'string' ? currentStatus.trim().toUpperCase().replace(/\s+/g, '_') : '';
  const label = STATUS_LABELS[status] || (status ? status.replace(/_/g, ' ') : 'Status unavailable');
  return (
    <section className="surface p-6 shadow-sm" aria-label="Application status">
      <h3 className="text-sm font-bold text-slate-900 dark:text-slate-100 mb-4">Application Status Tracker</h3>
      <p className="text-sm font-semibold text-slate-900 dark:text-slate-100">{label}</p>
      <p className="text-xs text-slate-500 dark:text-slate-400 mt-1">Latest recorded status</p>
    </section>
  )
}