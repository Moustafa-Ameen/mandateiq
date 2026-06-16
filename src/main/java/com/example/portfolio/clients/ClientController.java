package com.example.portfolio.clients;

import com.example.portfolio.auth.AdvisorPrincipal;
import io.swagger.v3.oas.annotations.Operation;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

import static com.example.portfolio.clients.ClientDtos.ClientRequest;
import static com.example.portfolio.clients.ClientDtos.ClientResponse;

@RestController
@RequestMapping("/api/v1/clients")
public class ClientController {
    private final ClientService clientService;

    public ClientController(ClientService clientService) {
        this.clientService = clientService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Create a client and calculate their risk profile")
    ClientResponse create(@AuthenticationPrincipal AdvisorPrincipal advisor, @Valid @RequestBody ClientRequest request) {
        return clientService.create(advisor.id(), request);
    }

    @PutMapping("/{clientId}")
    @Operation(summary = "Update a client and recalculate their risk profile")
    ClientResponse update(
            @AuthenticationPrincipal AdvisorPrincipal advisor,
            @PathVariable UUID clientId,
            @Valid @RequestBody ClientRequest request
    ) {
        return clientService.update(advisor.id(), clientId, request);
    }

    @GetMapping
    @Operation(summary = "List advisor clients")
    List<ClientResponse> list(@AuthenticationPrincipal AdvisorPrincipal advisor) {
        return clientService.list(advisor.id());
    }

    @GetMapping("/{clientId}")
    @Operation(summary = "Get a client")
    ClientResponse get(@AuthenticationPrincipal AdvisorPrincipal advisor, @PathVariable UUID clientId) {
        return clientService.get(advisor.id(), clientId);
    }
}
