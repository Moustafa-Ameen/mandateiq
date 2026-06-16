package com.example.portfolio.auth;

import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

@Service
public class AdvisorDetailsService implements UserDetailsService {
    private final AdvisorRepository advisorRepository;

    public AdvisorDetailsService(AdvisorRepository advisorRepository) {
        this.advisorRepository = advisorRepository;
    }

    @Override
    public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
        return advisorRepository.findByEmail(username.toLowerCase())
                .map(AdvisorPrincipal::new)
                .orElseThrow(() -> new UsernameNotFoundException("Advisor not found"));
    }
}
