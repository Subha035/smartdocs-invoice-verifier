import { render, screen, waitFor } from '@testing-library/react';
import { describe, it, expect, vi, beforeEach } from 'vitest';
import App from './App';

describe('App Dashboard', () => {
  beforeEach(() => {
    vi.restoreAllMocks();
  });

  it('renders header, demo banner, and invoice list from API', async () => {
    const fetchMock = vi.spyOn(globalThis, 'fetch').mockImplementation((url) => {
      const u = String(url);
      if (u.includes('/api/health')) {
        return Promise.resolve(
          new Response(
            JSON.stringify({
              status: 'UP',
              aiConfigured: false,
              aiMessage: 'GEMINI_API_KEY is not set.',
            }),
            { status: 200 }
          )
        );
      }
      return Promise.resolve(
        new Response(
          JSON.stringify({
            invoices: [
              {
                id: 1,
                vendorName: 'Metro Civic Supplies Pty Ltd',
                invoiceNumber: 'INV-2026-1001',
                invoiceDate: '2026-11-10',
                dueDate: '2026-12-10',
                currency: 'USD',
                subtotal: 900,
                tax: 90,
                total: 990,
                paymentReference: 'REF-1',
                status: 'VERIFIED',
                extractionStatus: 'AI_UNAVAILABLE_MANUAL',
                sourceFileName: null,
                sourceMimeType: null,
                demoRecord: true,
                extractionMessage: null,
                fieldStatusJson: null,
                evidenceSnippetsJson: null,
                lineItems: [],
                createdAt: new Date().toISOString(),
                updatedAt: new Date().toISOString(),
              },
            ],
            totalCount: 1,
            needsReviewCount: 0,
            verifiedCount: 1,
            possibleDuplicateCount: 0,
            recordedAsPaidCount: 0,
            totalAmount: 990,
            hasDemoRecords: true,
          }),
          { status: 200 }
        )
      );
    });

    render(<App />);

    await waitFor(() => {
      expect(screen.getByText(/Metro Civic Supplies Pty Ltd/i)).toBeInTheDocument();
    });
    expect(screen.getByText(/Demo Mode:/i)).toBeInTheDocument();
    expect(screen.getByText(/Gemini AI: Not Configured/i)).toBeInTheDocument();
    expect(fetchMock).toHaveBeenCalled();
  });
});
