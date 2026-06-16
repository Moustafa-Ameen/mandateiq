package com.example.portfolio.clients;

import com.example.portfolio.audit.AuditService;
import com.example.portfolio.auth.Advisor;
import com.example.portfolio.auth.AdvisorRepository;
import com.example.portfolio.common.ApiException;
import com.example.portfolio.risk.RiskAssessment;
import com.example.portfolio.risk.RiskScoringService;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

import static com.example.portfolio.clients.ClientDtos.ClientRequest;
import static com.example.portfolio.clients.ClientDtos.ClientResponse;

@Service
public class ClientService {
    private final ClientRepository clientRepository;
    private final AdvisorRepository advisorRepository;
    private final RiskScoringService riskScoringService;
    private final AuditService auditService;

    public ClientService(
            ClientRepository clientRepository,
            AdvisorRepository advisorRepository,
            RiskScoringService riskScoringService,
            AuditService auditService
    ) {
        this.clientRepository = clientRepository;
        this.advisorRepository = advisorRepository;
        this.riskScoringService = riskScoringService;
        this.auditService = auditService;
    }

    @Transactional
    public ClientResponse create(UUID advisorId, ClientRequest request) {
        Advisor advisor = advisorRepository.findById(advisorId)
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "Advisor not found"));
        RiskAssessment assessment = riskScoringService.assess(request);
        ClientProfile client = new ClientProfile(advisor);
        client.updateFrom(request, assessment.score(), assessment.category());
        ClientProfile saved = clientRepository.save(client);
        auditService.log("CLIENT_CREATED", advisorId, saved.getId(), "Created client " + saved.getName());
        auditService.log("RISK_PROFILE_CALCULATED", advisorId, saved.getId(),
                "Risk score " + saved.getRiskScore() + " mapped to " + saved.getRiskCategory());
        return ClientResponse.from(saved);
    }

    @Transactional
    public ClientResponse update(UUID advisorId, UUID clientId, ClientRequest request) {
        ClientProfile client = getOwnedClient(advisorId, clientId);
        RiskAssessment assessment = riskScoringService.assess(request);
        client.updateFrom(request, assessment.score(), assessment.category());
        auditService.log("RISK_PROFILE_CALCULATED", advisorId, clientId,
                "Risk score " + client.getRiskScore() + " mapped to " + client.getRiskCategory());
        return ClientResponse.from(client);
    }

    @Transactional(readOnly = true)
    public List<ClientResponse> list(UUID advisorId) {
        return clientRepository.findByAdvisorIdOrderByCreatedAtDesc(advisorId).stream()
                .map(ClientResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public ClientResponse get(UUID advisorId, UUID clientId) {
        return ClientResponse.from(getOwnedClient(advisorId, clientId));
    }

    @Transactional(readOnly = true)
    public ClientProfile getOwnedClient(UUID advisorId, UUID clientId) {
        return clientRepository.findByIdAndAdvisorId(clientId, advisorId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Client not found"));
    }
}
