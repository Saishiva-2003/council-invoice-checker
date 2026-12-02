import type { InvoiceDetail, LineItemRequest, UpdateInvoiceRequest } from '../api/types';
import { amountToText, parseAmount } from './format';

// The review form keeps every value as text (what the clerk typed),
// and converts to numbers/dates only when saving.

export interface LineForm {
  key: string;
  description: string;
  quantity: string;
  unitPrice: string;
  taxRate: string;
  lineTotal: string;
}

export interface InvoiceForm {
  vendorName: string;
  vendorAddress: string;
  vendorTaxId: string;
  invoiceNumber: string;
  poNumber: string;
  invoiceDate: string;
  dueDate: string;
  currency: string;
  subtotal: string;
  taxAmount: string;
  totalAmount: string;
  lines: LineForm[];
}

export type TextField = Exclude<keyof InvoiceForm, 'lines'>;

let newLineCounter = 0;

export function emptyLine(): LineForm {
  newLineCounter += 1;
  return { key: `new-${newLineCounter}`, description: '', quantity: '', unitPrice: '', taxRate: '', lineTotal: '' };
}

export function formFromInvoice(invoice: InvoiceDetail): InvoiceForm {
  return {
    vendorName: invoice.vendorName ?? '',
    vendorAddress: invoice.vendorAddress ?? '',
    vendorTaxId: invoice.vendorTaxId ?? '',
    invoiceNumber: invoice.invoiceNumber ?? '',
    poNumber: invoice.poNumber ?? '',
    invoiceDate: invoice.invoiceDate ?? '',
    dueDate: invoice.dueDate ?? '',
    currency: invoice.currency ?? '',
    subtotal: amountToText(invoice.subtotal),
    taxAmount: amountToText(invoice.taxAmount),
    totalAmount: amountToText(invoice.totalAmount),
    lines: invoice.lineItems.map((line) => ({
      key: `line-${line.id ?? line.lineNumber}`,
      description: line.description ?? '',
      quantity: amountToText(line.quantity, 4),
      unitPrice: amountToText(line.unitPrice, 4),
      taxRate: amountToText(line.taxRate, 2).replace(/\.00$/, ''),
      lineTotal: amountToText(line.lineTotal),
    })),
  };
}

/** True when the clerk has changed something (line keys are ignored). */
export function formsDiffer(a: InvoiceForm, b: InvoiceForm): boolean {
  const strip = (f: InvoiceForm) => ({ ...f, lines: f.lines.map(({ key: _key, ...rest }) => rest) });
  return JSON.stringify(strip(a)) !== JSON.stringify(strip(b));
}

const text = (value: string): string | null => (value.trim() === '' ? null : value.trim());

export interface BuildResult {
  request: UpdateInvoiceRequest | null;
  errors: Record<string, string>;
}

/** Converts the form to the API request, or returns field errors to show next to the inputs. */
export function buildUpdateRequest(form: InvoiceForm, version: number, actor: string, note: string | null): BuildResult {
  const errors: Record<string, string> = {};

  const amount = (field: string, value: string): number | null => {
    const parsed = parseAmount(value);
    if (parsed === 'invalid') {
      errors[field] = 'Enter a number, for example 1234.50';
      return null;
    }
    return parsed;
  };

  const currency = form.currency.trim().toUpperCase();
  if (currency !== '' && !/^[A-Z]{3}$/.test(currency)) {
    errors.currency = 'Use a 3-letter code such as GBP';
  }

  const lineItems: LineItemRequest[] = form.lines
    .filter((l) => [l.description, l.quantity, l.unitPrice, l.taxRate, l.lineTotal].some((v) => v.trim() !== ''))
    .map((line, index) => ({
      description: text(line.description),
      quantity: amount(`lineItems[${index}].quantity`, line.quantity),
      unitPrice: amount(`lineItems[${index}].unitPrice`, line.unitPrice),
      taxRate: amount(`lineItems[${index}].taxRate`, line.taxRate),
      lineTotal: amount(`lineItems[${index}].lineTotal`, line.lineTotal),
    }));

  const request: UpdateInvoiceRequest = {
    version,
    actor,
    vendorName: text(form.vendorName),
    vendorAddress: text(form.vendorAddress),
    vendorTaxId: text(form.vendorTaxId),
    invoiceNumber: text(form.invoiceNumber),
    poNumber: text(form.poNumber),
    invoiceDate: text(form.invoiceDate),
    dueDate: text(form.dueDate),
    currency: currency === '' ? null : currency,
    subtotal: amount('subtotal', form.subtotal),
    taxAmount: amount('taxAmount', form.taxAmount),
    totalAmount: amount('totalAmount', form.totalAmount),
    lineItems,
    note,
  };

  return { request: Object.keys(errors).length === 0 ? request : null, errors };
}
