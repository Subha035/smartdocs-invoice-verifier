import {
  DashboardSummaryResponse,
  HealthResponse,
  InvoiceDetailResponse,
  InvoiceStatus,
  LineItem,
} from './types';

const API_BASE =
  import.meta.env.VITE_API_BASE_URL || 'https://smartdocs-invoice-backend.onrender.com';

async function handleResponse<T>(res: Response): Promise<T> {
  if (!res.ok) {
    let message = `Request failed (${res.status})`;
    try {
      const body = await res.json();
      if (body.error) message = body.error;
    } catch {
      // ignore
    }
    throw new Error(message);
  }
  return res.json();
}

export async function fetchHealth(): Promise<HealthResponse> {
  const res = await fetch(`${API_BASE}/api/health`);
  return handleResponse<HealthResponse>(res);
}

export async function fetchDashboard(
  search?: string,
  status?: InvoiceStatus | ''
): Promise<DashboardSummaryResponse> {
  const params = new URLSearchParams();
  if (search) params.set('search', search);
  if (status) params.set('status', status);
  const qs = params.toString();
  const res = await fetch(`${API_BASE}/api/invoices${qs ? `?${qs}` : ''}`);
  return handleResponse<DashboardSummaryResponse>(res);
}

export async function fetchInvoiceDetail(id: number): Promise<InvoiceDetailResponse> {
  const res = await fetch(`${API_BASE}/api/invoices/${id}`);
  return handleResponse<InvoiceDetailResponse>(res);
}

export async function uploadInvoiceFile(file: File): Promise<InvoiceDetailResponse> {
  const formData = new FormData();
  formData.append('file', file);
  const res = await fetch(`${API_BASE}/api/invoices/upload`, {
    method: 'POST',
    body: formData,
  });
  return handleResponse<InvoiceDetailResponse>(res);
}

export interface InvoiceUpdatePayload {
  vendorName: string | null;
  invoiceNumber: string | null;
  invoiceDate: string | null;
  dueDate: string | null;
  currency: string | null;
  lineItems: LineItem[];
  subtotal: number | null;
  tax: number | null;
  total: number | null;
  paymentReference: string | null;
  requestedStatus?: InvoiceStatus;
}

export async function createManualInvoice(
  payload: InvoiceUpdatePayload
): Promise<InvoiceDetailResponse> {
  const res = await fetch(`${API_BASE}/api/invoices/manual`, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify(payload),
  });
  return handleResponse<InvoiceDetailResponse>(res);
}

export async function updateInvoice(
  id: number,
  payload: InvoiceUpdatePayload
): Promise<InvoiceDetailResponse> {
  const res = await fetch(`${API_BASE}/api/invoices/${id}`, {
    method: 'PUT',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify(payload),
  });
  return handleResponse<InvoiceDetailResponse>(res);
}

export async function markInvoicePaidDemo(id: number): Promise<InvoiceDetailResponse> {
  const res = await fetch(`${API_BASE}/api/invoices/${id}/mark-paid`, {
    method: 'POST',
  });
  return handleResponse<InvoiceDetailResponse>(res);
}

export function getInvoiceFileUrl(id: number): string {
  return `${API_BASE}/api/invoices/${id}/file`;
}
