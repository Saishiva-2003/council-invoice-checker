package com.councilinvoicechecker.service;

import com.councilinvoicechecker.dto.request.ReviewDecisionRequest;
import com.councilinvoicechecker.dto.request.UpdateInvoiceRequest;
import com.councilinvoicechecker.dto.response.AuditEventResponse;
import com.councilinvoicechecker.dto.response.DocumentFile;
import com.councilinvoicechecker.dto.response.InvoiceDetailResponse;
import com.councilinvoicechecker.dto.response.InvoiceSummaryResponse;
import com.councilinvoicechecker.dto.response.PageResponse;
import com.councilinvoicechecker.enums.InvoiceStatus;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

public interface InvoiceService {

    /** Upload a PDF/PNG/JPEG: store it, run the AI, run the checks, return the result. */
    InvoiceDetailResponse upload(MultipartFile file, String uploadedBy);

    /** Newest first; status is optional (null = all). */
    PageResponse<InvoiceSummaryResponse> list(InvoiceStatus status, int page, int size);

    InvoiceDetailResponse get(Long id);

    /** Clerk corrections. Every changed field is audited and all checks run again. */
    InvoiceDetailResponse update(Long id, UpdateInvoiceRequest request);

    /** Run the AI again on the stored file (e.g. after EXTRACTION_FAILED). */
    InvoiceDetailResponse reprocess(Long id, String requestedBy);

    InvoiceDetailResponse approve(Long id, ReviewDecisionRequest request);

    InvoiceDetailResponse reject(Long id, ReviewDecisionRequest request);

    DocumentFile getDocument(Long id);

    List<AuditEventResponse> getAuditTrail(Long id);
}