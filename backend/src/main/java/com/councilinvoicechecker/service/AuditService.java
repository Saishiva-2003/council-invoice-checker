package com.councilinvoicechecker.service;

import com.councilinvoicechecker.enums.AuditEventType;
import com.councilinvoicechecker.mapper.ExtractionMapper;
import com.councilinvoicechecker.model.AuditEvent;
import com.councilinvoicechecker.model.Invoice;
import com.councilinvoicechecker.repository.AuditEventRepository;
import org.springframework.stereotype.Service;

/**
 * Writes the audit trail. Every upload, AI run, edit, check and decision is recorded,
 * so the council can always answer "who changed this, and when?".
 */
@Service
public class AuditService {

    public static final String SYSTEM_ACTOR = "system";

    private final AuditEventRepository auditEventRepository;

    public AuditService(AuditEventRepository auditEventRepository) {
        this.auditEventRepository = auditEventRepository;
    }

    public void record(Invoice invoice, AuditEventType type, String actor, String note) {
        record(invoice, type, actor, null, null, null, note);
    }

    public void record(Invoice invoice, AuditEventType type, String actor,
                       String fieldName, String oldValue, String newValue, String note) {
        AuditEvent event = new AuditEvent();
        event.setInvoice(invoice);
        event.setEventType(type);
        String cleanActor = ExtractionMapper.text(actor, 100);
        event.setActor(cleanActor == null ? SYSTEM_ACTOR : cleanActor);
        event.setFieldName(ExtractionMapper.text(fieldName, 50));
        event.setOldValue(oldValue);
        event.setNewValue(newValue);
        event.setNote(ExtractionMapper.text(note, 1000));
        auditEventRepository.save(event);
    }
}