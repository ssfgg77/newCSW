package com.example.schwab.orders;

import java.time.Instant;
import org.springframework.stereotype.Service;

@Service
public class OrderAuditService {

    private final OrderAuditRepository repository;

    public OrderAuditService(OrderAuditRepository repository) {
        this.repository = repository;
    }

    public void record(Long userId, String schwabAccountId, String action, String requestJson, String responseJson, String outcome) {
        OrderAudit audit = new OrderAudit();
        audit.setUserId(userId);
        audit.setSchwabAccountId(schwabAccountId);
        audit.setAction(action);
        audit.setRequestJson(requestJson);
        audit.setResponseJson(responseJson);
        audit.setOutcome(outcome);
        audit.setCreatedAt(Instant.now());
        repository.save(audit);
    }
}
