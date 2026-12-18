import React, { useState } from 'react';
import {
  ArrowLeft,
  AlertTriangle,
  CheckCircle2,
  XCircle,
  Plus,
  Trash2,
  Save,
  DollarSign,
} from 'lucide-react';
import { getInvoiceFileUrl, updateInvoice } from '../api';
import { InvoiceDetailResponse, InvoiceStatus, LineItem } from '../types';
import { StatusBadge } from './StatusBadge';

interface InvoiceDetailProps {
  detail: InvoiceDetailResponse;
  onBack: () => void;
  onUpdated: (detail: InvoiceDetailResponse) => void;
}

export const InvoiceDetail: React.FC<InvoiceDetailProps> = ({
  detail,
  onBack,
  onUpdated,
}) => {
  const { invoice, validation, duplicates, auditHistory } = detail;

  const [vendorName, setVendorName] = useState(invoice.vendorName ?? '');
  const [invoiceNumber, setInvoiceNumber] = useState(invoice.invoiceNumber ?? '');
  const [invoiceDate, setInvoiceDate] = useState(invoice.invoiceDate ?? '');
  const [dueDate, setDueDate] = useState(invoice.dueDate ?? '');
  const [currency, setCurrency] = useState(invoice.currency ?? 'USD');
  const [subtotal, setSubtotal] = useState(invoice.subtotal?.toString() ?? '');
  const [tax, setTax] = useState(invoice.tax?.toString() ?? '');
  const [total, setTotal] = useState(invoice.total?.toString() ?? '');
  const [paymentReference, setPaymentReference] = useState(invoice.paymentReference ?? '');
  const [lineItems, setLineItems] = useState<LineItem[]>(invoice.lineItems || []);
  const [requestedStatus, setRequestedStatus] = useState<InvoiceStatus>(invoice.status);

  const [saving, setSaving] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [successMsg, setSuccessMsg] = useState<string | null>(null);

  const fieldStatuses: Record<string, string> = invoice.fieldStatusJson
    ? JSON.parse(invoice.fieldStatusJson)
    : {};

  const parseNum = (val: string): number | null => {
    if (!val.trim()) return null;
    const n = Number(val);
    return Number.isNaN(n) ? null : n;
  };

  const handleSave = async (e: React.FormEvent) => {
    e.preventDefault();
    setSaving(true);
    setError(null);
    setSuccessMsg(null);
    try {
      const updated = await updateInvoice(invoice.id, {
        vendorName: vendorName.trim() || null,
        invoiceNumber: invoiceNumber.trim() || null,
        invoiceDate: invoiceDate.trim() || null,
        dueDate: dueDate.trim() || null,
        currency: currency.trim() || null,
        lineItems,
        subtotal: parseNum(subtotal),
        tax: parseNum(tax),
        total: parseNum(total),
        paymentReference: paymentReference.trim() || null,
        requestedStatus,
      });
      onUpdated(updated);
      setSuccessMsg('Reviewed record saved and re-validated.');
      onBack();
    } catch (err: unknown) {
      setError(err instanceof Error ? err.message : 'Failed to save changes.');
    } finally {
      setSaving(false);
    }
  };

  const addLineItem = () => {
    setLineItems([
      ...lineItems,
      { description: '', quantity: 1, unitPrice: 0, lineTotal: 0 },
    ]);
  };

  const updateLineItem = (idx: number, patch: Partial<LineItem>) => {
    setLineItems(lineItems.map((item, i) => (i === idx ? { ...item, ...patch } : item)));
  };

  const removeLineItem = (idx: number) => {
    setLineItems(lineItems.filter((_, i) => i !== idx));
  };

  const renderFieldBadge = (key: string) => {
    const st = fieldStatuses[key];
    if (!st) return null;
    if (st === 'Present') {
      return <span className="text-[11px] font-medium text-emerald-700">Present</span>;
    }
    if (st === 'Needs checking') {
      return <span className="text-[11px] font-medium text-red-700">Needs checking</span>;
    }
    return <span className="text-[11px] font-medium text-amber-700">Missing</span>;
  };

  return (
    <div className="space-y-6">
      <div className="flex flex-wrap items-center justify-between gap-4">
        <div className="flex items-center gap-3">
          <h2 className="text-xl font-semibold text-slate-900">
            Invoice #{invoice.id} {invoice.vendorName ? `— ${invoice.vendorName}` : ''}
          </h2>
          <StatusBadge status={invoice.status} />
          {invoice.demoRecord && (
            <span className="rounded bg-blue-100 px-2 py-0.5 text-xs font-medium text-blue-800">
              Demo Fixture
            </span>
          )}
        </div>
      </div>

      {invoice.extractionMessage && invoice.extractionStatus !== 'AI_EXTRACTED' && (
        <div className="rounded-md bg-blue-50 border border-blue-200 p-3 text-sm text-blue-900">
          {invoice.extractionMessage}
        </div>
      )}

      {/* Duplicate Alerts */}
      {(duplicates.exactDuplicate || duplicates.nearDuplicateWarning) && (
        <div
          className={`rounded-md border p-4 space-y-2 ${
            duplicates.exactDuplicate
              ? 'bg-red-50 border-red-300 text-red-900'
              : 'bg-amber-50 border-amber-300 text-amber-900'
          }`}
        >
          <div className="flex items-center gap-2 font-semibold text-sm">
            <AlertTriangle className="h-5 w-5 shrink-0" />
            {duplicates.exactDuplicate
              ? 'Exact Duplicate Detected (Normalized Vendor + Invoice Number)'
              : 'Possible Near-Duplicate Warning (Same Total & Date)'}
          </div>
          <ul className="list-disc pl-5 text-sm space-y-1">
            {duplicates.matches.map((m, idx) => (
              <li key={idx}>{m.explanation}</li>
            ))}
          </ul>
        </div>
      )}

      {/* Arithmetic Validation (hide green banner when exact duplicate is detected) */}
      {(!duplicates.exactDuplicate || !validation.valid) && (
        <div
          className={`rounded-md border p-4 ${
            validation.valid
              ? 'bg-emerald-50 border-emerald-200 text-emerald-900'
              : 'bg-red-50 border-red-300 text-red-900'
          }`}
        >
        <div className="flex items-center gap-2 font-semibold text-sm">
          {validation.valid ? (
            <>
              <CheckCircle2 className="h-5 w-5 text-emerald-600" />
              <span>
                Arithmetic Validated ({validation.currency}, tolerance ±{validation.toleranceUsed})
              </span>
            </>
          ) : (
            <>
              <XCircle className="h-5 w-5 text-red-600" />
              <span>
                Arithmetic Discrepancies Found ({validation.discrepancies.length})
              </span>
            </>
          )}
        </div>
        {!validation.valid && (
          <ul className="mt-2 list-disc pl-5 text-sm space-y-1">
            {validation.discrepancies.map((d, idx) => (
              <li key={idx}>{d.explanation}</li>
            ))}
          </ul>
        )}
        </div>
      )}

      {/* Side-by-side Preview & Editable Form */}
      <div className="grid grid-cols-1 lg:grid-cols-2 gap-6">
        {/* Left: Document Preview */}
        <div className="rounded-lg border border-slate-200 bg-white p-4 flex flex-col">
          <h3 className="text-sm font-semibold text-slate-900 mb-3">
            Source Document Preview {invoice.sourceFileName ? `(${invoice.sourceFileName})` : ''}
          </h3>
          {invoice.sourceFileName ? (
            invoice.sourceMimeType === 'application/pdf' ? (
              <iframe
                src={getInvoiceFileUrl(invoice.id)}
                title="Invoice PDF Preview"
                className="w-full h-[380px] sm:h-[500px] lg:h-[600px] rounded border border-slate-200"
              />
            ) : (
              <img
                src={getInvoiceFileUrl(invoice.id)}
                alt="Invoice Preview"
                className="max-h-[600px] w-auto object-contain rounded border border-slate-200"
              />
            )
          ) : (
            <div className="flex-1 flex items-center justify-center h-64 bg-slate-50 rounded border border-dashed border-slate-300 text-sm text-slate-500">
              No source file attached (manual or seeded demo record).
            </div>
          )}
        </div>

        {/* Right: Editable Extraction Form */}
        <form
          onSubmit={handleSave}
          className="rounded-lg border border-slate-200 bg-white p-5 space-y-4"
        >
          <h3 className="text-sm font-semibold text-slate-900">
            Extracted & Reviewed Fields
          </h3>

          {error && (
            <div className="rounded bg-red-50 border border-red-200 p-2.5 text-sm text-red-800">
              {error}
            </div>
          )}
          {successMsg && (
            <div className="rounded bg-emerald-50 border border-emerald-200 p-2.5 text-sm text-emerald-800">
              {successMsg}
            </div>
          )}

          <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">
            <div>
              <div className="flex justify-between">
                <label className="block text-xs font-medium text-slate-700">Vendor Name</label>
                {renderFieldBadge('vendorName')}
              </div>
              <input
                type="text"
                value={vendorName}
                onChange={(e) => setVendorName(e.target.value)}
                className="mt-1 w-full rounded-md border border-slate-300 px-3 py-1.5 text-sm"
              />
            </div>
            <div>
              <div className="flex justify-between">
                <label className="block text-xs font-medium text-slate-700">Invoice Number</label>
                {renderFieldBadge('invoiceNumber')}
              </div>
              <input
                type="text"
                value={invoiceNumber}
                onChange={(e) => setInvoiceNumber(e.target.value)}
                className="mt-1 w-full rounded-md border border-slate-300 px-3 py-1.5 text-sm"
              />
            </div>
            <div>
              <div className="flex justify-between">
                <label className="block text-xs font-medium text-slate-700">Invoice Date</label>
                {renderFieldBadge('invoiceDate')}
              </div>
              <input
                type="text"
                placeholder="YYYY-MM-DD"
                value={invoiceDate}
                onChange={(e) => setInvoiceDate(e.target.value)}
                className="mt-1 w-full rounded-md border border-slate-300 px-3 py-1.5 text-sm"
              />
            </div>
            {dueDate && (
              <div>
                <div className="flex justify-between">
                  <label className="block text-xs font-medium text-slate-700">Due Date</label>
                  {renderFieldBadge('dueDate')}
                </div>
                <input
                  type="text"
                  placeholder="YYYY-MM-DD"
                  value={dueDate}
                  onChange={(e) => setDueDate(e.target.value)}
                  className="mt-1 w-full rounded-md border border-slate-300 px-3 py-1.5 text-sm"
                />
              </div>
            )}
            <div>
              <div className="flex justify-between">
                <label className="block text-xs font-medium text-slate-700">Currency</label>
                {renderFieldBadge('currency')}
              </div>
              <input
                type="text"
                value={currency}
                onChange={(e) => setCurrency(e.target.value)}
                className="mt-1 w-full rounded-md border border-slate-300 px-3 py-1.5 text-sm"
              />
            </div>
            {paymentReference && (
              <div>
                <div className="flex justify-between">
                  <label className="block text-xs font-medium text-slate-700">Payment Reference</label>
                  {renderFieldBadge('paymentReference')}
                </div>
                <input
                  type="text"
                  value={paymentReference}
                  onChange={(e) => setPaymentReference(e.target.value)}
                  className="mt-1 w-full rounded-md border border-slate-300 px-3 py-1.5 text-sm"
                />
              </div>
            )}
          </div>

          {/* Line Items */}
          <div className="pt-2">
            <div className="flex items-center justify-between mb-2">
              <label className="text-xs font-medium text-slate-700">Line Items</label>
              <button
                type="button"
                onClick={addLineItem}
                className="inline-flex items-center gap-1 text-xs font-medium text-blue-700 hover:text-blue-900"
              >
                <Plus className="h-3.5 w-3.5" /> Add Line
              </button>
            </div>
            <div className="space-y-2">
              {lineItems.map((item, idx) => (
                <div key={idx} className="grid grid-cols-6 sm:grid-cols-12 gap-2 items-center rounded border border-slate-100 p-2 sm:border-0 sm:p-0">
                  <input
                    type="text"
                    placeholder="Description"
                    value={item.description ?? ''}
                    onChange={(e) => updateLineItem(idx, { description: e.target.value })}
                    className="col-span-6 sm:col-span-5 rounded border border-slate-300 px-2 py-1 text-xs"
                  />
                  <input
                    type="number"
                    step="any"
                    placeholder="Qty"
                    value={item.quantity ?? ''}
                    onChange={(e) =>
                      updateLineItem(idx, {
                        quantity: e.target.value ? Number(e.target.value) : null,
                      })
                    }
                    className="col-span-2 sm:col-span-2 rounded border border-slate-300 px-2 py-1 text-xs"
                  />
                  <input
                    type="number"
                    step="any"
                    placeholder="Price"
                    value={item.unitPrice ?? ''}
                    onChange={(e) =>
                      updateLineItem(idx, {
                        unitPrice: e.target.value ? Number(e.target.value) : null,
                      })
                    }
                    className="col-span-2 sm:col-span-2 rounded border border-slate-300 px-2 py-1 text-xs"
                  />
                  <input
                    type="number"
                    step="any"
                    placeholder="Total"
                    value={item.lineTotal ?? ''}
                    onChange={(e) =>
                      updateLineItem(idx, {
                        lineTotal: e.target.value ? Number(e.target.value) : null,
                      })
                    }
                    className="col-span-1 sm:col-span-2 rounded border border-slate-300 px-2 py-1 text-xs"
                  />
                  <button
                    type="button"
                    onClick={() => removeLineItem(idx)}
                    className="col-span-1 text-slate-400 hover:text-red-600 flex justify-center"
                    aria-label="Remove line item"
                  >
                    <Trash2 className="h-4 w-4" />
                  </button>
                </div>
              ))}
            </div>
          </div>

          {/* Totals */}
          <div className="grid grid-cols-1 sm:grid-cols-3 gap-4 pt-2">
            <div>
              <div className="flex justify-between">
                <label className="block text-xs font-medium text-slate-700">Subtotal</label>
                {renderFieldBadge('subtotal')}
              </div>
              <input
                type="number"
                step="any"
                value={subtotal}
                onChange={(e) => setSubtotal(e.target.value)}
                className="mt-1 w-full rounded-md border border-slate-300 px-3 py-1.5 text-sm"
              />
            </div>
            <div>
              <div className="flex justify-between">
                <label className="block text-xs font-medium text-slate-700">Tax</label>
                {renderFieldBadge('tax')}
              </div>
              <input
                type="number"
                step="any"
                value={tax}
                onChange={(e) => setTax(e.target.value)}
                className="mt-1 w-full rounded-md border border-slate-300 px-3 py-1.5 text-sm"
              />
            </div>
            <div>
              <div className="flex justify-between">
                <label className="block text-xs font-medium text-slate-700">Total</label>
                {renderFieldBadge('total')}
              </div>
              <input
                type="number"
                step="any"
                value={total}
                onChange={(e) => setTotal(e.target.value)}
                className="mt-1 w-full rounded-md border border-slate-300 px-3 py-1.5 text-sm font-semibold"
              />
            </div>
          </div>

          <div className="flex flex-wrap items-center justify-between gap-4 pt-3 border-t border-slate-200">
            <div>
              <label className="block text-xs font-medium text-slate-700">Review Status</label>
              <select
                value={requestedStatus}
                onChange={(e) => setRequestedStatus(e.target.value as InvoiceStatus)}
                disabled={invoice.status === 'RECORDED_AS_PAID'}
                className="mt-1 rounded-md border border-slate-300 px-3 py-1.5 text-sm bg-white"
              >
                <option value="NEEDS_REVIEW">Needs Review</option>
                <option value="VERIFIED">Verified (Eligible for Review)</option>
                <option value="POSSIBLE_DUPLICATE">Possible Duplicate</option>
              </select>
            </div>

            <button
              type="submit"
              disabled={saving}
              className="inline-flex items-center gap-1.5 rounded-md bg-slate-900 px-4 py-2 text-sm font-medium text-white hover:bg-slate-800 disabled:opacity-50"
            >
              <Save className="h-4 w-4" />
              {saving ? 'Saving...' : 'Save & Re-validate'}
            </button>
          </div>
        </form>
      </div>

      {/* Audit History */}
      <div className="rounded-lg border border-slate-200 bg-white p-4">
        <h3 className="text-sm font-semibold text-slate-900 mb-3">Review & Audit History</h3>
        <div className="space-y-2 text-xs text-slate-600">
          {auditHistory.map((log) => (
            <div key={log.id} className="flex flex-wrap justify-between border-b border-slate-100 pb-1.5">
              <span>
                <strong className="text-slate-800">{log.action}:</strong> {log.details}
              </span>
              <span className="text-slate-400">{new Date(log.timestamp).toLocaleString()}</span>
            </div>
          ))}
        </div>
      </div>
    </div>
  );
};
