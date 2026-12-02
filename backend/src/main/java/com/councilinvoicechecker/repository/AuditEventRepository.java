package com.councilinvoicechecker.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import com.councilinvoicechecker.model.AuditEvent;

public interface AuditEventRepository extends JpaRepository<AuditEvent, Long> {

}
