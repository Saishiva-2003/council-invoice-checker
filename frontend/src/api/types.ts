// Shapes of the JSON returned by the Spring Boot API (see dto/response and dto/request).

export type InvoiceStatus =
  | 'UPLOADED'
  | 'EXTRACTION_FAILED'
  | 'READY_FOR_APPROVAL'
  | 'NEEDS_REVIEW'
  | 'BLOCKED'
  | 'APPROVED'
  | 'REJECTED';

export type Severity = 'INFO' | 'WARNING' | 'ERROR';

export type DocumentType = 'INVOICE' | 'CREDIT_NOTE' | 'RECEIPT' | 'STATEMENT' | 'OTHER';

export type AuditEventType =
  | 'UPLOADED'
  | 'EXTRACTED'
  | 'EXTRACTION_FAILED'
  | 'FIELD_EDITED'
  | 'VALIDATED'
  | 'APPROVED'
  | 'REJECTED';

export interface LineItem {
  id: number | null;
  lineNumber: number;
  description: string | null;
  quantity: number | null;
  unitPrice: number | null;
  taxRate: number | null;
  lineTotal: number | null;
}

export interface ValidationIssue {
  ruleCode: string;
  severity: Severity;
  fieldName: string | null;
  message: string;
}

export interface InvoiceDetail {
  id: number;
  version: number;
  originalFilename: string;
  contentType: string;
  fileSizeBytes: number;
  pageCount: number | null;
  documentType: DocumentType | null;
  vendorName: string | null;
  vendorAddress: string | null;
  vendorTaxId: string | null;
  invoiceNumber: string | null;
  poNumber: string | null;
  invoiceDate: string | null; // yyyy-MM-dd
  dueDate: string | null;
  currency: string | null;
  subtotal: number | null;
  taxAmount: number | null;
  totalAmount: number | null;
  lineItems: LineItem[];
  status: InvoiceStatus;
  approvable: boolean;
  issues: ValidationIssue[];
  aiModel: string | null;
  extractionError: string | null;
  reviewedBy: string | null;
  reviewedAt: string | null;
  reviewNote: string | null;
  createdAt: string;
  updatedAt: string;
}

export interface InvoiceSummary {
  id: number;
  originalFilename: string;
  vendorName: string | null;
  invoiceNumber: string | null;
  invoiceDate: string | null;
  currency: string | null;
  totalAmount: number | null;
  status: InvoiceStatus;
  createdAt: string;
}

export interface PageResponse<T> {
  content: T[];
  page: number;
  size: number;
  totalElements: number;
  totalPages: number;
}

export interface AuditEvent {
  id: number;
  eventType: AuditEventType;
  fieldName: string | null;
  oldValue: string | null;
  newValue: string | null;
  actor: string;
  note: string | null;
  createdAt: string;
}

export interface LineItemRequest {
  description: string | null;
  quantity: number | null;
  unitPrice: number | null;
  taxRate: number | null;
  lineTotal: number | null;
}

export interface UpdateInvoiceRequest {
  version: number;
  actor: string;
  vendorName: string | null;
  vendorAddress: string | null;
  vendorTaxId: string | null;
  invoiceNumber: string | null;
  poNumber: string | null;
  invoiceDate: string | null;
  dueDate: string | null;
  currency: string | null;
  subtotal: number | null;
  taxAmount: number | null;
  totalAmount: number | null;
  lineItems: LineItemRequest[] | null;
  note: string | null;
}

export interface ReviewDecisionRequest {
  version: number;
  actor: string;
  note: string | null;
}
