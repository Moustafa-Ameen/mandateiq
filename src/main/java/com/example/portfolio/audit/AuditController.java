package com.example.portfolio.audit;

import com.example.portfolio.auth.AdvisorPrincipal;
import io.swagger.v3.oas.annotations.Operation;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

import static com.example.portfolio.audit.AuditDtos.AuditFeedResponse;

@RestController
@RequestMapping("/api/v1/audit-logs")
public class AuditController {
    private final AuditQueryService auditQueryService;

    public AuditController(AuditQueryService auditQueryService) {
        this.auditQueryService = auditQueryService;
    }

    @GetMapping
    @Operation(summary = "The signed-in advisor's activity feed, newest first; optionally for one client")
    AuditFeedResponse feed(
            @AuthenticationPrincipal AdvisorPrincipal advisor,
            @RequestParam(required = false) UUID clientId,
            @RequestParam(defaultValue = "false") boolean includeReportViews,
            @RequestParam(defaultValue = "50") int limit
    ) {
        return auditQueryService.feed(advisor.id(), clientId, includeReportViews, limit);
    }
}
