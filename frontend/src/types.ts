export type InvoiceStatus =
  | 'NEEDS_REVIEW'
  | 'VERIFIED'
  | 'POSSIBLE_DUPLICATE'
  | 'RECORDED_AS_PAID';

export type ExtractionStatus =
  | 'AI_EXTRACTED'
  | 'AI_UNAVAILABLE_MANUAL'
  | 'OCR_NEEDED'
  | 'AI_ERROR_MANUAL';

export interface LineItem {
  id?: number;
  description: string | null;
  quantity: number | null;
  unitPrice: number | null;
  lineTotal: number | null;
  lineOrder?: number;
}

export interface Invoice {
  id: number;
  vendorName: string | null;
  invoiceNumber: string | null;
  invoiceDate: string | null;
  dueDate: string | null;
  currency: string | null;
  subtotal: number | null;
  tax: number | null;
  total: number | null;
  paymentReference: string | null;
  status: InvoiceStatus;
  extractionStatus: ExtractionStatus;
  sourceFileName: string | null;
  sourceMimeType: string | null;
  demoRecord: boolean;
  extractionMessage: string | null;
  fieldStatusJson: string | null;
  evidenceSnippetsJson: string | null;
  lineItems: LineItem[];
  createdAt: string;
  updatedAt: string;
}

export interface Discrepancy {
  code: string;
  field: string;
  expected: number;
  observed: number;
  explanation: string;
}

export interface ValidationResult {
  valid: boolean;
  currency: string;
  toleranceUsed: number;
  discrepancies: Discrepancy[];
}

export interface DuplicateMatch {
  matchedInvoiceId: number;
  matchType: 'EXACT_DUPLICATE' | 'NEAR_DUPLICATE_WARNING';
  vendorName: string | null;
  invoiceNumber: string | null;
  invoiceDate: string | null;
  status: string;
  explanation: string;
}

export interface DuplicateCheckResult {
  exactDuplicate: boolean;
  nearDuplicateWarning: boolean;
  matches: DuplicateMatch[];
}

export interface AuditLog {
  id: number;
  invoiceId: number;
  action: string;
  details: string;
  timestamp: string;
}

export interface InvoiceDetailResponse {
  invoice: Invoice;
  validation: ValidationResult;
  duplicates: DuplicateCheckResult;
  auditHistory: AuditLog[];
}

export interface DashboardSummaryResponse {
  invoices: Invoice[];
  totalCount: number;
  needsReviewCount: number;
  verifiedCount: number;
  possibleDuplicateCount: number;
  recordedAsPaidCount: number;
  totalAmount: number;
  hasDemoRecords: boolean;
}

export interface HealthResponse {
  status: string;
  aiConfigured: boolean;
  aiMessage: string;
}
