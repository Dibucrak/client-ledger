import { useCallback, useEffect, useState, type FormEvent } from 'react';
import { CheckCircle2, Pencil, Plus, Send, Trash2, X } from 'lucide-react';
import { api, ApiError } from '../lib/api';
import { addDaysIsoDate, formatCurrency, formatDate, todayIsoDate } from '../lib/format';
import type {
  Invoice,
  InvoiceRequest,
  InvoiceStatus,
  PageResponse,
  Project,
} from '../types/api';
import { StatusBadge } from '../components/StatusBadge';
import { ErrorBanner } from '../components/ErrorBanner';
import { Pagination } from '../components/Pagination';

type FilterMode = 'ALL' | InvoiceStatus | 'OVERDUE';

const FILTERS: Array<{ label: string; value: FilterMode }> = [
  { label: 'All', value: 'ALL' },
  { label: 'Draft', value: 'DRAFT' },
  { label: 'Sent', value: 'SENT' },
  { label: 'Paid', value: 'PAID' },
  { label: 'Overdue', value: 'OVERDUE' },
];

export function InvoicesPage() {
  const [data, setData] = useState<PageResponse<Invoice> | null>(null);
  const [projects, setProjects] = useState<Project[]>([]);
  const [filter, setFilter] = useState<FilterMode>('ALL');
  const [page, setPage] = useState(0);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);

  const [modalOpen, setModalOpen] = useState(false);
  const [editing, setEditing] = useState<Invoice | null>(null);
  const [form, setForm] = useState<InvoiceRequest>({
    projectId: '',
    issueDate: todayIsoDate(),
    dueDate: addDaysIsoDate(14),
    notes: '',
    items: [{ description: '', quantity: 1, unitPrice: 0 }],
  });
  const [saving, setSaving] = useState(false);
  const [formError, setFormError] = useState<string | null>(null);
  const [fieldErrors, setFieldErrors] = useState<Record<string, string> | undefined>();

  const load = useCallback(async () => {
    setLoading(true);
    try {
      const statusParam = filter === 'DRAFT' || filter === 'SENT' || filter === 'PAID' ? filter : undefined;
      const overdueOnly = filter === 'OVERDUE';
      const [invRes, projRes] = await Promise.all([
        api.invoices.list({ status: statusParam, overdueOnly, page, size: 10 }),
        api.projects.list({ page: 0, size: 100 }),
      ]);
      setData(invRes);
      setProjects(projRes.content);
      setError(null);
    } catch (err) {
      setError(err instanceof ApiError ? err.message : 'Failed to load invoices');
    } finally {
      setLoading(false);
    }
  }, [filter, page]);

  useEffect(() => {
    load();
  }, [load]);

  function openCreate() {
    const defaultProj = projects[0];
    setEditing(null);
    setForm({
      projectId: defaultProj?.id ?? '',
      issueDate: todayIsoDate(),
      dueDate: addDaysIsoDate(14),
      notes: '',
      items: [{ description: '', quantity: 1, unitPrice: defaultProj?.rate ?? 0 }],
    });
    setFormError(null);
    setFieldErrors(undefined);
    setModalOpen(true);
  }

  function openEdit(invoice: Invoice) {
    setEditing(invoice);
    setForm({
      projectId: invoice.projectId,
      issueDate: invoice.issueDate,
      dueDate: invoice.dueDate,
      notes: invoice.notes ?? '',
      items: invoice.items.map((item) => ({
        description: item.description,
        quantity: item.quantity,
        unitPrice: item.unitPrice,
      })),
    });
    setFormError(null);
    setFieldErrors(undefined);
    setModalOpen(true);
  }

  function updateItem(index: number, patch: Partial<InvoiceRequest['items'][number]>) {
    setForm((prev) => ({
      ...prev,
      items: prev.items.map((item, i) => (i === index ? { ...item, ...patch } : item)),
    }));
  }

  function addItem() {
    setForm((prev) => ({
      ...prev,
      items: [...prev.items, { description: '', quantity: 1, unitPrice: 0 }],
    }));
  }

  function removeItem(index: number) {
    setForm((prev) => ({
      ...prev,
      items: prev.items.filter((_, i) => i !== index),
    }));
  }

  const formSubtotal = form.items.reduce(
    (sum, item) => sum + (Number(item.quantity) || 0) * (Number(item.unitPrice) || 0),
    0,
  );

  async function handleSave(e: FormEvent) {
    e.preventDefault();
    setSaving(true);
    setFormError(null);
    setFieldErrors(undefined);
    try {
      const payload: InvoiceRequest = {
        ...form,
        items: form.items.map((item) => ({
          description: item.description,
          quantity: Number(item.quantity),
          unitPrice: Number(item.unitPrice),
        })),
      };
      if (editing) {
        await api.invoices.update(editing.id, payload);
      } else {
        await api.invoices.create(payload);
      }
      setModalOpen(false);
      await load();
    } catch (err) {
      if (err instanceof ApiError) {
        setFormError(err.message);
        setFieldErrors(err.fieldErrors);
      } else {
        setFormError('Failed to save invoice');
      }
    } finally {
      setSaving(false);
    }
  }

  async function handleTransition(invoice: Invoice, nextStatus: InvoiceStatus) {
    try {
      await api.invoices.transition(invoice.id, nextStatus);
      await load();
    } catch (err) {
      setError(err instanceof ApiError ? err.message : 'Status update failed');
    }
  }

  async function handleDelete(invoice: Invoice) {
    if (!window.confirm(`Delete draft invoice ${invoice.invoiceNumber}?`)) return;
    try {
      await api.invoices.remove(invoice.id);
      await load();
    } catch (err) {
      setError(err instanceof ApiError ? err.message : 'Failed to delete invoice');
    }
  }

  return (
    <div className="space-y-6">
      <div className="flex flex-wrap items-center justify-between gap-3">
        <div>
          <h1 className="text-2xl font-bold tracking-tight text-slate-900">Invoices</h1>
          <p className="text-sm text-slate-500">
            Create itemized invoices, advance status (DRAFT → SENT → PAID), and track overdue payments.
          </p>
        </div>
        <button
          onClick={openCreate}
          disabled={projects.length === 0}
          className="inline-flex items-center gap-1.5 rounded-lg bg-indigo-600 px-4 py-2 text-sm font-medium text-white hover:bg-indigo-700 disabled:cursor-not-allowed disabled:opacity-50"
          title={projects.length === 0 ? 'Create a project first' : undefined}
        >
          <Plus className="h-4 w-4" /> New Invoice
        </button>
      </div>

      <ErrorBanner message={error} onDismiss={() => setError(null)} />

      <div className="rounded-xl border border-slate-200 bg-white p-5 shadow-sm">
        <div className="mb-4 flex flex-wrap gap-2">
          {FILTERS.map((tab) => {
            const active = filter === tab.value;
            return (
              <button
                key={tab.value}
                onClick={() => {
                  setPage(0);
                  setFilter(tab.value);
                }}
                className={`rounded-lg px-3 py-1.5 text-xs font-medium transition ${
                  active
                    ? 'bg-indigo-600 text-white'
                    : 'bg-slate-100 text-slate-600 hover:bg-slate-200'
                }`}
              >
                {tab.label}
              </button>
            );
          })}
        </div>

        {loading ? (
          <div className="py-10 text-center text-sm text-slate-500">Loading invoices...</div>
        ) : !data || data.content.length === 0 ? (
          <div className="py-10 text-center text-sm text-slate-500">
            {projects.length === 0
              ? 'Create a project first to start issuing invoices.'
              : 'No invoices match this filter.'}
          </div>
        ) : (
          <>
            <div className="overflow-x-auto">
              <table className="w-full text-left text-sm">
                <thead className="border-b border-slate-200 text-xs uppercase text-slate-500">
                  <tr>
                    <th className="py-3 pr-4">Invoice</th>
                    <th className="px-4 py-3">Client / Project</th>
                    <th className="px-4 py-3">Issued / Due</th>
                    <th className="px-4 py-3">Status</th>
                    <th className="px-4 py-3 text-right">Total</th>
                    <th className="py-3 pl-4 text-right">Actions</th>
                  </tr>
                </thead>
                <tbody className="divide-y divide-slate-100">
                  {data.content.map((inv) => (
                    <tr key={inv.id} className="hover:bg-slate-50">
                      <td className="py-3.5 pr-4 font-mono text-xs font-semibold text-slate-800">
                        {inv.invoiceNumber}
                      </td>
                      <td className="px-4 py-3.5">
                        <div className="font-medium text-slate-900">{inv.clientName}</div>
                        <div className="text-xs text-slate-500">{inv.projectName}</div>
                      </td>
                      <td className="px-4 py-3.5 text-xs text-slate-600">
                        <div>Issued: {formatDate(inv.issueDate)}</div>
                        <div className={inv.overdue ? 'font-semibold text-rose-600' : 'text-slate-500'}>
                          Due: {formatDate(inv.dueDate)}
                        </div>
                      </td>
                      <td className="px-4 py-3.5">
                        <StatusBadge status={inv.status} overdue={inv.overdue} />
                      </td>
                      <td className="px-4 py-3.5 text-right font-semibold text-slate-900">
                        {formatCurrency(inv.totalAmount)}
                      </td>
                      <td className="py-3.5 pl-4 text-right">
                        <div className="inline-flex items-center gap-1">
                          {inv.status === 'DRAFT' && (
                            <>
                              <button
                                onClick={() => handleTransition(inv, 'SENT')}
                                className="inline-flex items-center gap-1 rounded-lg bg-blue-50 px-2.5 py-1 text-xs font-medium text-blue-700 hover:bg-blue-100"
                                title="Mark as Sent"
                              >
                                <Send className="h-3.5 w-3.5" /> Send
                              </button>
                              <button
                                onClick={() => openEdit(inv)}
                                className="rounded-lg p-1.5 text-slate-500 hover:bg-slate-100 hover:text-indigo-600"
                                title="Edit draft"
                              >
                                <Pencil className="h-4 w-4" />
                              </button>
                              <button
                                onClick={() => handleDelete(inv)}
                                className="rounded-lg p-1.5 text-slate-500 hover:bg-rose-50 hover:text-rose-600"
                                title="Delete draft"
                              >
                                <Trash2 className="h-4 w-4" />
                              </button>
                            </>
                          )}
                          {inv.status === 'SENT' && (
                            <button
                              onClick={() => handleTransition(inv, 'PAID')}
                              className="inline-flex items-center gap-1 rounded-lg bg-emerald-50 px-2.5 py-1 text-xs font-medium text-emerald-700 hover:bg-emerald-100"
                              title="Mark as Paid"
                            >
                              <CheckCircle2 className="h-3.5 w-3.5" /> Mark Paid
                            </button>
                          )}
                          {inv.status === 'PAID' && (
                            <span className="text-xs text-slate-400">Settled</span>
                          )}
                        </div>
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
            <Pagination
              page={data.page}
              totalPages={data.totalPages}
              totalElements={data.totalElements}
              onPageChange={setPage}
            />
          </>
        )}
      </div>

      {modalOpen && (
        <div className="fixed inset-0 z-50 flex items-center justify-center overflow-y-auto bg-slate-900/40 p-4">
          <div className="w-full max-w-2xl rounded-2xl bg-white p-6 shadow-xl">
            <div className="mb-4 flex items-center justify-between">
              <h2 className="text-lg font-semibold text-slate-900">
                {editing ? `Edit Draft ${editing.invoiceNumber}` : 'New Invoice'}
              </h2>
              <button onClick={() => setModalOpen(false)} className="text-slate-400 hover:text-slate-600">
                <X className="h-5 w-5" />
              </button>
            </div>
            <ErrorBanner message={formError} fieldErrors={fieldErrors} onDismiss={() => setFormError(null)} />
            <form onSubmit={handleSave} className="space-y-4">
              <div className="grid grid-cols-1 gap-4 sm:grid-cols-3">
                <div className="sm:col-span-1">
                  <label className="mb-1 block text-xs font-medium text-slate-700">Project *</label>
                  <select
                    required
                    value={form.projectId}
                    onChange={(e) => setForm({ ...form, projectId: e.target.value })}
                    className="w-full rounded-lg border border-slate-300 bg-white px-3 py-2 text-sm focus:border-indigo-500 focus:outline-none"
                  >
                    {projects.map((p) => (
                      <option key={p.id} value={p.id}>
                        {p.name} — {p.clientName}
                      </option>
                    ))}
                  </select>
                </div>
                <div>
                  <label className="mb-1 block text-xs font-medium text-slate-700">Issue Date *</label>
                  <input
                    type="date"
                    required
                    value={form.issueDate}
                    onChange={(e) => setForm({ ...form, issueDate: e.target.value })}
                    className="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm focus:border-indigo-500 focus:outline-none"
                  />
                </div>
                <div>
                  <label className="mb-1 block text-xs font-medium text-slate-700">Due Date *</label>
                  <input
                    type="date"
                    required
                    value={form.dueDate}
                    onChange={(e) => setForm({ ...form, dueDate: e.target.value })}
                    className="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm focus:border-indigo-500 focus:outline-none"
                  />
                </div>
              </div>

              <div>
                <div className="mb-2 flex items-center justify-between">
                  <label className="text-xs font-semibold uppercase text-slate-600">Line Items *</label>
                  <button
                    type="button"
                    onClick={addItem}
                    className="text-xs font-medium text-indigo-600 hover:text-indigo-700"
                  >
                    + Add Line Item
                  </button>
                </div>
                <div className="space-y-2">
                  {form.items.map((item, idx) => (
                    <div key={idx} className="grid grid-cols-12 items-center gap-2">
                      <input
                        required
                        placeholder="Work description"
                        value={item.description}
                        onChange={(e) => updateItem(idx, { description: e.target.value })}
                        className="col-span-6 rounded-lg border border-slate-300 px-3 py-2 text-sm focus:border-indigo-500 focus:outline-none"
                      />
                      <input
                        type="number"
                        step="0.01"
                        min="0.01"
                        required
                        placeholder="Qty"
                        value={item.quantity}
                        onChange={(e) => updateItem(idx, { quantity: Number(e.target.value) })}
                        className="col-span-2 rounded-lg border border-slate-300 px-2.5 py-2 text-sm focus:border-indigo-500 focus:outline-none"
                      />
                      <input
                        type="number"
                        step="0.01"
                        min="0"
                        required
                        placeholder="Unit USD"
                        value={item.unitPrice}
                        onChange={(e) => updateItem(idx, { unitPrice: Number(e.target.value) })}
                        className="col-span-3 rounded-lg border border-slate-300 px-2.5 py-2 text-sm focus:border-indigo-500 focus:outline-none"
                      />
                      <div className="col-span-1 text-right">
                        {form.items.length > 1 && (
                          <button
                            type="button"
                            onClick={() => removeItem(idx)}
                            className="rounded p-1 text-slate-400 hover:text-rose-600"
                            aria-label="Remove item"
                          >
                            <Trash2 className="h-4 w-4" />
                          </button>
                        )}
                      </div>
                    </div>
                  ))}
                </div>
                <div className="mt-3 flex justify-end border-t border-slate-100 pt-2 text-sm">
                  <span className="text-slate-500">Invoice Total:&nbsp;</span>
                  <strong className="text-slate-900">{formatCurrency(formSubtotal)}</strong>
                </div>
              </div>

              <div>
                <label className="mb-1 block text-xs font-medium text-slate-700">Notes</label>
                <textarea
                  rows={2}
                  value={form.notes ?? ''}
                  onChange={(e) => setForm({ ...form, notes: e.target.value })}
                  placeholder="Payment terms, wire instructions, or milestone notes"
                  className="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm focus:border-indigo-500 focus:outline-none"
                />
              </div>

              <div className="flex justify-end gap-2 pt-2">
                <button
                  type="button"
                  onClick={() => setModalOpen(false)}
                  className="rounded-lg border border-slate-300 px-4 py-2 text-sm font-medium text-slate-700 hover:bg-slate-50"
                >
                  Cancel
                </button>
                <button
                  type="submit"
                  disabled={saving}
                  className="rounded-lg bg-indigo-600 px-4 py-2 text-sm font-medium text-white hover:bg-indigo-700 disabled:opacity-60"
                >
                  {saving ? 'Saving...' : 'Save Draft'}
                </button>
              </div>
            </form>
          </div>
        </div>
      )}
    </div>
  );
}
