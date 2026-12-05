import type { InvoiceStatus, ProjectStatus } from '../types/api';

const STYLES: Record<string, string> = {
  ACTIVE: 'bg-emerald-50 text-emerald-700 ring-emerald-600/20',
  PAUSED: 'bg-amber-50 text-amber-700 ring-amber-600/20',
  COMPLETED: 'bg-slate-100 text-slate-700 ring-slate-600/20',
  DRAFT: 'bg-slate-100 text-slate-700 ring-slate-600/20',
  SENT: 'bg-blue-50 text-blue-700 ring-blue-600/20',
  PAID: 'bg-emerald-50 text-emerald-700 ring-emerald-600/20',
  OVERDUE: 'bg-rose-50 text-rose-700 ring-rose-600/20',
};

export function StatusBadge({
  status,
  overdue = false,
}: {
  status: ProjectStatus | InvoiceStatus;
  overdue?: boolean;
}) {
  const label = overdue ? 'OVERDUE' : status;
  const cls = STYLES[label] ?? STYLES.DRAFT;
  return (
    <span className={`inline-flex items-center rounded-full px-2.5 py-0.5 text-xs font-medium ring-1 ring-inset ${cls}`}>
      {label}
    </span>
  );
}
