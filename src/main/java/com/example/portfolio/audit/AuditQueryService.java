package com.example.portfolio.audit;

import com.example.portfolio.clients.ClientProfile;
import com.example.portfolio.clients.ClientRepository;
import com.example.portfolio.clients.ClientService;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

import static com.example.portfolio.audit.AuditDtos.AuditEntryResponse;
import static com.example.portfolio.audit.AuditDtos.AuditFeedResponse;

@Service
public class AuditQueryService {
    /** Read-only events that the dashboard triggers on every refresh; hidden unless asked for. */
    static final Set<String> REPORT_VIEW_ACTIONS = Set.of("DRIFT_REPORT_GENERATED", "RECOMMENDATION_GENERATED");
    static final int MAX_LIMIT = 200;

    private final AuditLogRepository auditLogRepository;
    private final ClientRepository clientRepository;
    private final ClientService clientService;

    public AuditQueryService(AuditLogRepository auditLogRepository, ClientRepository clientRepository, ClientService clientService) {
        this.auditLogRepository = auditLogRepository;
        this.clientRepository = clientRepository;
        this.clientService = clientService;
    }

    @Transactional(readOnly = true)
    public AuditFeedResponse feed(UUID advisorId, UUID clientId, boolean includeReportViews, int limit) {
        if (clientId != null) {
            // Ownership check: an advisor may only read another client's feed if they own the client.
            clientService.getOwnedClient(advisorId, clientId);
        }
        Specification<AuditLog> spec = (root, query, cb) -> cb.equal(root.get("advisorId"), advisorId);
        if (clientId != null) {
            spec = spec.and((root, query, cb) -> cb.equal(root.get("clientId"), clientId));
        }
        if (!includeReportViews) {
            spec = spec.and((root, query, cb) -> cb.not(root.get("actionType").in(REPORT_VIEW_ACTIONS)));
        }
        int pageSize = Math.max(1, Math.min(limit, MAX_LIMIT));
        var page = auditLogRepository.findAll(spec, PageRequest.of(0, pageSize, Sort.by(Sort.Direction.DESC, "timestamp")));

        Map<UUID, String> clientNames = clientRepository.findByAdvisorIdOrderByCreatedAtDesc(advisorId).stream()
                .collect(Collectors.toMap(ClientProfile::getId, ClientProfile::getName, (a, b) -> a));
        return new AuditFeedResponse(page.getContent().stream()
                .map(log -> new AuditEntryResponse(
                        log.getId(),
                        log.getActionType(),
                        log.getClientId(),
                        log.getClientId() == null ? null : clientNames.get(log.getClientId()),
                        log.getSummary(),
                        log.getTimestamp()))
                .toList());
    }
}
