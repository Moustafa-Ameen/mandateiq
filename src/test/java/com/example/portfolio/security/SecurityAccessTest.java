package com.example.portfolio.security;

import com.example.portfolio.auth.AdvisorDetailsService;
import com.example.portfolio.auth.JwtService;
import com.example.portfolio.drift.DriftController;
import com.example.portfolio.drift.DriftService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.UUID;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = DriftController.class)
class SecurityAccessTest {
    private final MockMvc mockMvc;

    @MockBean
    private DriftService driftService;

    @MockBean
    private JwtService jwtService;

    @MockBean
    private AdvisorDetailsService advisorDetailsService;

    @Autowired
    SecurityAccessTest(MockMvc mockMvc) {
        this.mockMvc = mockMvc;
    }

    @Test
    void protectedEndpointRejectsAnonymousAccess() throws Exception {
        mockMvc.perform(get("/api/v1/clients/{clientId}/drift", UUID.randomUUID()))
                .andExpect(status().isUnauthorized());
    }
}
