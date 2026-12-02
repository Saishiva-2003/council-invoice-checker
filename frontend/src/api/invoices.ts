import { apiUrl, jsonBody, request } from './client';
import type {
  AuditEvent,
  InvoiceDetail,
  InvoiceStatus,
  InvoiceSummary,
  PageResponse,
  ReviewDecisionRequest,
  UpdateInvoiceRequest,
} from './types';

const BASE = '/api/invoices';

export function uploadInvoice(file: File, uploadedBy: string): Promise<InvoiceDetail> {
  const form = new FormData();
  form.append('file', file);
  form.append('uploadedBy', uploadedBy);
  // No Content-Type header: the browser sets multipart/form-data with the boundary.
  return request<InvoiceDetail>(BASE, { method: 'POST', body: form });
}

export function listInvoices(status: InvoiceStatus | null, page = 0, size = 50): Promise<PageResponse<InvoiceSummary>> {
  const params = new URLSearchParams({ page: String(page), size: String(size) });
  if (status) {
    params.set('status', status);
  }
  return request<PageResponse<InvoiceSummary>>(`${BASE}?${params.toString()}`);
}

export function getInvoice(id: number): Promise<InvoiceDetail> {
  return request<InvoiceDetail>(`${BASE}/${id}`);
}

export function updateInvoice(id: number, body: UpdateInvoiceRequest): Promise<InvoiceDetail> {
  return request<InvoiceDetail>(`${BASE}/${id}`, { method: 'PUT', ...jsonBody(body) });
}

export function reprocessInvoice(id: number, requestedBy: string): Promise<InvoiceDetail> {
  const params = new URLSearchParams({ requestedBy });
  return request<InvoiceDetail>(`${BASE}/${id}/reprocess?${params.toString()}`, { method: 'POST' });
}

export function approveInvoice(id: number, body: ReviewDecisionRequest): Promise<InvoiceDetail> {
  return request<InvoiceDetail>(`${BASE}/${id}/approve`, { method: 'POST', ...jsonBody(body) });
}

export function rejectInvoice(id: number, body: ReviewDecisionRequest): Promise<InvoiceDetail> {
  return request<InvoiceDetail>(`${BASE}/${id}/reject`, { method: 'POST', ...jsonBody(body) });
}

export function getAuditTrail(id: number): Promise<AuditEvent[]> {
  return request<AuditEvent[]>(`${BASE}/${id}/audit`);
}

export function documentUrl(id: number): string {
  return apiUrl(`${BASE}/${id}/document`);
}
