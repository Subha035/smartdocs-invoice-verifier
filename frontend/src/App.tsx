import React, { useEffect, useState, useCallback } from 'react';
import {
  FileCheck2,
  Plus,
  Search,
  AlertCircle,
  RefreshCw,
} from 'lucide-react';
import { fetchDashboard, fetchHealth, fetchInvoiceDetail } from './api';
import {
  DashboardSummaryResponse,
  HealthResponse,
  InvoiceDetailResponse,
  InvoiceStatus,
} from './types';
import { StatusBadge } from './components/StatusBadge';
import { UploadModal } from './components/UploadModal';
import { InvoiceDetail } from './components/InvoiceDetail';

export function App() {
  const [health, setHealth] = useState<HealthResponse | null>(null);
  const [dashboard, setDashboard] = useState<DashboardSummaryResponse | null>(null);
  const [selectedDetail, setSelectedDetail] = useState<InvoiceDetailResponse | null>(null);
  const [showUpload, setShowUpload] = useState(false);

  const [search, setSearch] = useState('');
  const [statusFilter, setStatusFilter] = useState<InvoiceStatus | ''>('');
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);

  const loadData = useCallback(async () => {
    setLoading(true);
    setError(null);
    try {
      const [h, d] = await Promise.all([
        fetchHealth(),
        fetchDashboard(search, statusFilter),
      ]);
      setHealth(h);
      setDashboard(d);
    } catch (err: unknown) {
      setError(err instanceof Error ? err.message : 'Unable to reach backend API.');
    } finally {
      setLoading(false);
    }
  }, [search, statusFilter]);

  useEffect(() => {
    if (window.location.pathname === '/' || window.location.pathname === '') {
      window.history.replaceState({}, '', '/dashboard');
    } else {
      const match = window.location.pathname.match(/^\/invoices\/(\d+)$/);
      if (match) {
        fetchInvoiceDetail(Number(match[1]))
          .then(setSelectedDetail)
          .catch(() => window.history.replaceState({}, '', '/dashboard'));
      }
    }

    const handlePopState = () => {
      const match = window.location.pathname.match(/^\/invoices\/(\d+)$/);
      if (match) {
        fetchInvoiceDetail(Number(match[1]))
          .then(setSelectedDetail)
          .catch(() => setSelectedDetail(null));
      } else {
        setSelectedDetail(null);
      }
    };

    window.addEventListener('popstate', handlePopState);
    return () => window.removeEventListener('popstate', handlePopState);
  }, []);

  useEffect(() => {
    loadData();
  }, [loadData]);

  const openDetail = async (id: number) => {
    try {
      const detail = await fetchInvoiceDetail(id);
      setSelectedDetail(detail);
      window.history.pushState({}, '', `/invoices/${id}`);
    } catch (err: unknown) {
      setError(err instanceof Error ? err.message : 'Failed to load invoice.');
    }
  };

  return (
    <div className="min-h-screen bg-slate-50 text-slate-900">
      {/* Header */}
      <header className="bg-slate-900 text-white border-b border-slate-800">
        <div className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8 py-4 flex flex-wrap items-center justify-between gap-4">
          <div className="flex items-center gap-3">
            <FileCheck2 className="h-7 w-7 text-emerald-400" />
            <div>
              <h1 className="text-lg font-semibold tracking-tight">
                City Council Accounts Payable — SmartDocs Verifier
              </h1>
              <p className="text-xs text-slate-300">
                Human-in-the-loop invoice extraction, deterministic math & duplicate checks
              </p>
            </div>
          </div>

          <div className="flex items-center gap-3">
            {selectedDetail ? (
              <button
                onClick={() => {
                  setSelectedDetail(null);
                  window.history.pushState({}, '', '/dashboard');
                  loadData();
                }}
                className="inline-flex items-center gap-1.5 rounded-md bg-slate-700 px-3.5 py-2 text-sm font-medium text-white hover:bg-slate-600"
              >
                ← Back to Dashboard
              </button>
            ) : (
              <button
                onClick={() => setShowUpload(true)}
                className="inline-flex items-center gap-1.5 rounded-md bg-emerald-600 px-3.5 py-2 text-sm font-medium text-white hover:bg-emerald-500"
              >
                <Plus className="h-4 w-4" />
                Upload Invoice
              </button>
            )}
          </div>
        </div>
      </header>

      <main className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8 py-6 space-y-6">
        {error && (
          <div className="rounded-md bg-red-50 border border-red-200 p-4 text-sm text-red-800 flex items-center justify-between">
            <div className="flex items-center gap-2">
              <AlertCircle className="h-5 w-5 shrink-0" />
              <span>{error}</span>
            </div>
            <button
              onClick={loadData}
              className="inline-flex items-center gap-1 rounded border border-red-300 bg-white px-2.5 py-1 text-xs font-medium text-red-800 hover:bg-red-50"
            >
              <RefreshCw className="h-3.5 w-3.5" /> Retry
            </button>
          </div>
        )}

        {selectedDetail ? (
          <InvoiceDetail
            detail={selectedDetail}
            onBack={() => {
              setSelectedDetail(null);
              window.history.pushState({}, '', '/dashboard');
              loadData();
            }}
            onUpdated={(updated) => setSelectedDetail(updated)}
          />
        ) : (
          <>
            {/* Summary Cards */}
            {dashboard && (
              <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-4">
                <div className="rounded-lg bg-white border border-slate-200 p-4">
                  <p className="text-xs font-medium text-slate-500">Total Invoices</p>
                  <p className="text-2xl font-semibold mt-1">{dashboard.totalCount}</p>
                </div>
                <div className="rounded-lg bg-white border border-slate-200 p-4">
                  <p className="text-xs font-medium text-amber-700">Needs Review</p>
                  <p className="text-2xl font-semibold mt-1 text-amber-900">
                    {dashboard.needsReviewCount}
                  </p>
                </div>
                <div className="rounded-lg bg-white border border-slate-200 p-4">
                  <p className="text-xs font-medium text-red-700">Possible Duplicates</p>
                  <p className="text-2xl font-semibold mt-1 text-red-900">
                    {dashboard.possibleDuplicateCount}
                  </p>
                </div>
                <div className="rounded-lg bg-white border border-slate-200 p-4">
                  <p className="text-xs font-medium text-slate-500">Total Value (Mixed)</p>
                  <p className="text-2xl font-semibold mt-1">
                    ${dashboard.totalAmount.toLocaleString(undefined, { minimumFractionDigits: 2 })}
                  </p>
                </div>
              </div>
            )}

            {/* Search & Filter */}
            <div className="flex flex-wrap items-center gap-3 bg-white p-4 rounded-lg border border-slate-200">
              <div className="relative flex-1 min-w-[220px]">
                <Search className="h-4 w-4 text-slate-400 absolute left-3 top-2.5" />
                <input
                  type="text"
                  placeholder="Search vendor, invoice # or filename..."
                  value={search}
                  onChange={(e) => setSearch(e.target.value)}
                  className="w-full rounded-md border border-slate-300 pl-9 pr-3 py-1.5 text-sm"
                />
              </div>
              <select
                value={statusFilter}
                onChange={(e) => setStatusFilter(e.target.value as InvoiceStatus | '')}
                className="rounded-md border border-slate-300 px-3 py-1.5 text-sm bg-white"
                aria-label="Filter by status"
              >
                <option value="">All Statuses</option>
                <option value="NEEDS_REVIEW">Needs Review</option>
                <option value="VERIFIED">Verified</option>
                <option value="POSSIBLE_DUPLICATE">Possible Duplicate</option>
              </select>
            </div>

            {/* Invoice List (Mobile Cards + Desktop Table) */}
            <div className="rounded-lg border border-slate-200 bg-white overflow-hidden">
              {loading ? (
                <div className="p-8 text-center text-sm text-slate-500">
                  Loading invoices...
                </div>
              ) : !dashboard || dashboard.invoices.length === 0 ? (
                <div className="p-8 text-center text-sm text-slate-500">
                  No invoices found. Click <strong>Upload Invoice</strong> to get started.
                </div>
              ) : (
                <>
                  {/* Mobile Card View */}
                  <div className="divide-y divide-slate-200 md:hidden">
                    {dashboard.invoices.map((inv) => (
                      <div key={inv.id} className="p-4 space-y-2">
                        <div className="flex items-start justify-between gap-2">
                          <div>
                            <p className="font-medium text-slate-900 text-sm">
                              {inv.vendorName || <span className="italic text-slate-400">Missing Vendor</span>}
                            </p>
                            <p className="text-xs text-slate-500">
                              #{inv.id} · {inv.invoiceNumber || 'No Invoice #'} · {inv.invoiceDate || 'No Date'}
                            </p>
                          </div>
                          <span className="font-semibold text-sm text-slate-900 shrink-0">
                            {inv.total != null ? `${inv.currency || ''} ${inv.total.toFixed(2)}` : '—'}
                          </span>
                        </div>
                        <div className="flex items-center justify-between pt-1">
                          <StatusBadge status={inv.status} />
                          <button
                            onClick={() => openDetail(inv.id)}
                            className="rounded border border-slate-300 px-3 py-1 text-xs font-medium text-blue-700 hover:bg-slate-50"
                          >
                            Review
                          </button>
                        </div>
                      </div>
                    ))}
                  </div>

                  {/* Desktop Table View */}
                  <div className="hidden md:block overflow-x-auto">
                    <table className="min-w-full divide-y divide-slate-200 text-sm">
                      <thead className="bg-slate-50 text-left text-xs font-semibold text-slate-600 uppercase">
                        <tr>
                          <th className="px-4 py-3">ID</th>
                          <th className="px-4 py-3">Vendor</th>
                          <th className="px-4 py-3">Invoice #</th>
                          <th className="px-4 py-3">Date</th>
                          <th className="px-4 py-3 text-right">Total</th>
                          <th className="px-4 py-3">Status</th>
                          <th className="px-4 py-3 text-right">Action</th>
                        </tr>
                      </thead>
                      <tbody className="divide-y divide-slate-200">
                        {dashboard.invoices.map((inv) => (
                          <tr key={inv.id} className="hover:bg-slate-50">
                            <td className="px-4 py-3 text-slate-500">#{inv.id}</td>
                            <td className="px-4 py-3 font-medium text-slate-900">
                              {inv.vendorName || <span className="italic text-slate-400">Missing</span>}
                            </td>
                            <td className="px-4 py-3 text-slate-700">
                              {inv.invoiceNumber || <span className="italic text-slate-400">Missing</span>}
                            </td>
                            <td className="px-4 py-3 text-slate-600">{inv.invoiceDate || '—'}</td>
                            <td className="px-4 py-3 text-right font-medium">
                              {inv.total != null
                                ? `${inv.currency || ''} ${inv.total.toFixed(2)}`
                                : '—'}
                            </td>
                            <td className="px-4 py-3">
                              <StatusBadge status={inv.status} />
                            </td>
                            <td className="px-4 py-3 text-right">
                              <button
                                onClick={() => openDetail(inv.id)}
                                className="text-blue-700 hover:text-blue-900 font-medium text-xs"
                              >
                                Review
                              </button>
                            </td>
                          </tr>
                        ))}
                      </tbody>
                    </table>
                  </div>
                </>
              )}
            </div>
          </>
        )}
      </main>

      {showUpload && (
        <UploadModal
          aiConfigured={health?.aiConfigured ?? false}
          onClose={() => setShowUpload(false)}
          onSuccess={(detail) => {
            setShowUpload(false);
            setSelectedDetail(detail);
            window.history.pushState({}, '', `/invoices/${detail.invoice.id}`);
            loadData();
          }}
        />
      )}
    </div>
  );
}

export default App;
