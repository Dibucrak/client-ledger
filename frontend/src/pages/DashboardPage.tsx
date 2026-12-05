import { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { AlertTriangle, Briefcase, Clock, DollarSign, ArrowRight } from 'lucide-react';
import { api, ApiError } from '../lib/api';
import { formatCurrency, formatDate } from '../lib/format';
import type { DashboardSummary } from '../types/api';
import { StatusBadge } from '../components/StatusBadge';
import { ErrorBanner } from '../components/ErrorBanner';

export function DashboardPage() {
  const [summary, setSummary] = useState<DashboardSummary | null>(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    setLoading(true);
    api.dashboard
      .summary()
      .then((data) => {
        setSummary(data);
        setError(null);
      })
      .catch((err) => setError(err instanceof ApiError ? err.message : 'Failed to load dashboard'))
      .finally(() => setLoading(false));
  }, []);

  if (loading) {
    return (
      <div className="space-y-6">
        <div className="h-8 w-48 animate-pulse rounded bg-slate-200" />
        <div className="grid grid-cols-1 gap-4 sm:grid-cols-2 lg:grid-cols-4">
          {[1, 2, 3, 4].map((n) => (
            <div key={n} className="h-28 animate-pulse rounded-xl bg-white p-5 shadow-sm" />
          ))}
        </div>
      </div>
    );
  }

  return (
    <div className="space-y-6">
      <div className="flex flex-wrap items-center justify-between gap-3">
        <div>
          <h1 className="text-2xl font-bold tracking-tight text-slate-900">Dashboard</h1>
          <p className="text-sm text-slate-500">Live overview of revenue, receivables, and active freelance work.</p>
        </div>
        <Link
          to="/invoices"
          className="inline-flex items-center gap-1.5 rounded-lg bg-indigo-600 px-4 py-2 text-sm font-medium text-white hover:bg-indigo-700"
        >
          Manage Invoices <ArrowRight className="h-4 w-4" />
        </Link>
      </div>

      <ErrorBanner message={error} onDismiss={() => setError(null)} />

      {summary && (
        <>
          <div className="grid grid-cols-1 gap-4 sm:grid-cols-2 lg:grid-cols-4">
            <MetricCard
              label="Collected Revenue"
              value={formatCurrency(summary.collectedRevenue)}
              subtext={`${summary.totalInvoicesCount} total invoices`}
              icon={<DollarSign className="h-5 w-5 text-emerald-600" />}
              accent="bg-emerald-50"
            />
            <MetricCard
              label="Pending Amount"
              value={formatCurrency(summary.pendingAmount)}
              subtext="Sent & awaiting payment"
              icon={<Clock className="h-5 w-5 text-blue-600" />}
              accent="bg-blue-50"
            />
            <MetricCard
              label="Overdue Invoices"
              value={`${summary.overdueInvoicesCount}`}
              subtext={`${formatCurrency(summary.overdueAmount)} past due`}
              icon={<AlertTriangle className="h-5 w-5 text-rose-600" />}
              accent="bg-rose-50"
            />
            <MetricCard
              label="Active Projects"
              value={`${summary.activeProjectsCount}`}
              subtext={`Across ${summary.totalClientsCount} clients`}
              icon={<Briefcase className="h-5 w-5 text-indigo-600" />}
              accent="bg-indigo-50"
            />
          </div>

          <div className="rounded-xl border border-slate-200 bg-white shadow-sm">
            <div className="flex items-center justify-between border-b border-slate-200 px-5 py-4">
              <h2 className="text-base font-semibold text-slate-900">Recent Invoices</h2>
              <Link to="/invoices" className="text-xs font-medium text-indigo-600 hover:text-indigo-700">
                View all
              </Link>
            </div>
            {summary.recentInvoices.length === 0 ? (
              <div className="px-5 py-10 text-center text-sm text-slate-500">
                No invoices yet. Create a client and project to issue your first invoice.
              </div>
            ) : (
              <div className="overflow-x-auto">
                <table className="w-full text-left text-sm">
                  <thead className="border-b border-slate-200 bg-slate-50 text-xs uppercase text-slate-500">
                    <tr>
                      <th className="px-5 py-3">Invoice</th>
                      <th className="px-5 py-3">Client / Project</th>
                      <th className="px-5 py-3">Due Date</th>
                      <th className="px-5 py-3">Status</th>
                      <th className="px-5 py-3 text-right">Amount</th>
                    </tr>
                  </thead>
                  <tbody className="divide-y divide-slate-100">
                    {summary.recentInvoices.map((inv) => (
                      <tr key={inv.id} className="hover:bg-slate-50">
                        <td className="px-5 py-3.5 font-mono text-xs font-semibold text-slate-800">
                          {inv.invoiceNumber}
                        </td>
                        <td className="px-5 py-3.5">
                          <div className="font-medium text-slate-900">{inv.clientName}</div>
                          <div className="text-xs text-slate-500">{inv.projectName}</div>
                        </td>
                        <td className="px-5 py-3.5 text-slate-600">{formatDate(inv.dueDate)}</td>
                        <td className="px-5 py-3.5">
                          <StatusBadge status={inv.status} overdue={inv.overdue} />
                        </td>
                        <td className="px-5 py-3.5 text-right font-semibold text-slate-900">
                          {formatCurrency(inv.totalAmount)}
                        </td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              </div>
            )}
          </div>
        </>
      )}
    </div>
  );
}

function MetricCard({
  label,
  value,
  subtext,
  icon,
  accent,
}: {
  label: string;
  value: string;
  subtext: string;
  icon: React.ReactNode;
  accent: string;
}) {
  return (
    <div className="rounded-xl border border-slate-200 bg-white p-5 shadow-sm">
      <div className="flex items-center justify-between">
        <span className="text-xs font-medium uppercase tracking-wide text-slate-500">{label}</span>
        <div className={`rounded-lg p-2 ${accent}`}>{icon}</div>
      </div>
      <p className="mt-3 text-2xl font-bold tracking-tight text-slate-900">{value}</p>
      <p className="mt-1 text-xs text-slate-500">{subtext}</p>
    </div>
  );
}
