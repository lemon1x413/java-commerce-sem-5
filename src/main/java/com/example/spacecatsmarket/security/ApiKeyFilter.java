package com.example.spacecatsmarket.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.List;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

/** A request with a valid X-API-KEY is authenticated as a cat; a wrong key is rejected with 401. */
public class ApiKeyFilter extends OncePerRequestFilter {

    static final String HEADER = "X-API-KEY";
    private final byte[] apiKey;

    public ApiKeyFilter(String apiKey) {
        // an empty key would let a blank X-API-KEY header in as admin
        if (apiKey.isBlank()) {
            throw new IllegalStateException("app.security.api-key must not be blank");
        }
        this.apiKey = apiKey.getBytes(StandardCharsets.UTF_8);
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        String given = request.getHeader(HEADER);
        // no header: fall through, the bearer-token filter or the entry point decides
        if (given == null) {
            chain.doFilter(request, response);
            return;
        }
        if (!MessageDigest.isEqual(apiKey, given.getBytes(StandardCharsets.UTF_8))) {
            response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            response.setContentType("application/problem+json");
            response.getWriter().write("{\"type\":\"https://cosmo-cats.market/errors/unauthorized\","
                    + "\"title\":\"Unauthorized\",\"status\":401,\"detail\":\"Invalid API key\"}");
            return;
        }
        SecurityContextHolder.getContext().setAuthentication(UsernamePasswordAuthenticationToken.authenticated(
                "space-cat", null,
                List.of(new SimpleGrantedAuthority("ROLE_CAT"), new SimpleGrantedAuthority("ROLE_ADMIN"))));
        chain.doFilter(request, response);
    }
}
