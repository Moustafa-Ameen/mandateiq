package com.example.portfolio.audit;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public final class AuditDtos {
    private AuditDtos() {
    }

    public record AuditEntryResponse(
            UUID id,
            String actionType,
            UUID clientId,
            String clientName,
            String summary,
            Instant timestamp
    ) {
    }

    public record AuditFeedResponse(List<AuditEntryResponse> entries) {
    }
}
