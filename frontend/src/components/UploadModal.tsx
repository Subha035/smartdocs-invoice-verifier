import React, { useState } from 'react';
import { Upload, X, AlertTriangle, FileText } from 'lucide-react';
import { createManualInvoice, uploadInvoiceFile } from '../api';
import { InvoiceDetailResponse } from '../types';

interface UploadModalProps {
  aiConfigured: boolean;
  onClose: () => void;
  onSuccess: (detail: InvoiceDetailResponse) => void;
}

export const UploadModal: React.FC<UploadModalProps> = ({
  aiConfigured,
  onClose,
  onSuccess,
}) => {
  const [file, setFile] = useState<File | null>(null);
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState<string | null>(null);

  const handleUpload = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!file) {
      setError('Please select a PDF, PNG or JPG invoice file.');
      return;
    }
    setLoading(true);
    setError(null);
    try {
      const detail = await uploadInvoiceFile(file);
      onSuccess(detail);
    } catch (err: unknown) {
      setError(err instanceof Error ? err.message : 'Upload failed.');
    } finally {
      setLoading(false);
    }
  };

  const handleManualEntry = async () => {
    setLoading(true);
    setError(null);
    try {
      const detail = await createManualInvoice({
        vendorName: null,
        invoiceNumber: null,
        invoiceDate: null,
        dueDate: null,
        currency: 'USD',
        lineItems: [],
        subtotal: null,
        tax: null,
        total: null,
        paymentReference: null,
      });
      onSuccess(detail);
    } catch (err: unknown) {
      setError(err instanceof Error ? err.message : 'Failed to create manual record.');
    } finally {
      setLoading(false);
    }
  };

  return (
    <div
      className="fixed inset-0 z-50 flex items-center justify-center bg-slate-900/50 p-4"
      role="dialog"
      aria-modal="true"
      aria-labelledby="upload-modal-title"
    >
      <div className="w-full max-w-lg rounded-lg bg-white shadow-xl border border-slate-200">
        <div className="flex items-center justify-between border-b border-slate-200 px-6 py-4">
          <h2 id="upload-modal-title" className="text-lg font-semibold text-slate-900">
            Upload Supplier Invoice
          </h2>
          <button
            onClick={onClose}
            className="rounded p-1 text-slate-500 hover:bg-slate-100 hover:text-slate-700"
            aria-label="Close upload dialog"
          >
            <X className="h-5 w-5" />
          </button>
        </div>

        <form onSubmit={handleUpload} className="p-6 space-y-4">
          {!aiConfigured && (
            <div className="rounded-md bg-amber-50 border border-amber-200 p-3 text-sm text-amber-900 flex gap-2">
              <AlertTriangle className="h-5 w-5 shrink-0 text-amber-600" />
              <div>
                <p className="font-medium">AI Extraction Unavailable</p>
                <p className="text-xs mt-0.5">
                  <code>GEMINI_API_KEY</code> is not configured on the backend. You can still upload
                  the document for preview and enter fields manually or start a blank manual entry.
                </p>
              </div>
            </div>
          )}

          <div>
            <label
              htmlFor="invoice-file-input"
              className="block text-sm font-medium text-slate-700 mb-2"
            >
              Invoice Document (PDF, PNG, JPG — max 10 MB)
            </label>
            <div className="flex items-center justify-center w-full">
              <label
                htmlFor="invoice-file-input"
                className="flex flex-col items-center justify-center w-full h-36 border-2 border-dashed border-slate-300 rounded-lg cursor-pointer bg-slate-50 hover:bg-slate-100"
              >
                <div className="flex flex-col items-center justify-center pt-5 pb-6 px-4 text-center">
                  <Upload className="w-8 h-8 mb-2 text-slate-500" />
                  <p className="text-sm text-slate-700">
                    {file ? (
                      <span className="font-medium text-blue-700">{file.name}</span>
                    ) : (
                      <span>Click to select a PDF, PNG or JPG file</span>
                    )}
                  </p>
                  <p className="text-xs text-slate-500 mt-1">
                    Server-side magic-byte validation enforced
                  </p>
                </div>
                <input
                  id="invoice-file-input"
                  type="file"
                  accept=".pdf,.png,.jpg,.jpeg"
                  className="hidden"
                  onChange={(e) => setFile(e.target.files?.[0] || null)}
                />
              </label>
            </div>
          </div>

          {error && (
            <div className="rounded-md bg-red-50 border border-red-200 p-3 text-sm text-red-800">
              {error}
            </div>
          )}

          <div className="flex flex-wrap items-center justify-between gap-3 pt-2">
            <button
              type="button"
              onClick={handleManualEntry}
              disabled={loading}
              className="inline-flex items-center gap-1.5 rounded-md border border-slate-300 bg-white px-3 py-2 text-sm font-medium text-slate-700 hover:bg-slate-50 disabled:opacity-50"
            >
              <FileText className="h-4 w-4" />
              Manual Entry Only
            </button>
            <div className="flex gap-2">
              <button
                type="button"
                onClick={onClose}
                disabled={loading}
                className="rounded-md border border-slate-300 bg-white px-4 py-2 text-sm font-medium text-slate-700 hover:bg-slate-50"
              >
                Cancel
              </button>
              <button
                type="submit"
                disabled={loading || !file}
                className="rounded-md bg-slate-900 px-4 py-2 text-sm font-medium text-white hover:bg-slate-800 disabled:opacity-50"
              >
                {loading ? 'Processing...' : 'Upload & Extract'}
              </button>
            </div>
          </div>
        </form>
      </div>
    </div>
  );
};
