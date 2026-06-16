package com.example.portfolio.auth;

import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import java.util.Collection;
import java.util.List;
import java.util.UUID;

public class AdvisorPrincipal implements UserDetails {
    private final Advisor advisor;

    public AdvisorPrincipal(Advisor advisor) {
        this.advisor = advisor;
    }

    public UUID id() {
        return advisor.getId();
    }

    public Advisor advisor() {
        return advisor;
    }

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        return List.of();
    }

    @Override
    public String getPassword() {
        return advisor.getPasswordHash();
    }

    @Override
    public String getUsername() {
        return advisor.getEmail();
    }
}
