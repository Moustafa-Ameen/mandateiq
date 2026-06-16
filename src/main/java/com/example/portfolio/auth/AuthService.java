package com.example.portfolio.auth;

import com.example.portfolio.common.ApiException;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import static com.example.portfolio.auth.AuthDtos.AuthResponse;
import static com.example.portfolio.auth.AuthDtos.LoginRequest;
import static com.example.portfolio.auth.AuthDtos.RegisterRequest;

@Service
public class AuthService {
    private final AdvisorRepository advisorRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;

    public AuthService(
            AdvisorRepository advisorRepository,
            PasswordEncoder passwordEncoder,
            AuthenticationManager authenticationManager,
            JwtService jwtService
    ) {
        this.advisorRepository = advisorRepository;
        this.passwordEncoder = passwordEncoder;
        this.authenticationManager = authenticationManager;
        this.jwtService = jwtService;
    }

    @Transactional
    public AuthResponse register(RegisterRequest request) {
        String email = request.email().toLowerCase();
        if (advisorRepository.existsByEmail(email)) {
            throw new ApiException(HttpStatus.CONFLICT, "Advisor email already exists");
        }
        Advisor advisor = advisorRepository.save(new Advisor(
                request.name(),
                email,
                passwordEncoder.encode(request.password())
        ));
        return response(advisor);
    }

    public AuthResponse login(LoginRequest request) {
        try {
            authenticationManager.authenticate(new UsernamePasswordAuthenticationToken(
                    request.email().toLowerCase(),
                    request.password()
            ));
        } catch (BadCredentialsException ex) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "Invalid email or password");
        }
        Advisor advisor = advisorRepository.findByEmail(request.email().toLowerCase())
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "Invalid credentials"));
        return response(advisor);
    }

    private AuthResponse response(Advisor advisor) {
        return new AuthResponse(advisor.getId(), advisor.getName(), advisor.getEmail(), jwtService.generate(advisor));
    }
}
